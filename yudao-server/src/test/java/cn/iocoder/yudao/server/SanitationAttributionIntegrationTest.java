package cn.iocoder.yudao.server;

import cn.iocoder.yudao.framework.mybatis.core.handler.DefaultDBFieldHandler;
import cn.iocoder.yudao.framework.tenant.config.TenantProperties;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.tenant.core.db.TenantDatabaseInterceptor;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApiImpl;
import cn.iocoder.yudao.module.sanitation.base.api.RfidAttributionApiImpl;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.rfidbinding.RfidBindingMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint.ServicePointMapper;
import cn.iocoder.yudao.module.sanitation.device.api.VehicleAttributionApiImpl;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehiclehistory.VehicleHistoryMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.TerminalMapper;
import cn.iocoder.yudao.module.sanitation.device.service.terminal.TerminalIngressServiceImpl;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.IngestEventApiImpl;
import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestEventMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.message.BusinessInboxMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingRecordMapper;
import cn.iocoder.yudao.module.sanitation.operation.model.weighing.*;
import cn.iocoder.yudao.module.sanitation.operation.service.weighing.WeighingAttributionService;
import cn.iocoder.yudao.module.sanitation.operation.service.weighing.WeighingPersistenceService;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = SanitationAttributionIntegrationTest.Fixture.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@EnabledIfEnvironmentVariable(named = "ENG002G14_DATABASE_TEST", matches = "enabled")
class SanitationAttributionIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired WeighingPersistenceService service;
    @Autowired TerminalIngressServiceImpl terminals;

    @Test
    void resolvesHalfOpenHistoryAndNeverRewritesAnAcceptedSnapshot() {
        String nonce = UUID.randomUUID().toString().replace("-", "");
        byte[] uid = HexFormat.of().parseHex("e0" + nonce.substring(0, 14));
        long first = createProducer("a-" + nonce, "Original A");
        long second = createProducer("b-" + nonce, "Original B");
        var t0 = Instant.now().minusSeconds(60).truncatedTo(ChronoUnit.MILLIS);
        var t1 = t0.plusSeconds(10);
        var t2 = t0.plusSeconds(20);
        binding(uid, first, 1, 120, t0, t1);
        binding(uid, second, 2, 240, t2, null);
        long source = original(nonce, 1);
        TenantContextHolder.setTenantId(1301L);
        try {
            assertEquals(WeighingPersistenceService.Result.RECORDED, service.record(event(source, t0.plusSeconds(5), uid)));
            assertEquals("120:Original A:RESOLVED", attribution(source));
            jdbc.update("UPDATE sanitation_producer SET producer_name='Renamed' WHERE id=? AND tenant_id=1301", first);
            assertEquals(WeighingPersistenceService.Result.DUPLICATE, service.record(event(source, t2, uid)));
            assertEquals("120:Original A:RESOLVED", attribution(source));
            long boundary = original(nonce, 2);
            assertEquals(WeighingPersistenceService.Result.RECORDED, service.record(event(boundary, t1, uid)));
            assertEquals("?:?:UNBOUND", attribution(boundary));
            long inGap = original(nonce, 3);
            assertEquals(WeighingPersistenceService.Result.RECORDED, service.record(event(inGap, t1.plusSeconds(5), uid)));
            assertEquals("?:?:UNBOUND", attribution(inGap));
            long newBinding = original(nonce, 4);
            assertEquals(WeighingPersistenceService.Result.RECORDED, service.record(event(newBinding, t2, uid)));
            assertEquals("240:Original B:RESOLVED", attribution(newBinding));
            long afterwards = original(nonce, 5);
            assertEquals(WeighingPersistenceService.Result.RECORDED, service.record(event(afterwards, t2.plusSeconds(10), uid)));
            assertEquals("240:Original B:RESOLVED", attribution(afterwards));
            long delayed = original(nonce, 6);
            assertEquals(WeighingPersistenceService.Result.RECORDED, service.record(event(delayed, t0.plusSeconds(5), uid)));
            assertEquals("120:Renamed:RESOLVED", attribution(delayed));
            long unknown = original(nonce, 7);
            assertEquals(WeighingPersistenceService.Result.RECORDED, service.record(event(unknown, null, uid)));
            assertEquals("?:?:TIME_UNTRUSTED", attribution(unknown));
            long invalid = original(nonce, 8);
            assertEquals(WeighingPersistenceService.Result.RECORDED,
                    service.record(event(invalid, t2, new byte[]{0x01})));
            assertEquals("?:?:IDENTIFICATION_INVALID", attribution(invalid));
        } finally {
            TenantContextHolder.clear();
        }
    }

    @Test
    void actualMysqlOutboxConflictRollsBackAndRetryKeepsOneRecord() {
        String nonce = UUID.randomUUID().toString().replace("-", "");
        long source = original(nonce, 1);
        Long nextId = jdbc.execute((org.springframework.jdbc.core.ConnectionCallback<Long>) connection -> {
            try (var sql = connection.createStatement()) {
                sql.execute("SET SESSION information_schema_stats_expiry=0");
                try (var row = sql.executeQuery("""
                        SELECT AUTO_INCREMENT FROM information_schema.TABLES
                        WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sanitation_weighing_record'
                        """)) {
                    assertTrue(row.next());
                    return row.getLong(1);
                }
            }
        });
        assertEquals(1, jdbc.update("""
                INSERT INTO sanitation_business_outbox
                (aggregate_id,message_type,message_payload,status,tenant_id)
                VALUES (?,_binary'WEIGHING_RECORDED',0x00,'PENDING',1301)
                """, nextId));
        TenantContextHolder.setTenantId(1301L);
        try {
            var standard = event(source, null, HexFormat.of().parseHex("e004010203040501"));
            assertThrows(org.springframework.dao.DuplicateKeyException.class, () -> service.record(standard));
            assertEquals(0, jdbc.queryForObject("""
                    SELECT COUNT(*) FROM sanitation_business_inbox WHERE tenant_id=1301 AND source_event_id=?
                    """, Integer.class, source));
            assertEquals(0, jdbc.queryForObject("""
                    SELECT COUNT(*) FROM sanitation_weighing_record WHERE tenant_id=1301 AND source_event_id=?
                    """, Integer.class, source));
            assertEquals(0, jdbc.queryForObject("""
                    SELECT COUNT(*) FROM sanitation_weighing_detail WHERE tenant_id=1301 AND weighing_id=?
                    """, Integer.class, nextId));
            assertEquals(WeighingPersistenceService.Result.RECORDED, service.record(standard));
            assertEquals(WeighingPersistenceService.Result.DUPLICATE, service.record(standard));
            assertEquals(1, jdbc.queryForObject("""
                    SELECT COUNT(*) FROM sanitation_business_outbox o
                    JOIN sanitation_weighing_record r ON r.id=o.aggregate_id AND r.tenant_id=o.tenant_id
                    WHERE r.tenant_id=1301 AND r.source_event_id=?
                    """, Integer.class, source));
        } finally {
            TenantContextHolder.clear();
        }
    }

    @Test
    void rejectsOverlappingHistoricalMatchesAndUsesTheVehicleAtEventTime() {
        var nonce = UUID.randomUUID().toString().replace("-", "");
        long first = createProducer("overlap-a-" + nonce, "Overlap A");
        long second = createProducer("overlap-b-" + nonce, "Overlap B");
        byte[] key = HexFormat.of().parseHex("e0" + nonce.substring(0, 14));
        var start = Instant.now().minusSeconds(90).truncatedTo(ChronoUnit.MILLIS);
        binding(key, first, 1, 120, start, start.plusSeconds(20));
        binding(key, second, 2, 240, start.plusSeconds(10), start.plusSeconds(30));

        jdbc.update("INSERT INTO sanitation_vehicle(tenant_id,vehicle_code,status) VALUES (1301,?,0)", nonce);
        long vehicle = jdbc.queryForObject("SELECT id FROM sanitation_vehicle WHERE tenant_id=1301 AND vehicle_code=?",
                Long.class, nonce);
        jdbc.update("""
                INSERT INTO sanitation_vehicle_history(tenant_id,vehicle_id,project_id,plate_number,waste_type,version,valid_from,valid_to)
                VALUES (1301,?,13201,'Old plate','KITCHEN',1,?,?),
                       (1301,?,13201,'New plate','OTHER',2,?,NULL)
                """, vehicle, utc(start), utc(start.plusSeconds(40)), vehicle, utc(start.plusSeconds(40)));
        TenantContextHolder.setTenantId(1301L);
        try {
            long corrupted = original(nonce, 1, vehicle);
            assertThrows(IllegalStateException.class,
                    () -> service.record(event(corrupted, start.plusSeconds(15), key, vehicle)));
            assertEquals(0, jdbc.queryForObject("""
                    SELECT COUNT(*) FROM sanitation_business_inbox WHERE tenant_id=1301 AND source_event_id=?
                    """, Integer.class, corrupted));
            byte[] unknown = HexFormat.of().parseHex("e0" + nonce.substring(14, 28));
            long previous = original(nonce, 2, vehicle);
            assertEquals(WeighingPersistenceService.Result.RECORDED,
                    service.record(event(previous, start.plusSeconds(10), unknown, vehicle)));
            assertEquals("?:?:UNBOUND", attribution(previous));
            assertEquals("Old plate:KITCHEN", vehicleSnapshot(previous));
            long next = original(nonce, 3, vehicle);
            assertEquals(WeighingPersistenceService.Result.RECORDED,
                    service.record(event(next, start.plusSeconds(40), unknown, vehicle)));
            assertEquals("New plate:OTHER", vehicleSnapshot(next));

            jdbc.update("""
                    INSERT INTO sanitation_producer(tenant_id,project_id,producer_code,producer_name,producer_type,status)
                    VALUES (1301,13202,?,'Other project','MERCHANT',0)
                    """, nonce);
            jdbc.update("""
                    INSERT INTO sanitation_rfid_binding(tenant_id,project_id,identification_type,identification_namespace,
                    identification_value,producer_id,capacity_liter,version,valid_from)
                    SELECT tenant_id,project_id,'ISO15693_UID','GLOBAL',?,id,120,1,?
                    FROM sanitation_producer WHERE tenant_id=1301 AND project_id=13202 AND producer_code=?
                    """, unknown, utc(start), nonce);
            long otherProject = original(nonce, 4, vehicle);
            assertEquals(WeighingPersistenceService.Result.RECORDED,
                    service.record(event(otherProject, start.plusSeconds(40), unknown, vehicle)));
            assertEquals("?:?:PROJECT_MISMATCH", attribution(otherProject));
            assertEquals("?:?:UNBOUND", attribution(previous));
        } finally {
            TenantContextHolder.clear();
        }
    }

    @Test
    void snapshotsPropertySourceAndRejectsRevokedSourceGrants() {
        var nonce = UUID.randomUUID().toString().replace("-", "");
        long property = createProducer("property-" + nonce, "Property");
        jdbc.update("UPDATE sanitation_producer SET producer_type='PROPERTY' WHERE tenant_id=1301 AND id=?", property);
        jdbc.update("""
                INSERT INTO sanitation_service_point(tenant_id,project_id,producer_id,point_code,point_name,point_type,status)
                VALUES (1301,13201,?,?, 'Original unit', 'TENANT_UNIT',0)
                """, property, nonce);
        long point = jdbc.queryForObject("""
                SELECT id FROM sanitation_service_point WHERE tenant_id=1301 AND producer_id=? AND point_code=?
                """, Long.class, property, nonce);
        byte[] withSource = HexFormat.of().parseHex("e0" + nonce.substring(0, 14));
        byte[] onlyProperty = HexFormat.of().parseHex("e0" + nonce.substring(14, 28));
        var at = Instant.now().minusSeconds(3).truncatedTo(ChronoUnit.MILLIS);
        binding(withSource, property, 1, 120, at, null);
        binding(onlyProperty, property, 1, 120, at, null);
        jdbc.update("""
                UPDATE sanitation_rfid_binding SET service_point_id=?
                WHERE tenant_id=1301 AND project_id=13201 AND identification_value=? AND producer_id=?
                """, point, withSource, property);

        String store = "G14-SOURCE-" + nonce;
        jdbc.update("""
                INSERT INTO sanitation_source_grant(terminal_id,issuer,device_uid,project_id,vehicle_id,grant_version,
                expires_at,enabled,tenant_id) VALUES (13001,'G14-TEST',?,13201,13301,1,UTC_TIMESTAMP(3)+INTERVAL 1 HOUR,0,1301),
                (13002,'G14-TEST',?,13201,13301,2,UTC_TIMESTAMP(3)+INTERVAL 1 HOUR,1,1301)
                """, store, store);
        assertTrue(terminals.findSource(13001, 1301, "G14-TEST", store).isEmpty());
        assertEquals(2, terminals.findSource(13002, 1301, "G14-TEST", store).orElseThrow().grantVersion());
        assertTrue(terminals.findSource(13002, 1302, "G14-TEST", store).isEmpty());

        TenantContextHolder.setTenantId(1301L);
        try {
            long id = original(nonce, 1);
            assertEquals(WeighingPersistenceService.Result.RECORDED, service.record(event(id, at, withSource)));
            assertEquals("Original unit", sourceSnapshot(id));
            jdbc.update("UPDATE sanitation_service_point SET point_name='Renamed unit' WHERE tenant_id=1301 AND id=?", point);
            assertEquals(WeighingPersistenceService.Result.DUPLICATE, service.record(event(id, at, withSource)));
            assertEquals("Original unit", sourceSnapshot(id));
            long withoutPoint = original(nonce, 2);
            assertEquals(WeighingPersistenceService.Result.RECORDED, service.record(event(withoutPoint, at, onlyProperty)));
            assertEquals("120:Property:RESOLVED", attribution(withoutPoint));
            assertNull(sourceSnapshot(withoutPoint));
        } finally {
            TenantContextHolder.clear();
        }
    }

    private String sourceSnapshot(long source) {
        return jdbc.queryForObject("""
                SELECT d.service_point_name_snapshot FROM sanitation_weighing_detail d
                JOIN sanitation_weighing_record w ON w.id=d.weighing_id AND w.tenant_id=d.tenant_id
                WHERE w.tenant_id=1301 AND w.source_event_id=?
                """, String.class, source);
    }

    private String vehicleSnapshot(long source) {
        return jdbc.queryForObject("""
                SELECT CONCAT(vehicle_plate_snapshot, ':', waste_type) FROM sanitation_weighing_record
                WHERE tenant_id=1301 AND source_event_id=?
                """, String.class, source);
    }

    private static LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private long createProducer(String key, String name) {
        jdbc.update("""
                INSERT INTO sanitation_producer(tenant_id,project_id,producer_code,producer_name,producer_type,status)
                VALUES (1301,13201,?,?,'ENTERPRISE',0)
                """, key, name);
        return jdbc.queryForObject("SELECT id FROM sanitation_producer WHERE tenant_id=1301 AND project_id=13201 AND producer_code=?",
                Long.class, key);
    }

    private void binding(byte[] uid, long producer, int version, int capacity, Instant start, Instant end) {
        jdbc.update("""
                INSERT INTO sanitation_rfid_binding(tenant_id,project_id,identification_type,identification_namespace,
                identification_value,producer_id,capacity_liter,version,valid_from,valid_to)
                VALUES (1301,13201,'ISO15693_UID','GLOBAL',?,?,?,?,?,?)
                """, uid, producer, capacity, version, LocalDateTime.ofInstant(start, ZoneOffset.UTC),
                end == null ? null : LocalDateTime.ofInstant(end, ZoneOffset.UTC));
    }

    private long original(String nonce, int seq) {
        return original(nonce, seq, 13301);
    }

    private long original(String nonce, int seq, long vehicle) {
        jdbc.update("""
                INSERT INTO sanitation_ingest_event(issuer,device_uid,epoch,event_seq,raw_payload,payload_sha256,
                api_major,message_version,device_event_version,server_observed_time,terminal_id,source_grant_id,project_id,
                vehicle_id,credential_version,grant_version,tenant_id)
                VALUES ('G14-SYNTHETIC',?,0,?,'isolated-authenticated-fixture',
                UNHEX(SHA2('isolated-authenticated-fixture',256)),1,'1','1',UTC_TIMESTAMP(3),13001,13101,13201,?,1,1,1301)
                """, nonce, seq, vehicle);
        long id = jdbc.queryForObject("""
                SELECT id FROM sanitation_ingest_event WHERE issuer='G14-SYNTHETIC' AND device_uid=? AND event_seq=?
                """, Long.class, nonce, seq);
        jdbc.update("""
                INSERT INTO sanitation_ingest_outbox(event_id,message_type,status,message_payload,tenant_id)
                VALUES (?,?,'PUBLISHED','isolated-authenticated-fixture',1301)
                """, id, OriginalIngestedMessage.TYPE);
        return id;
    }

    private static StandardWeighingEvent event(long id, Instant time, byte[] uid) {
        return event(id, time, uid, 13301L);
    }

    private static StandardWeighingEvent event(long id, Instant time, byte[] uid, long vehicle) {
        var none = new WeightMeasurement(null, null, null);
        var detail = new BinMeasurement(1, null, "ISO15693_UID", uid, "VERIFIED", null, null, "UNATTRIBUTED", none);
        return new StandardWeighingEvent(id, 1301L, 13201L, vehicle, time, null, Instant.now(),
                time == null ? "UNVERIFIED" : "VERIFIED_DEVICE_TIME", none, WeighingMode.SINGLE_BIN,
                MeasurementStatus.UNVERIFIED, null, null, null, null, null, "g14-isolated", List.of(detail));
    }

    private String attribution(long source) {
        return jdbc.queryForObject("""
                SELECT concat(coalesce(d.capacity_liter,'?'),':',coalesce(d.producer_name_snapshot,'?'),':',d.attribution_status)
                FROM sanitation_weighing_detail d JOIN sanitation_weighing_record w ON w.id=d.weighing_id AND w.tenant_id=d.tenant_id
                WHERE w.tenant_id=1301 AND w.source_event_id=?
                """, String.class, source);
    }

    @Configuration(proxyBeanMethods = false)
    @ImportAutoConfiguration(MybatisPlusAutoConfiguration.class)
    @Import({IngestEventApiImpl.class, RfidAttributionApiImpl.class, VehicleAttributionApiImpl.class,
            WeighingPersistenceService.class, WeighingAttributionService.class, TerminalIngressServiceImpl.class})
    @MapperScan(basePackageClasses = {IngestEventMapper.class, RfidBindingMapper.class, ProjectMapper.class,
            ProducerMapper.class, ServicePointMapper.class, VehicleHistoryMapper.class,
            WeighingRecordMapper.class, BusinessInboxMapper.class, TerminalMapper.class})
    static class Fixture {
        @Bean ProjectAccessApi projectAccess(ProjectMapper projects) {
            return new ProjectAccessApiImpl(null, projects);
        }
        @Bean DataSource dataSource() {
            String port = System.getenv("ENG002G14_DB_PORT");
            String uuid = System.getenv("ENG002G14_DB_UUID");
            if (port == null || !port.matches("[0-9]{4,5}") || Integer.parseInt(port) <= 1024
                    || Integer.parseInt(port) == 3306 || Integer.parseInt(port) > 65535 || uuid == null) {
                throw new IllegalArgumentException("Expected isolated fixture identity");
            }
            var source = new MysqlDataSource() {
                @Override
                public Connection getConnection(String user, String password) throws SQLException {
                    var c = super.getConnection(user, password);
                    try (var q = c.createStatement(); var row = q.executeQuery("""
                            SELECT @@server_uuid,@@report_host,DATABASE(),CURRENT_USER(),@@session.time_zone,VERSION()
                            """)) {
                        if (!row.next() || !uuid.equals(row.getString(1)) || !"eng002g14-isolated".equals(row.getString(2))
                                || !"sanitation_lab".equals(row.getString(3)) || !"lab_web_run@%".equals(row.getString(4))
                                || !"+00:00".equals(row.getString(5)) || !row.getString(6).startsWith("8.4.")) {
                            throw new SQLException("Unexpected isolated fixture identity");
                        }
                        return c;
                    } catch (SQLException error) {
                        c.close();
                        throw error;
                    }
                }
            };
            source.setURL("jdbc:mysql://127.0.0.1:" + port + "/sanitation_lab?sslMode=REQUIRED&connectionTimeZone=UTC");
            source.setUser("lab_web_run");
            source.setPassword(System.getenv("ENG002G14_DB_RUNTIME_PASSWORD"));
            return source;
        }
        @Bean JdbcTemplate jdbcTemplate(DataSource source) { return new JdbcTemplate(source); }
        @Bean DataSourceTransactionManager transactionManager(DataSource source) { return new DataSourceTransactionManager(source); }
        @Bean DefaultDBFieldHandler auditFill() { return new DefaultDBFieldHandler(); }
        @Bean MybatisPlusInterceptor tenantInterceptor() {
            var adapter = new MybatisPlusInterceptor();
            adapter.addInnerInterceptor(new TenantLineInnerInterceptor(new TenantDatabaseInterceptor(new TenantProperties())));
            return adapter;
        }
    }
}
