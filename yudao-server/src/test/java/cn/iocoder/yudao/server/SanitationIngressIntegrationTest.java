package cn.iocoder.yudao.server;

import cn.iocoder.yudao.framework.mybatis.core.handler.DefaultDBFieldHandler;
import cn.iocoder.yudao.framework.tenant.config.TenantProperties;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.tenant.core.db.TenantDatabaseInterceptor;
import cn.iocoder.yudao.module.sanitation.auth.core.AuthorizationRequest;
import cn.iocoder.yudao.module.sanitation.auth.core.TenantRef;
import cn.iocoder.yudao.module.sanitation.auth.core.TerminalId;
import cn.iocoder.yudao.module.sanitation.common.http.OriginalBytes;
import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventId;
import cn.iocoder.yudao.module.sanitation.common.http.Unsigned64;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApiImpl;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.TerminalMapper;
import cn.iocoder.yudao.module.sanitation.device.service.terminal.TerminalIngressServiceImpl;
import cn.iocoder.yudao.module.sanitation.event.config.IngressConfiguration;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestEventMapper;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.DatabaseAuthorizationVerifier;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestResult;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestService;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestServiceImpl;
import cn.iocoder.yudao.module.sanitation.http.codec.OriginalPayload;
import cn.iocoder.yudao.module.sanitation.http.codec.TerminalJsonCodec;
import cn.iocoder.yudao.module.sanitation.ingress.core.IngressInput;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.mysql.cj.jdbc.MysqlDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLRecoverableException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestResult.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = SanitationIngressIntegrationTest.Fixture.class,
        properties = "spring.config.location=classpath:application-eng002g12-test.yaml",
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("eng002g12-test")
@EnabledIfEnvironmentVariable(named = "ENG002G12_INGRESS_DB_TEST", matches = "enabled")
class SanitationIngressIntegrationTest {
    private static final ProtocolVersions VERSIONS =
            new ProtocolVersions(1, "eng002g12-fixture-message", "eng002g12-fixture-device");
    private static final TerminalJsonCodec CODEC = new TerminalJsonCodec();
    private static final long PROJECT = 991;
    private static final long VEHICLE = 992;
    private static final byte[] ORIGINAL = {1, 0, -1, 5};
    @Autowired IngestService service;
    @Autowired PlatformTransactionManager transactions;
    @Autowired FixtureFaults faults;

    @Test
    void commitsOriginalAndOutboxAfterTrustedVerificationAndPreservesHistoryOnReplay() throws Exception {
        String device = "Proof-" + UUID.randomUUID();
        var android = terminal(81, device);
        var pda = terminal(81, device);
        var foreign = terminal(83, device);
        TenantContextHolder.setTenantId(95L);
        try {
            assertEquals(REJECTED, submit(android, 83, PROJECT, VEHICLE, device, "1", ORIGINAL));
            assertEquals(REJECTED, submit(android, 81, PROJECT + 1, VEHICLE, device, "1", ORIGINAL));
            assertEquals(REJECTED, submit(android, 81, PROJECT, VEHICLE + 1, device, "1", ORIGINAL));
            assertEquals(REJECTED, submit(android, 81, PROJECT, VEHICLE, "Unknown", "1", ORIGINAL));
            assertEquals(COMMITTED, submit(android, 81, PROJECT, VEHICLE, device, "1", ORIGINAL));
            var firstObserved = observedTime(device);
            assertEquals(DUPLICATE_COMMITTED, submit(pda, 81, PROJECT, VEHICLE, device, "1", ORIGINAL));
            assertEquals(REJECTED, submit(android, 81, PROJECT, VEHICLE, device, "1", new byte[]{0}));
            assertEquals(REJECTED, submit(foreign, 83, PROJECT, VEHICLE, device, "1", ORIGINAL));
            assertEquals(95L, TenantContextHolder.getTenantId());
            try (var c = setup().getConnection();
                 var q = c.prepareStatement("SELECT e.terminal_id,e.device_event_time,e.server_observed_time,"
                         + "e.raw_payload,o.message_payload FROM sanitation_ingest_event e JOIN sanitation_ingest_outbox o "
                         + "ON o.event_id=e.id WHERE e.issuer=_binary'Issuer' AND e.device_uid=?")) {
                q.setBytes(1, device.getBytes(StandardCharsets.US_ASCII));
                try (var row = q.executeQuery()) {
                    assertTrue(row.next());
                    assertEquals(android.id(), row.getLong(1));
                    assertNull(row.getObject(2));
                    assertEquals(firstObserved, row.getObject(3, LocalDateTime.class));
                    assertArrayEquals(ORIGINAL, row.getBytes(4));
                    assertArrayEquals(ORIGINAL, row.getBytes(5));
                    assertFalse(row.next());
                }
            }
        } finally {
            TenantContextHolder.clear();
        }
    }

    @Test
    void syntheticDeviceTimeHasExactUtcMillisAndNullJdbcRoundTrip() throws Exception {
        var device = "Clock-" + UUID.randomUUID();
        Instant deviceTime = Instant.parse("2026-12-10T23:59:59.937Z");
        Instant observedTime = Instant.parse("2026-12-11T00:00:00.123Z");
        try (var c = setup().getConnection();
             var insert = c.prepareStatement("INSERT INTO sanitation_ingest_event "
                     + "(issuer,device_uid,epoch,event_seq,raw_payload,payload_sha256,api_major,message_version,"
                     + "device_event_version,device_event_time,server_observed_time,terminal_id,source_grant_id,"
                     + "project_id,vehicle_id,credential_version,grant_version,tenant_id)"
                     + "VALUES (_binary'Clock',?,1,?,0x00,UNHEX(SHA2(0x00,256)),1,_binary'Fixture',_binary'Fixture',"
                     + "?,?,1,1,1,1,1,1,81)");
             var read = c.prepareStatement("SELECT device_event_time,server_observed_time,@@session.time_zone "
                     + "FROM sanitation_ingest_event WHERE issuer=_binary'Clock' AND device_uid=? ORDER BY event_seq")) {
            c.setAutoCommit(false);
            byte[] id = device.getBytes(StandardCharsets.US_ASCII);
            insert.setBytes(1, id);
            insert.setLong(2, 1);
            insert.setObject(3, LocalDateTime.ofInstant(deviceTime, ZoneOffset.UTC));
            insert.setObject(4, LocalDateTime.ofInstant(observedTime, ZoneOffset.UTC));
            assertEquals(1, insert.executeUpdate());
            insert.setLong(2, 2);
            insert.setNull(3, java.sql.Types.TIMESTAMP);
            assertEquals(1, insert.executeUpdate());
            read.setBytes(1, id);
            try (var rows = read.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(deviceTime, rows.getObject(1, LocalDateTime.class).toInstant(ZoneOffset.UTC));
                assertEquals(observedTime, rows.getObject(2, LocalDateTime.class).toInstant(ZoneOffset.UTC));
                assertEquals("+00:00", rows.getString(3));
                assertTrue(rows.next());
                assertNull(rows.getObject(1, LocalDateTime.class));
                assertEquals(observedTime, rows.getObject(2, LocalDateTime.class).toInstant(ZoneOffset.UTC));
                assertFalse(rows.next());
            }
            c.rollback();
        }
        assertEquals(0, originalCount(device));
    }

    @Test
    void concurrentCrossTerminalReplayHasOneOriginalAndOneOutbox() throws Exception {
        String device = "Race-" + UUID.randomUUID();
        var a = terminal(81, device);
        var b = terminal(81, device);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var start = new CountDownLatch(1);
            var first = executor.submit(() -> {
                assertTrue(start.await(5, TimeUnit.SECONDS));
                var result = submit(a, 81, PROJECT, VEHICLE, device, "2", ORIGINAL);
                assertNull(TenantContextHolder.getTenantId());
                return result;
            });
            var second = executor.submit(() -> {
                assertTrue(start.await(5, TimeUnit.SECONDS));
                var result = submit(b, 81, PROJECT, VEHICLE, device, "2", ORIGINAL);
                assertNull(TenantContextHolder.getTenantId());
                return result;
            });
            start.countDown();
            var results = List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS));
            assertEquals(1, results.stream().filter(COMMITTED::equals).count());
            assertEquals(1, results.stream().filter(DUPLICATE_COMMITTED::equals).count());
            assertEquals(1, originalCount(device));
            try (var c = setup().getConnection();
                 var q = c.prepareStatement("SELECT COUNT(*) FROM sanitation_ingest_outbox o "
                         + "JOIN sanitation_ingest_event e ON o.event_id=e.id WHERE e.device_uid=?")) {
                q.setBytes(1, device.getBytes(StandardCharsets.US_ASCII));
                try (var row = q.executeQuery()) {
                    assertTrue(row.next());
                    assertEquals(1, row.getLong(1));
                }
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void actualOutboxConstraintFailureRollsBackOriginalAndExternalTransactionIsRefused() throws Exception {
        String device = "Rollback-" + UUID.randomUUID();
        var terminal = terminal(81, device);
        var ambient = new TransactionTemplate(transactions);
        assertEquals(EXTERNAL_TRANSACTION, ambient.execute(status ->
                submit(terminal, 81, PROJECT, VEHICLE, device, "3", ORIGINAL)));
        assertEquals(0, originalCount(device));
        try (var c = setup().getConnection(); var sql = c.createStatement()) {
            sql.execute("SET SESSION information_schema_stats_expiry=0");
            long next;
            try (var row = sql.executeQuery("SELECT AUTO_INCREMENT FROM information_schema.TABLES "
                    + "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sanitation_ingest_event'")) {
                assertTrue(row.next());
                next = row.getLong(1);
            }
            try (var q = c.prepareStatement("INSERT INTO sanitation_ingest_outbox "
                    + "(event_id,message_type,status,message_payload,tenant_id) VALUES (?,_binary'ORIGINAL_INGESTED','PENDING',0x00,81)")) {
                q.setLong(1, next);
                assertEquals(1, q.executeUpdate());
            }
        }
        assertEquals(UNAVAILABLE, submit(terminal, 81, PROJECT, VEHICLE, device, "3", ORIGINAL));
        assertEquals(0, originalCount(device));
    }

    @Test
    void rejectsDisconnectedMysqlAndUncertainCommitThenReauthenticates() throws Exception {
        String device = "Failure-" + UUID.randomUUID();
        var credential = terminal(81, device);
        faults.disconnect.set(true);
        assertEquals(UNAVAILABLE, submit(credential, 81, PROJECT, VEHICLE, device, "6", ORIGINAL));
        assertEquals(1, faults.disconnected.get());
        assertEquals(0, originalCount(device));

        faults.uncertainCommit.set(true);
        assertEquals(UNAVAILABLE, submit(credential, 81, PROJECT, VEHICLE, device, "6", ORIGINAL));
        assertEquals(1, faults.unknownCommits.get());
        assertEquals(1, originalCount(device));
        assertEquals(DUPLICATE_COMMITTED, submit(credential, 81, PROJECT, VEHICLE, device, "6", ORIGINAL));
    }

    @Test
    void staleAuthorizationIsRefusedAfterVerificationBeforeRowLocks() throws Exception {
        String device = "GrantRace-" + UUID.randomUUID();
        var terminal = terminal(81, device);
        faults.beforeTransaction.set(() -> {
            try (var c = source("lab_run", "ENG002G12_RUNTIME_PASSWORD").getConnection();
                 var q = c.prepareStatement("UPDATE sanitation_source_grant SET grant_version=2 WHERE terminal_id=?")) {
                q.setLong(1, terminal.id());
                assertEquals(1, q.executeUpdate());
            } catch (SQLException ex) {
                throw new IllegalStateException("Could not stage the fixture authorization change", ex);
            }
        });
        assertEquals(REJECTED, submit(terminal, 81, PROJECT, VEHICLE, device, "7", ORIGINAL));
        assertNull(faults.beforeTransaction.get());
        assertEquals(0, originalCount(device));
        assertEquals(COMMITTED, submit(terminal, 81, PROJECT, VEHICLE, device, "7", ORIGINAL));
    }

    @Test
    void absentOutboxAndRevokedGrantCannotYieldReliableSuccess() throws Exception {
        String device = "NoMessage-" + UUID.randomUUID();
        var terminal = terminal(81, device);
        var origin = OriginalBytes.copyOf(ORIGINAL);
        try (var c = setup().getConnection();
             var q = c.prepareStatement("INSERT INTO sanitation_ingest_event "
                     + "(issuer,device_uid,epoch,event_seq,raw_payload,payload_sha256,api_major,message_version,"
                     + "device_event_version,server_observed_time,terminal_id,source_grant_id,project_id,vehicle_id,"
                     + "credential_version,grant_version,tenant_id) "
                     + "VALUES (_binary'Issuer',?,1,4,?,UNHEX(?),1,?,?,UTC_TIMESTAMP(3),?,1,991,992,1,1,81)")) {
            q.setBytes(1, device.getBytes(StandardCharsets.US_ASCII));
            q.setBytes(2, ORIGINAL);
            q.setString(3, origin.sha256().hex());
            q.setBytes(4, VERSIONS.messageVersion().getBytes(StandardCharsets.UTF_8));
            q.setBytes(5, VERSIONS.deviceEventVersion().getBytes(StandardCharsets.UTF_8));
            q.setLong(6, terminal.id());
            assertEquals(1, q.executeUpdate());
        }
        assertEquals(UNAVAILABLE, submit(terminal, 81, PROJECT, VEHICLE, device, "4", ORIGINAL));
        try (var c = source("lab_run", "ENG002G12_RUNTIME_PASSWORD").getConnection();
             var q = c.prepareStatement("UPDATE sanitation_source_grant SET enabled=0, grant_version=2 WHERE terminal_id=?")) {
            q.setLong(1, terminal.id());
            assertEquals(1, q.executeUpdate());
        }
        assertEquals(REJECTED, submit(terminal, 81, PROJECT, VEHICLE, device, "5", ORIGINAL));
    }

    private IngestResult submit(Terminal fixture, long tenant, long project, long vehicle,
                                String device, String seq, byte[] payload) {
        var original = OriginalBytes.copyOf(payload);
        var request = new AuthorizationRequest(new TerminalId(fixture.uid()), new TenantRef(Long.toString(tenant)),
                DatabaseAuthorizationVerifier.resource(project, vehicle), DatabaseAuthorizationVerifier.INGEST);
        var identity = new SourceEventId("Issuer", device, Unsigned64.parse("1"), Unsigned64.parse(seq));
        try (var input = new IngressInput(fixture.token(), request, CODEC.write(VERSIONS), CODEC.write(identity),
                CODEC.write(new OriginalPayload(original, original.sha256())))) {
            return service.persist(input);
        }
    }

    private static long originalCount(String device) throws SQLException {
        try (var c = setup().getConnection();
             var q = c.prepareStatement("SELECT COUNT(*) FROM sanitation_ingest_event WHERE device_uid=?")) {
            q.setBytes(1, device.getBytes(StandardCharsets.US_ASCII));
            try (var row = q.executeQuery()) {
                row.next();
                return row.getLong(1);
            }
        }
    }

    private static LocalDateTime observedTime(String device) throws SQLException {
        try (var c = setup().getConnection();
             var q = c.prepareStatement("SELECT server_observed_time FROM sanitation_ingest_event WHERE device_uid=?")) {
            q.setBytes(1, device.getBytes(StandardCharsets.US_ASCII));
            try (var row = q.executeQuery()) {
                assertTrue(row.next());
                return row.getObject(1, LocalDateTime.class);
            }
        }
    }

    private static Terminal terminal(long tenant, String device) throws Exception {
        String uid = "Fixture-" + UUID.randomUUID();
        byte[] token = new byte[32];
        new SecureRandom().nextBytes(token);
        try (var c = setup().getConnection();
             var q = c.prepareStatement("INSERT INTO sanitation_terminal "
                     + "(terminal_uid,token_sha256,credential_version,expires_at,enabled,tenant_id)"
                     + "VALUES (?,?,1,UTC_TIMESTAMP(3)+INTERVAL 1 HOUR,1,?)",
                     java.sql.Statement.RETURN_GENERATED_KEYS)) {
            q.setBytes(1, uid.getBytes(StandardCharsets.US_ASCII));
            q.setBytes(2, MessageDigest.getInstance("SHA-256").digest(token));
            q.setLong(3, tenant);
            assertEquals(1, q.executeUpdate());
            long id;
            try (var keys = q.getGeneratedKeys()) {
                assertTrue(keys.next());
                id = keys.getLong(1);
            }
            try (var grant = c.prepareStatement("INSERT INTO sanitation_source_grant "
                    + "(terminal_id,issuer,device_uid,project_id,vehicle_id,grant_version,expires_at,enabled,tenant_id)"
                    + "VALUES (?,_binary'Issuer',?,991,992,1,UTC_TIMESTAMP(3)+INTERVAL 1 HOUR,1,?)")) {
                grant.setLong(1, id);
                grant.setBytes(2, device.getBytes(StandardCharsets.US_ASCII));
                grant.setLong(3, tenant);
                assertEquals(1, grant.executeUpdate());
            }
            return new Terminal(id, uid, token);
        }
    }

    private record Terminal(long id, String uid, byte[] token) {}

    private static MysqlDataSource setup() {
        return source("lab_migrate", "ENG002G12_MIGRATOR_PASSWORD");
    }

    private static MysqlDataSource source(String account, String passwordKey) {
        return source(account, passwordKey, null);
    }

    private static MysqlDataSource source(String account, String passwordKey, FixtureFaults faults) {
        String port = System.getenv("ENG002G12_INGRESS_PORT");
        String uuid = System.getenv("ENG002G12_INGRESS_UUID");
        assertNotNull(port);
        assertTrue(port.matches("[0-9]{4,5}") && Integer.parseInt(port) >= 32770 && Integer.parseInt(port) <= 65535);
        assertNotNull(uuid);
        assertTrue(uuid.matches("[0-9a-f-]{36}"));
        var source = new MysqlDataSource() {
            @Override
            public Connection getConnection(String user, String password) throws SQLException {
                var connection = super.getConnection(user, password);
                try (var statement = connection.createStatement(); var row = statement.executeQuery(
                        "SELECT @@server_uuid,@@report_host,DATABASE(),CURRENT_USER(),@@session.time_zone,VERSION()")) {
                    if (!row.next() || !uuid.equals(row.getString(1)) || !"eng002g12-isolated".equals(row.getString(2))
                            || !"sanitation_lab".equals(row.getString(3)) || !(account + "@%").equals(row.getString(4))
                            || !"+00:00".equals(row.getString(5)) || !"8.4.13".equals(row.getString(6))) {
                        throw new SQLException("Unexpected integration fixture identity");
                    }
                    return faults == null ? connection : faults.wrap(connection);
                } catch (SQLException ex) {
                    connection.close();
                    throw ex;
                }
            }
        };
        source.setURL("jdbc:mysql://127.0.0.1:" + port + "/sanitation_lab?sslMode=REQUIRED&connectionTimeZone=UTC");
        source.setUser(account);
        String password = System.getenv(passwordKey);
        assertNotNull(password);
        source.setPassword(password);
        return source;
    }

    /** Test-only fault injection on the already identity-checked fixture connection. */
    static final class FixtureFaults {
        final AtomicBoolean disconnect = new AtomicBoolean();
        final AtomicBoolean uncertainCommit = new AtomicBoolean();
        final AtomicInteger disconnected = new AtomicInteger();
        final AtomicInteger unknownCommits = new AtomicInteger();
        final AtomicReference<Runnable> beforeTransaction = new AtomicReference<>();

        Connection wrap(Connection connection) throws SQLException {
            if (disconnect.compareAndSet(true, false)) {
                try (var statement = connection.createStatement()) {
                    long connectionId;
                    try (var result = statement.executeQuery("SELECT CONNECTION_ID()")) {
                        if (!result.next()) throw new IllegalStateException("Missing fixture connection ID");
                        connectionId = result.getLong(1);
                    }
                    try {
                        statement.execute("KILL CONNECTION " + connectionId);
                    } catch (SQLException terminated) {
                        if (connection.isValid(2)) throw terminated;
                        disconnected.incrementAndGet();
                        throw terminated;
                    }
                    if (!connection.isValid(2)) {
                        disconnected.incrementAndGet();
                        throw new SQLRecoverableException("Fixture MySQL session was terminated");
                    }
                    throw new IllegalStateException("Fixture MySQL connection survived KILL");
                }
            }
            return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                    (proxy, method, args) -> {
                        try {
                            Object result = method.invoke(connection, args);
                            if (method.getName().equals("setAutoCommit") && Boolean.FALSE.equals(args[0])) {
                                Runnable change = beforeTransaction.getAndSet(null);
                                if (change != null) change.run();
                            }
                            if (method.getName().equals("commit") && uncertainCommit.compareAndSet(true, false)) {
                                unknownCommits.incrementAndGet();
                                throw new SQLRecoverableException("Simulated loss of commit response after server commit");
                            }
                            return result;
                        } catch (InvocationTargetException wrapped) {
                            throw wrapped.getCause();
                        }
                    });
        }
    }

    @Configuration(proxyBeanMethods = false)
    @Import({IngressConfiguration.class, TerminalIngressApiImpl.class, TerminalIngressServiceImpl.class,
            IngestServiceImpl.class})
    @ImportAutoConfiguration(MybatisPlusAutoConfiguration.class)
    @MapperScan(basePackageClasses = {TerminalMapper.class, IngestEventMapper.class})
    static class Fixture {
        @Bean FixtureFaults fixtureFaults() {
            return new FixtureFaults();
        }

        @Bean DataSource dataSource(FixtureFaults faults) {
            return source("lab_run", "ENG002G12_RUNTIME_PASSWORD", faults);
        }

        @Bean PlatformTransactionManager transactionManager(DataSource source) {
            return new DataSourceTransactionManager(source);
        }

        @Bean MybatisPlusInterceptor tenantInterceptor() {
            var plugins = new MybatisPlusInterceptor();
            plugins.addInnerInterceptor(new TenantLineInnerInterceptor(new TenantDatabaseInterceptor(new TenantProperties())));
            return plugins;
        }

        @Bean DefaultDBFieldHandler auditFill() {
            return new DefaultDBFieldHandler();
        }
    }
}
