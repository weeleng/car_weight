package cn.iocoder.yudao.server;

import cn.iocoder.yudao.framework.mybatis.core.handler.DefaultDBFieldHandler;
import cn.iocoder.yudao.framework.tenant.config.TenantProperties;
import cn.iocoder.yudao.framework.tenant.core.db.TenantDatabaseInterceptor;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApiImpl;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.TerminalMapper;
import cn.iocoder.yudao.module.sanitation.device.service.terminal.TerminalIngressServiceImpl;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.IngestEventApiImpl;
import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.config.IngressConfiguration;
import cn.iocoder.yudao.module.sanitation.event.config.MobaTestIngressConfiguration;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestEventMapper;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestResult;
import cn.iocoder.yudao.module.sanitation.event.service.ingest.IngestServiceImpl;
import cn.iocoder.yudao.module.sanitation.event.service.ingress.MobaTestIngressService;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingRecordMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.message.BusinessInboxMapper;
import cn.iocoder.yudao.module.sanitation.operation.service.weighing.WeighingPersistenceService;
import cn.iocoder.yudao.module.sanitation.operation.service.weighing.WeighingProjectionService;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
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

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes=SanitationWeighingIntegrationTest.Fixture.class,
        properties="spring.config.location=classpath:application-sanitation-test.yaml,classpath:application-eng002g13-test.yaml",
        webEnvironment=SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("eng002g13-test")
@EnabledIfEnvironmentVariable(named="ENG002G13_DATABASE_TEST",matches="enabled")
class SanitationWeighingIntegrationTest {
    @Autowired MobaTestIngressService ingress;
    @Autowired WeighingProjectionService business;

    @Test void authenticatesBothFixedReportsAndCommitsOneWeighingPerOriginal() throws Exception {
        var a = original("sample-a.raw");
        var b = original("sample-b.raw");
        String ta = bearer("ENG002G13_TOKEN_A"), tb = bearer("ENG002G13_TOKEN_B");
        assertEquals(IngestResult.REJECTED, ingress.receive(ta, b));
        assertEquals(IngestResult.REJECTED, ingress.receive(tb, a));
        assertEquals(IngestResult.REJECTED, ingress.receive("Bearer " + "0".repeat(64), a));
        accepts(ingress.receive(ta, a));
        accepts(ingress.receive(tb, b));
        assertEquals(IngestResult.DUPLICATE_COMMITTED, ingress.receive(ta, a));
        byte[] different = java.util.Arrays.copyOf(a, a.length + 1);
        different[a.length] = (byte) ' ';
        assertEquals(IngestResult.REJECTED, ingress.receive(ta, different));
        var first = findOriginal(13201, a);
        var second = findOriginal(13202, b);
        try (var c = source("lab_run", "ENG002G13_RUNTIME_PASSWORD").getConnection();
             var q = c.prepareStatement("INSERT INTO sanitation_ingest_event "
                     + "(issuer,device_uid,epoch,event_seq,raw_payload,payload_sha256,api_major,message_version,"
                     + "device_event_version,server_observed_time,terminal_id,source_grant_id,project_id,vehicle_id,"
                     + "credential_version,grant_version,tenant_id) SELECT issuer,device_uid,epoch,event_seq,"
                     + "raw_payload,payload_sha256,api_major,message_version,device_event_version,server_observed_time,"
                     + "13002,13102,13203,13302,credential_version,grant_version,1302 FROM sanitation_ingest_event WHERE id=?")) {
            q.setLong(1, first.sourceEventId());
            var failure = assertThrows(java.sql.SQLIntegrityConstraintViolationException.class, q::executeUpdate);
            assertEquals("23000", failure.getSQLState());
            assertEquals(1062, failure.getErrorCode());
        }
        assertEquals(WeighingProjectionService.Outcome.REFUSE, business.consume(
                new OriginalIngestedMessage(1302, first.sourceEventId(), first.originalSha256())));
        var workers = Executors.newFixedThreadPool(2);
        try {
            var left = workers.submit(() -> business.consume(first));
            var right = workers.submit(() -> business.consume(first));
            assertEquals(WeighingProjectionService.Outcome.ACKNOWLEDGE, left.get(20, TimeUnit.SECONDS));
            assertEquals(WeighingProjectionService.Outcome.ACKNOWLEDGE, right.get(20, TimeUnit.SECONDS));
        } finally {
            workers.shutdownNow();
        }
        assertEquals(WeighingProjectionService.Outcome.ACKNOWLEDGE, business.consume(second));
        try (var c = setup().getConnection(); var q = c.prepareStatement(
                "SELECT COUNT(*),SUM(net_weight),SUM(measurement_status='CONFIRMED'),SUM(occurred_at IS NULL) "
                        + "FROM sanitation_weighing_record WHERE tenant_id=1301 AND source_event_id IN (?,?)")) {
            q.setLong(1, first.sourceEventId());
            q.setLong(2, second.sourceEventId());
            try (var rs = q.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(2, rs.getInt(1));
                assertEquals(0, rs.getBigDecimal(2).compareTo(new java.math.BigDecimal("60")));
                assertEquals(0, rs.getInt(3));
                assertEquals(2, rs.getInt(4));
            }
        }
        assertEquals(2, countForPair("sanitation_business_inbox", first, second));
        try (var c = setup().getConnection(); var q = c.prepareStatement(
                "SELECT COUNT(*) FROM sanitation_business_outbox o JOIN sanitation_weighing_record r "
                        + "ON o.aggregate_id=r.id WHERE o.tenant_id=1301 AND r.source_event_id IN (?,?)")) {
            q.setLong(1, first.sourceEventId()); q.setLong(2, second.sourceEventId());
            try (var rs = q.executeQuery()) {
                assertTrue(rs.next()); assertEquals(2, rs.getLong(1));
            }
        }
    }

    @Test void actualOutboxConstraintRollsBackBusinessTransactionAndMalformedInputIsRecorded() throws Exception {
        var forced = synthetic(original("sample-a.raw"));
        try (var c = setup().getConnection(); var q = c.createStatement()) {
            q.execute("SET SESSION information_schema_stats_expiry=0");
            long next;
            try (var rows = q.executeQuery("SELECT AUTO_INCREMENT FROM information_schema.TABLES "
                    + "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sanitation_weighing_record'")) {
                assertTrue(rows.next());
                next = rows.getLong(1);
            }
            try (var insert = c.prepareStatement("INSERT INTO sanitation_business_outbox "
                    + "(aggregate_id,message_type,message_payload,status,tenant_id) "
                    + "VALUES (?,_binary'WEIGHING_RECORDED',0x00,'PENDING',1301)")) {
                insert.setLong(1, next);
                assertEquals(1, insert.executeUpdate());
            }
        }
        assertThrows(org.springframework.dao.DuplicateKeyException.class, () -> business.consume(forced));
        assertEquals(0, countForPair("sanitation_business_inbox", forced, forced));
        assertEquals(0, countForPair("sanitation_weighing_record", forced, forced));
        var malformed = synthetic(new byte[]{0});
        assertEquals(WeighingProjectionService.Outcome.ACKNOWLEDGE, business.consume(malformed));
        assertEquals(WeighingProjectionService.Outcome.ACKNOWLEDGE, business.consume(malformed));
        assertEquals(1, countForPair("sanitation_business_inbox", malformed, malformed));
        assertEquals(0, countForPair("sanitation_weighing_record", malformed, malformed));
        try (var c = setup().getConnection(); var q = c.prepareStatement(
                "SELECT processing_status,failure_code FROM sanitation_business_inbox WHERE source_event_id=?")) {
            q.setLong(1, malformed.sourceEventId());
            try (var row = q.executeQuery()) {
                assertTrue(row.next());
                assertEquals("REJECTED", row.getString(1));
                assertEquals("INVALID_WEIGHING_PROJECTION", row.getString(2));
            }
        }
    }

    private static OriginalIngestedMessage synthetic(byte[] bytes) throws Exception {
        var digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes);
        try (var c = setup().getConnection();
             var q = c.prepareStatement("INSERT INTO sanitation_ingest_event "
                     + "(issuer,device_uid,epoch,event_seq,raw_payload,payload_sha256,api_major,message_version,"
                     + "device_event_version,server_observed_time,terminal_id,source_grant_id,project_id,vehicle_id,"
                     + "credential_version,grant_version,tenant_id) VALUES (_binary'MOBA-TEST',?,0,0,?,?,"
                     + "1,_binary'MOBA-ISOLATED',_binary'MOBA-4',UTC_TIMESTAMP(3),13001,13101,13201,13301,1,1,1301)",
                     java.sql.Statement.RETURN_GENERATED_KEYS)) {
            q.setBytes(1, ("Fixture-" + java.util.UUID.randomUUID()).getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            q.setBytes(2, bytes);
            q.setBytes(3, digest);
            assertEquals(1, q.executeUpdate());
            long id;
            try (var keys = q.getGeneratedKeys()) {
                assertTrue(keys.next()); id = keys.getLong(1);
            }
            try (var out = c.prepareStatement("INSERT INTO sanitation_ingest_outbox "
                    + "(event_id,message_type,message_payload,status,tenant_id) "
                    + "VALUES (?,_binary'ORIGINAL_INGESTED',?,'PENDING',1301)")) {
                out.setLong(1, id);
                out.setBytes(2, bytes);
                assertEquals(1, out.executeUpdate());
            }
            return new OriginalIngestedMessage(1301, id, java.util.HexFormat.of().formatHex(digest));
        }
    }

    private static void accepts(IngestResult status) {
        assertTrue(status == IngestResult.COMMITTED || status == IngestResult.DUPLICATE_COMMITTED, status::name);
    }

    private long countForPair(String table, OriginalIngestedMessage a, OriginalIngestedMessage b) throws SQLException {
        try (var c = setup().getConnection(); var q = c.prepareStatement("SELECT COUNT(*) FROM " + table
                + " WHERE tenant_id=1301 AND source_event_id IN (?,?)")) {
            q.setLong(1, a.sourceEventId()); q.setLong(2, b.sourceEventId());
            try (var r = q.executeQuery()) { assertTrue(r.next()); return r.getLong(1); }
        }
    }

    static OriginalIngestedMessage findOriginal(long project, byte[] bytes) throws SQLException {
        try (var c = setup().getConnection(); var q = c.prepareStatement(
                "SELECT id,HEX(payload_sha256),raw_payload FROM sanitation_ingest_event"
                        + " WHERE tenant_id=1301 AND project_id=? AND issuer=_binary'MOBA-TEST'")) {
            q.setLong(1, project);
            try (var rs = q.executeQuery()) {
                assertTrue(rs.next());
                var result = new OriginalIngestedMessage(1301, rs.getLong(1), rs.getString(2).toLowerCase(java.util.Locale.ROOT));
                assertArrayEquals(bytes, rs.getBytes(3));
                assertFalse(rs.next());
                return result;
            }
        }
    }

    static String bearer(String name) {
        String token = System.getenv(name);
        assertNotNull(token);
        assertTrue(token.matches("[a-f0-9]{64}"));
        return "Bearer " + token;
    }

    static byte[] original(String name) throws Exception {
        return Files.readAllBytes(Path.of(System.getProperty("eng002g13.samples")).resolve(name));
    }

    static MysqlDataSource setup() {
        return source("lab_migrate", "ENG002G13_MIGRATOR_PASSWORD");
    }

    static MysqlDataSource source(String account, String passwordKey) {
        String port = System.getenv("ENG002G13_DB_PORT");
        String uuid = System.getenv("ENG002G13_DB_UUID");
        assertNotNull(port);
        assertTrue(port.matches("[0-9]{4,5}") && Integer.parseInt(port) > 1024
                && Integer.parseInt(port) <= 65535 && !port.equals("3306"));
        assertNotNull(uuid);
        var source = new MysqlDataSource() {
            @Override
            public Connection getConnection(String user, String password) throws SQLException {
                var c = super.getConnection(user, password);
                try (var q = c.createStatement(); var row = q.executeQuery(
                        "SELECT @@server_uuid,@@report_host,DATABASE(),CURRENT_USER(),@@session.time_zone,VERSION()")) {
                    if (!row.next() || !uuid.equals(row.getString(1)) || !"eng002g13-isolated".equals(row.getString(2))
                            || !"sanitation_lab".equals(row.getString(3)) || !(account+"@%").equals(row.getString(4))
                            || !"+00:00".equals(row.getString(5)) || !row.getString(6).startsWith("8.4.")) {
                        throw new SQLException("Invalid fixture identity");
                    }
                    return c;
                } catch (SQLException failure) {
                    c.close();
                    throw failure;
                }
            }
        };
        source.setURL("jdbc:mysql://127.0.0.1:"+port+"/sanitation_lab?sslMode=REQUIRED&connectionTimeZone=UTC");
        source.setUser(account);
        source.setPassword(System.getenv(passwordKey));
        return source;
    }

    @Configuration(proxyBeanMethods=false)
    @Import({IngressConfiguration.class, MobaTestIngressConfiguration.class, TerminalIngressApiImpl.class,
            TerminalIngressServiceImpl.class, IngestServiceImpl.class, IngestEventApiImpl.class,
            WeighingPersistenceService.class, WeighingProjectionService.class})
    @ImportAutoConfiguration(MybatisPlusAutoConfiguration.class)
    @MapperScan(basePackageClasses={TerminalMapper.class,IngestEventMapper.class,WeighingRecordMapper.class,BusinessInboxMapper.class})
    static class Fixture {
        @Bean DataSource dataSource() { return source("lab_run", "ENG002G13_RUNTIME_PASSWORD"); }
        @Bean PlatformTransactionManager transactionManager(DataSource source) { return new DataSourceTransactionManager(source); }
        @Bean DefaultDBFieldHandler auditFill() { return new DefaultDBFieldHandler(); }
        @Bean MybatisPlusInterceptor tenantInterceptor() {
            var plugins = new MybatisPlusInterceptor();
            plugins.addInnerInterceptor(new TenantLineInnerInterceptor(new TenantDatabaseInterceptor(new TenantProperties())));
            plugins.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
            return plugins;
        }
    }
}
