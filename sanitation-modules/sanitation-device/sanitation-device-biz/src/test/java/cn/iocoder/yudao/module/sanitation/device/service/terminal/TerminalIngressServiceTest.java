package cn.iocoder.yudao.module.sanitation.device.service.terminal;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.tenant.config.TenantProperties;
import cn.iocoder.yudao.framework.tenant.core.db.TenantDatabaseInterceptor;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.terminal.SourceGrantDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.terminal.TerminalDO;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.SourceGrantMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.TerminalMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.mysql.cj.jdbc.MysqlDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.Mockito.*;

class TerminalIngressServiceTest {
    private final TerminalMapper terminals = mock(TerminalMapper.class);
    private final SourceGrantMapper grants = mock(SourceGrantMapper.class);
    private final TerminalIngressService service = new TerminalIngressServiceImpl(terminals, grants);

    @AfterEach
    void clearTenant() {
        TenantContextHolder.clear();
    }

    @Test
    void verifiesOnlyDigestAndRestoresTenantAfterFailure() throws Exception {
        TenantContextHolder.setTenantId(91L);
        TerminalDO terminal = new TerminalDO();
        terminal.setId(1L);
        terminal.setTenantId(3L);
        terminal.setTerminalUid("Terminal-1".getBytes(StandardCharsets.US_ASCII));
        terminal.setCredentialVersion(2L);
        terminal.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).plusHours(1));
        terminal.setEnabled(true);
        byte[] token = new byte[32];
        new SecureRandom().nextBytes(token);
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(token);
        when(terminals.findByDigest(aryEq(digest))).thenAnswer(call -> {
            assertTrue(TenantContextHolder.isIgnore());
            return terminal;
        });
        assertEquals(3, service.authenticate(token).orElseThrow().tenantId());
        assertEquals(91L, TenantContextHolder.getTenantId());
        assertFalse(TenantContextHolder.isIgnore());
        terminal.setEnabled(false);
        assertTrue(service.authenticate(token).isEmpty());
        terminal.setEnabled(true);
        terminal.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).minusHours(1));
        assertTrue(service.authenticate(token).isEmpty());
        assertTrue(service.authenticate(new byte[31]).isEmpty());
        when(terminals.findByDigest(aryEq(digest))).thenThrow(new IllegalStateException("unavailable"));
        assertThrows(RuntimeException.class, () -> service.authenticate(token));
        assertEquals(91L, TenantContextHolder.getTenantId());
        assertFalse(TenantContextHolder.isIgnore());
    }

    @Test
    void usesTrustedTenantAndRejectsAmbiguousOrCrossTenantGrants() {
        TenantContextHolder.setTenantId(91L);
        SourceGrantDO grant = new SourceGrantDO();
        grant.setId(1L);
        grant.setTerminalId(2L);
        grant.setTenantId(3L);
        grant.setProjectId(4L);
        grant.setVehicleId(5L);
        grant.setGrantVersion(1L);
        grant.setEnabled(true);
        grant.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).plusHours(1));
        when(grants.findActive(eq(2L), any(), any(), any(), eq(false))).thenAnswer(call -> {
            assertEquals(3L, TenantContextHolder.getTenantId());
            assertFalse(TenantContextHolder.isIgnore());
            return List.of(grant);
        });
        assertEquals(4, service.findSource(2, 3, "Issuer", "Device").orElseThrow().projectId());
        assertEquals(91L, TenantContextHolder.getTenantId());
        grant.setTenantId(91L);
        assertTrue(service.findSource(2, 3, "Issuer", "Device").isEmpty());
        when(grants.findActive(eq(2L), any(), any(), any(), eq(false))).thenReturn(List.of(grant, grant));
        assertTrue(service.findSource(2, 3, "Issuer", "Device").isEmpty());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "ENG002G12_AUTH_DB_TEST", matches = "enabled")
    void validatesRealMysqlCredentialAndSourceGrant() throws Exception {
        var migrator = labSource("lab_migrate", "ENG002G12_MIGRATOR_PASSWORD");
        var runtime = labSource("lab_run", "ENG002G12_RUNTIME_PASSWORD");
        var configuration = new MybatisConfiguration(new Environment("eng002g12",
                new JdbcTransactionFactory(), runtime));
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setLocalCacheScope(org.apache.ibatis.session.LocalCacheScope.STATEMENT);
        var interceptors = new MybatisPlusInterceptor();
        interceptors.addInnerInterceptor(new TenantLineInnerInterceptor(
                new TenantDatabaseInterceptor(new TenantProperties())));
        configuration.addInterceptor(interceptors);
        configuration.addMapper(TerminalMapper.class);
        configuration.addMapper(SourceGrantMapper.class);
        var factory = new MybatisSqlSessionFactoryBuilder().build(configuration);
        byte[] token = new byte[32];
        byte[] rotated = new byte[32];
        new SecureRandom().nextBytes(token);
        new SecureRandom().nextBytes(rotated);
        long id;
        String uid = "fixture-" + UUID.randomUUID();
        try (var setup = migrator.getConnection();
             var insert = setup.prepareStatement("INSERT INTO sanitation_terminal "
                     + "(terminal_uid,token_sha256,credential_version,expires_at,enabled,tenant_id)"
                     + "VALUES (?,?,1,UTC_TIMESTAMP(3)+INTERVAL 1 HOUR,1,82)",
                     java.sql.Statement.RETURN_GENERATED_KEYS)) {
            insert.setBytes(1, uid.getBytes(StandardCharsets.US_ASCII));
            insert.setBytes(2, MessageDigest.getInstance("SHA-256").digest(token));
            assertEquals(1, insert.executeUpdate());
            try (var keys = insert.getGeneratedKeys()) {
                assertTrue(keys.next());
                id = keys.getLong(1);
            }
            fixtureGrant(setup, id, 82);
            fixtureGrant(setup, id, 83);
        }
        try (var session = factory.openSession(true); var updates = runtime.getConnection();
             var setup = migrator.getConnection()) {
            var actual = new TerminalIngressServiceImpl(session.getMapper(TerminalMapper.class),
                    session.getMapper(SourceGrantMapper.class));
            TenantContextHolder.setTenantId(99L);
            assertEquals(uid, actual.authenticate(token).orElseThrow().terminalUid());
            assertEquals(991, actual.findSource(id, 82, "Issuer", "Device").orElseThrow().projectId());
            assertTrue(actual.findSource(id, 82, "issuer", "Device").isEmpty());
            byte[] wrong = token.clone();
            wrong[0] ^= 1;
            assertTrue(actual.authenticate(wrong).isEmpty());
            fixtureGrant(setup, id, 82);
            session.clearCache();
            assertTrue(actual.findSource(id, 82, "Issuer", "Device").isEmpty());
            try (var change = updates.prepareStatement("UPDATE sanitation_terminal SET enabled=0 WHERE id=?")) {
                change.setLong(1, id);
                assertEquals(1, change.executeUpdate());
            }
            assertTrue(actual.authenticate(token).isEmpty());
            try (var change = updates.prepareStatement("UPDATE sanitation_terminal SET enabled=1,"
                    + " token_sha256=?, credential_version=2 WHERE id=?")) {
                change.setBytes(1, MessageDigest.getInstance("SHA-256").digest(rotated));
                change.setLong(2, id);
                assertEquals(1, change.executeUpdate());
            }
            assertTrue(actual.authenticate(token).isEmpty());
            assertEquals(2, actual.authenticate(rotated).orElseThrow().credentialVersion());
            try (var change = updates.prepareStatement("UPDATE sanitation_terminal "
                    + "SET expires_at=UTC_TIMESTAMP(3)-INTERVAL 1 SECOND WHERE id=?")) {
                change.setLong(1, id);
                assertEquals(1, change.executeUpdate());
            }
            assertTrue(actual.authenticate(rotated).isEmpty());
            assertEquals(99L, TenantContextHolder.getTenantId());
            assertFalse(TenantContextHolder.isIgnore());
        }
    }

    private static void fixtureGrant(Connection setup, long terminal, long tenant) throws SQLException {
        try (var insert = setup.prepareStatement("INSERT INTO sanitation_source_grant "
                + "(terminal_id,issuer,device_uid,project_id,vehicle_id,grant_version,expires_at,enabled,tenant_id)"
                + "VALUES (?,_binary'Issuer',_binary'Device',991,992,1,UTC_TIMESTAMP(3)+INTERVAL 1 HOUR,1,?)")) {
            insert.setLong(1, terminal);
            insert.setLong(2, tenant);
            assertEquals(1, insert.executeUpdate());
        }
    }

    private static MysqlDataSource labSource(String account, String passwordKey) {
        String port = System.getenv("ENG002G12_AUTH_PORT");
        String uuid = System.getenv("ENG002G12_AUTH_UUID");
        assertNotNull(port);
        assertTrue(port.matches("[0-9]{4,5}") && Integer.parseInt(port) > 1024
                && Integer.parseInt(port) <= 65535 && !port.equals("3306") && !port.equals("32768"));
        assertNotNull(uuid);
        assertTrue(uuid.matches("[0-9a-f-]{36}") && !uuid.equals("228ca61e-f78b-11f1-b7b7-46c74fa29921"));
        var source = new MysqlDataSource() {
            @Override
            public Connection getConnection(String user, String password) throws SQLException {
                var connection = super.getConnection(user, password);
                try (var statement = connection.createStatement(); var row = statement.executeQuery(
                        "SELECT @@server_uuid,@@report_host,DATABASE(),CURRENT_USER(),@@session.time_zone,VERSION()")) {
                    if (!row.next() || !uuid.equals(row.getString(1)) || !"eng002g12-isolated".equals(row.getString(2))
                            || !"sanitation_lab".equals(row.getString(3)) || !(account + "@%").equals(row.getString(4))
                            || !"+00:00".equals(row.getString(5)) || !"8.4.13".equals(row.getString(6))) {
                        throw new SQLException("Unexpected isolated database identity");
                    }
                    return connection;
                } catch (SQLException failure) {
                    connection.close();
                    throw failure;
                }
            }
        };
        source.setURL("jdbc:mysql://127.0.0.1:" + port + "/sanitation_lab?sslMode=REQUIRED&connectionTimeZone=UTC");
        source.setUser(account);
        String secret = System.getenv(passwordKey);
        assertNotNull(secret);
        source.setPassword(secret);
        return source;
    }
}
