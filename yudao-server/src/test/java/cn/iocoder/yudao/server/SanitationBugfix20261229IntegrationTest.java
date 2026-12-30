package cn.iocoder.yudao.server;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle.vo.VehicleSaveReqVO;
import cn.iocoder.yudao.module.sanitation.device.service.vehicle.VehicleService;
import cn.iocoder.yudao.module.system.api.tenant.TenantRowLockApi;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "BUGFIX_R1_HTTP_TEST", matches = "enabled")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SanitationBugfix20261229IntegrationTest {
    static final long TENANT_A = 3101L;
    static final long TENANT_B = 3102L;
    static final long PROJECT_A = 31101L;
    static final long PROJECT_B = 31102L;
    static final long PROJECT_OTHER = 31103L;
    static final long PROJECT_CROSS = 31211L;
    static final long USER_ADMIN = 31001L;
    static final long USER_GRANT_MEMBER = 31002L;
    static final long USER_QUERY_ONLY = 31003L;
    static final long USER_SCOPE_A = 31004L;
    static final long USER_CROSS = 31005L;
    static final long VEHICLE_CURRENT = 31501L;
    static final long VEHICLE_MOVED = 31502L;
    static final long VEHICLE_AMBIGUOUS = 31503L;
    static final long DEVICE_CURRENT = 31701L;
    static final long DEVICE_OLD = 31702L;
    static final long DEVICE_GAP = 31703L;
    static final long DEVICE_AMBIGUOUS = 31704L;
    static final long DEVICE_STOCK = 31705L;
    static final long WEIGHING_RECORD = 31901L;
    static final String ADMIN_USERNAME = "r1admin";
    static final String GRANT_MEMBER_USERNAME = "r1grantmember";
    static final String QUERY_ONLY_USERNAME = "r1queryonly";
    static final String SCOPE_A_USERNAME = "r1scopea";
    static final String CROSS_USERNAME = "r1cross";
    static final String DISABLED_CANDIDATE_ID = "31032";

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final List<Map<String, Object>> OBSERVATIONS =
            Collections.synchronizedList(new ArrayList<>());
    private static final AtomicLong SEQUENCE = new AtomicLong();

    @LocalServerPort
    private int port;
    @Autowired
    private DataSource dataSource;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private TenantRowLockApi tenantLocks;
    @Autowired
    private VehicleService vehicleService;

    private JdbcTemplate jdbc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        if (!"enabled".equals(System.getenv("BUGFIX_R1_HTTP_TEST"))) return;
        registry.add("spring.datasource.dynamic.datasource.master.url", () -> requiredEnv("BUGFIX_R1_DB_URL"));
        registry.add("spring.datasource.dynamic.datasource.slave.url", () -> requiredEnv("BUGFIX_R1_DB_URL"));
        registry.add("spring.datasource.dynamic.datasource.master.username", () -> requiredEnv("BUGFIX_R1_DB_USER"));
        registry.add("spring.datasource.dynamic.datasource.slave.username", () -> requiredEnv("BUGFIX_R1_DB_USER"));
        registry.add("spring.datasource.dynamic.datasource.master.password", () -> requiredEnv("BUGFIX_R1_DB_PASSWORD"));
        registry.add("spring.datasource.dynamic.datasource.slave.password", () -> requiredEnv("BUGFIX_R1_DB_PASSWORD"));
        registry.add("spring.data.redis.host", () -> requiredEnv("BUGFIX_R1_REDIS_HOST"));
        registry.add("spring.data.redis.port", () -> requiredEnv("BUGFIX_R1_REDIS_PORT"));
        registry.add("spring.data.redis.password", () -> requiredEnv("BUGFIX_R1_REDIS_PASSWORD"));
        registry.add("spring.data.redis.database", () -> "0");
        registry.add("spring.rabbitmq.host", () -> requiredEnv("BUGFIX_R1_RABBIT_HOST"));
        registry.add("spring.rabbitmq.port", () -> requiredEnv("BUGFIX_R1_RABBIT_PORT"));
        registry.add("spring.rabbitmq.username", () -> requiredEnv("BUGFIX_R1_RABBIT_USERNAME"));
        registry.add("spring.rabbitmq.password", () -> requiredEnv("BUGFIX_R1_RABBIT_PASSWORD"));
        registry.add("spring.rabbitmq.virtual-host", () -> requiredEnv("BUGFIX_R1_RABBIT_VHOST"));
        registry.add("spring.rabbitmq.listener.simple.auto-startup", () -> "false");
        registry.add("spring.rabbitmq.listener.direct.auto-startup", () -> "false");
        registry.add("yudao.captcha.enable", () -> "false");
        registry.add("yudao.security.mock-enable", () -> "false");
        registry.add("yudao.sanitation.ingest-relay.enabled", () -> "false");
        registry.add("spring.quartz.auto-startup", () -> "false");
        registry.add("spring.boot.admin.client.enabled", () -> "false");
        registry.add("spring.sql.init.mode", () -> "never");
        registry.add("flowable.database-schema-update", () -> "false");
    }

    @BeforeEach
    void setUp() {
        jdbc = new JdbcTemplate(dataSource);
        clearContext();
    }

    @AfterEach
    void tearDown() {
        clearContext();
    }

    @AfterAll
    static void writeEvidence() throws Exception {
        String output = System.getenv("BUGFIX_R1_OUT_DIR");
        if (output == null || output.isBlank()) return;
        Files.createDirectories(Path.of(output));
        Files.writeString(Path.of(output, "integration-observations.json"),
                JSON.writerWithDefaultPrettyPrinter().writeValueAsString(OBSERVATIONS) + "\n",
                StandardCharsets.UTF_8);
    }

    @Test
    void tenantRowLockRejectsUntrustedOrInvalidTransactionContext() {
        setSecurity(USER_ADMIN, TENANT_A);
        assertThrows(RuntimeException.class, tenantLocks::lockCurrentTenant,
                "lock without a transaction must be rejected");

        TransactionTemplate wrongIsolation = transaction(TransactionDefinition.ISOLATION_REPEATABLE_READ, false);
        IllegalStateException isolationError = assertThrows(IllegalStateException.class,
                () -> wrongIsolation.executeWithoutResult(status -> tenantLocks.lockCurrentTenant()));
        assertEquals("Tenant lock requires an active READ_COMMITTED write transaction", isolationError.getMessage());

        TransactionTemplate readOnly = transaction(TransactionDefinition.ISOLATION_READ_COMMITTED, true);
        assertThrows(IllegalStateException.class,
                () -> readOnly.executeWithoutResult(status -> tenantLocks.lockCurrentTenant()));

        TransactionTemplate valid = transaction(TransactionDefinition.ISOLATION_READ_COMMITTED, false);
        ServiceException ignored;
        TenantContextHolder.setIgnore(true);
        try {
            ignored = assertThrows(ServiceException.class,
                    () -> valid.executeWithoutResult(status -> tenantLocks.lockCurrentTenant()));
            assertEquals(GlobalErrorCodeConstants.FORBIDDEN.getCode(), ignored.getCode());
        } finally {
            TenantContextHolder.setIgnore(false);
        }

        TenantContextHolder.setTenantId(TENANT_B);
        ServiceException wrongTenant = assertThrows(ServiceException.class,
                () -> valid.executeWithoutResult(status -> tenantLocks.lockCurrentTenant()));
        assertEquals(GlobalErrorCodeConstants.FORBIDDEN.getCode(), wrongTenant.getCode());
        TenantContextHolder.setTenantId(TENANT_A);

        SecurityContextHolder.clearContext();
        ServiceException missingLogin = assertThrows(ServiceException.class,
                () -> valid.executeWithoutResult(status -> tenantLocks.lockCurrentTenant()));
        assertEquals(GlobalErrorCodeConstants.FORBIDDEN.getCode(), missingLogin.getCode());

        observe("rv01-tenant-lock-guards", Map.of(
                "noTransaction", "REJECTED",
                "wrongIsolation", isolationError.getClass().getSimpleName(),
                "readOnly", "REJECTED",
                "tenantIgnore", ignored.getCode(),
                "wrongTenant", wrongTenant.getCode(),
                "missingLogin", missingLogin.getCode()));
    }

    @Test
    void tenantLockAndVehicleWriteUseSameTransactionConnectionAndRollback() throws Exception {
        long project = createProject(TENANT_A, USER_ADMIN, "TX");
        String code = "R1TX" + suffix();
        String plate = "R1TX" + suffix().toUpperCase();
        setSecurity(USER_ADMIN, TENANT_A);
        AtomicLong connectionId = new AtomicLong(-1);
        AtomicLong vehicleId = new AtomicLong(-1);
        try {
            TransactionTemplate tx = transaction(TransactionDefinition.ISOLATION_READ_COMMITTED, false);
            tx.executeWithoutResult(status -> {
                try {
                    long before = jdbc.queryForObject("SELECT CONNECTION_ID()", Long.class);
                    tenantLocks.lockCurrentTenant();
                    long afterLock = jdbc.queryForObject("SELECT CONNECTION_ID()", Long.class);
                    long created = vehicleService.create(new VehicleSaveReqVO(
                            null, code, project, plate, "KITCHEN", null, 0, "RV-01 same transaction"));
                    long afterWrite = jdbc.queryForObject("SELECT CONNECTION_ID()", Long.class);
                    assertEquals(before, afterLock);
                    assertEquals(before, afterWrite);
                    connectionId.set(before);
                    vehicleId.set(created);
                    assertEquals(1, jdbc.queryForObject(
                            "SELECT COUNT(*) FROM sanitation_vehicle_history WHERE tenant_id=? AND vehicle_id=?",
                            Integer.class, TENANT_A, created));
                    try (Connection external = fixtureConnection()) {
                        assertEquals(0, scalarInt(external,
                                "SELECT COUNT(*) FROM sanitation_vehicle_history WHERE tenant_id=? AND vehicle_id=?",
                                TENANT_A, created));
                        try (PreparedStatement lock = external.prepareStatement(
                                "SELECT id FROM system_tenant WHERE id=? FOR UPDATE NOWAIT")) {
                            lock.setLong(1, TENANT_A);
                            assertThrows(SQLException.class, lock::executeQuery,
                                    "tenant row lock must remain held by the outer transaction");
                        }
                    }
                } catch (Exception error) {
                    throw new RuntimeException(error);
                } finally {
                    status.setRollbackOnly();
                }
            });
            try (Connection external = fixtureConnection()) {
                assertEquals(0, scalarInt(external,
                        "SELECT COUNT(*) FROM sanitation_vehicle WHERE tenant_id=? AND vehicle_code=?",
                        TENANT_A, code));
                assertEquals(0, scalarInt(external,
                        "SELECT COUNT(*) FROM sanitation_vehicle_history WHERE tenant_id=? AND vehicle_id=?",
                        TENANT_A, vehicleId.get()));
            }
            observe("rv01-same-connection-and-rollback", Map.of(
                    "connectionId", connectionId.get(),
                    "vehicleId", vehicleId.get(),
                    "externalNowait", "BLOCKED",
                    "rollbackResidue", 0));
        } finally {
            deleteVehicles(TENANT_A, List.of(code));
            deleteProjects(TENANT_A, List.of(project));
        }
    }

    @Test
    void concurrentCreatesOnSameProjectAndAcrossProjectsLeaveSingleOwner() throws Exception {
        String token = login(TENANT_A, ADMIN_USERNAME);
        long sameA = createProject(TENANT_A, USER_ADMIN, "SAME-A");
        long sameB = createProject(TENANT_A, USER_ADMIN, "SAME-B");
        long crossA = createProject(TENANT_A, USER_ADMIN, "CROSS-A");
        long crossB = createProject(TENANT_A, USER_ADMIN, "CROSS-B");
        String sameCodeA = "R1S" + suffix();
        String sameCodeB = "R1S" + suffix();
        String crossCodeA = "R1C" + suffix();
        String crossCodeB = "R1C" + suffix();
        String samePlate = "R1SAME" + suffix().toUpperCase();
        String crossPlate = "R1CROSS" + suffix().toUpperCase();
        try {
            RaceOutcome same = runLockedRace(sameA,
                    () -> createVehicle(token, TENANT_A, sameA, sameCodeA, samePlate),
                    () -> createVehicle(token, TENANT_A, sameA, sameCodeB, samePlate));
            assertSingleCreatorResult(same, TENANT_A, samePlate, List.of(sameCodeA, sameCodeB));
            observe("rv01-same-project-create-race", raceDetail("same-project", same, TENANT_A, samePlate));

            RaceOutcome cross = runLockedRace(crossA,
                    () -> createVehicle(token, TENANT_A, crossA, crossCodeA, crossPlate),
                    () -> createVehicle(token, TENANT_A, crossB, crossCodeB, crossPlate));
            assertSingleCreatorResult(cross, TENANT_A, crossPlate, List.of(crossCodeA, crossCodeB));
            observe("rv01-cross-project-create-race", raceDetail("cross-project", cross, TENANT_A, crossPlate));
        } finally {
            deleteVehicles(TENANT_A, List.of(sameCodeA, sameCodeB, crossCodeA, crossCodeB));
            deleteProjects(TENANT_A, List.of(sameA, sameB, crossA, crossB));
        }
    }

    @Test
    void concurrentAssignsAndCreateAssignRaceRollBackTheLoser() throws Exception {
        String token = login(TENANT_A, ADMIN_USERNAME);
        long p1 = createProject(TENANT_A, USER_ADMIN, "ASYNC-A");
        long p2 = createProject(TENANT_A, USER_ADMIN, "ASYNC-B");
        String v1Code = "R1V" + suffix();
        String v2Code = "R1V" + suffix();
        String oldPlate1 = "R1OLD1" + suffix().toUpperCase();
        String oldPlate2 = "R1OLD2" + suffix().toUpperCase();
        String targetPlate = "R1TARGET" + suffix().toUpperCase();
        String assignedVehicle2Code = "R1V" + suffix();
        String raceCreateCode = "R1V" + suffix();
        try {
            long v1 = ok(createVehicle(token, TENANT_A, p1, v1Code, oldPlate1)).asLong();
            long v2 = ok(createVehicle(token, TENANT_A, p2, v2Code, oldPlate2)).asLong();
            RaceOutcome assignRace = runLockedRace(p1,
                    () -> assignVehicle(token, TENANT_A, v1, p1, targetPlate, 1),
                    () -> assignVehicle(token, TENANT_A, v2, p2, targetPlate, 1));
            assertSingleAssignWinner(assignRace, TENANT_A, v1, v2, targetPlate, oldPlate2);
            observe("rv01-assign-assign-race", raceDetail("assign-assign", assignRace, TENANT_A, targetPlate));

            String oldPlate3 = "R1OLD3" + suffix().toUpperCase();
            long v3 = ok(createVehicle(token, TENANT_A, p2, assignedVehicle2Code, oldPlate3)).asLong();
            String racePlate = "R1RACE" + suffix().toUpperCase();
            RaceOutcome createAssign = runLockedRace(p1,
                    () -> createVehicle(token, TENANT_A, p1, raceCreateCode, racePlate),
                    () -> assignVehicle(token, TENANT_A, v3, p2, racePlate, 1));
            ok(createAssign.first());
            assertBusinessError(createAssign.second(), GlobalErrorCodeConstants.BAD_REQUEST.getCode());
            assertEquals(1, activePlateCount(TENANT_A, racePlate));
            assertEquals(1, countHistory(TENANT_A, v3, 1, oldPlate3));
            observe("rv01-create-assign-race", raceDetail("create-assign", createAssign, TENANT_A, racePlate));
            deleteVehicles(TENANT_A, List.of(assignedVehicle2Code));
        } finally {
            deleteVehicles(TENANT_A, List.of(v1Code, v2Code, assignedVehicle2Code, raceCreateCode));
            deleteProjects(TENANT_A, List.of(p1, p2));
        }
    }

    @Test
    void currentVehiclePlateCheckPassesAndTenantsAreIndependent() throws Exception {
        String adminToken = login(TENANT_A, ADMIN_USERNAME);
        String crossToken = login(TENANT_B, CROSS_USERNAME);
        long p1 = createProject(TENANT_A, USER_ADMIN, "ISO-A");
        long p2 = createProject(TENANT_B, USER_CROSS, "ISO-B");
        String code1 = "R1I" + suffix();
        String code2 = "R1I" + suffix();
        String ownPlate = "R1OWN" + suffix().toUpperCase();
        String sharedPlate = "R1SHARED" + suffix().toUpperCase();
        try {
            long vehicleId = ok(createVehicle(adminToken, TENANT_A, p1, code1, ownPlate)).asLong();
            JsonNode update = http("PUT", "/sanitation/vehicle/update", TENANT_A, adminToken,
                    vehicleBody(vehicleId, p1, code1, ownPlate, 1L, "self plate"));
            ok(update);
            assertEquals(1, activePlateCount(TENANT_A, ownPlate));

            CyclicBarrier barrier = new CyclicBarrier(2);
            ExecutorService pool = Executors.newFixedThreadPool(2);
            try {
                Future<JsonNode> left = pool.submit(() -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    return createVehicle(adminToken, TENANT_A, p1, code1 + "T", sharedPlate);
                });
                Future<JsonNode> right = pool.submit(() -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    return createVehicle(crossToken, TENANT_B, p2, code2, sharedPlate);
                });
                ok(left.get(30, TimeUnit.SECONDS));
                ok(right.get(30, TimeUnit.SECONDS));
            } finally {
                pool.shutdownNow();
            }
            assertEquals(1, activePlateCount(TENANT_A, sharedPlate));
            assertEquals(1, activePlateCount(TENANT_B, sharedPlate));
            observe("rv01-tenant-isolation-and-self-check", Map.of(
                    "selfUpdate", "PASS",
                    "tenantARows", 1,
                    "tenantBRows", 1));
        } finally {
            deleteVehicles(TENANT_A, List.of(code1, code1 + "T"));
            deleteVehicles(TENANT_B, List.of(code2));
            deleteProjects(TENANT_A, List.of(p1));
            deleteProjects(TENANT_B, List.of(p2));
        }
    }

    @Test
    void devicePlateMappingRespectsHistoryTimeProjectAndTenantScope() throws Exception {
        String scopeToken = login(TENANT_A, SCOPE_A_USERNAME);
        String adminToken = login(TENANT_A, ADMIN_USERNAME);
        String crossToken = login(TENANT_B, CROSS_USERNAME);

        JsonNode history = ok(http("GET", path("/sanitation/device/history-page",
                Map.of("projectId", PROJECT_A)), TENANT_A, scopeToken, null)).path("list");
        assertEquals("R1-CURRENT-A", findById(history, DEVICE_CURRENT).path("vehiclePlateNumber").asText());
        assertEquals(PROJECT_A, findById(history, DEVICE_CURRENT).path("projectId").asLong());
        JsonNode old = findById(history, DEVICE_OLD);
        assertEquals("R1-HIST-A", old.path("vehiclePlateNumber").asText());
        assertFalse(old.toString().contains("R1-HIST-B"));
        assertEquals(ProjectName(PROJECT_A), old.path("projectName").asText());
        assertNullJson(findById(history, DEVICE_GAP).path("vehiclePlateNumber"));
        assertNullJson(findById(history, DEVICE_AMBIGUOUS).path("vehiclePlateNumber"));

        JsonNode unauthorized = ok(http("GET", path("/sanitation/device/history-page",
                Map.of("projectId", PROJECT_B)), TENANT_A, scopeToken, null));
        assertEquals(0, unauthorized.path("total").asLong());
        JsonNode cross = ok(http("GET", path("/sanitation/device/history-page",
                Map.of("projectId", PROJECT_A)), TENANT_B, crossToken, null));
        assertEquals(0, cross.path("total").asLong());

        JsonNode stockPage = ok(http("GET", "/sanitation/device/page", TENANT_A, adminToken, null));
        JsonNode stock = findById(stockPage.path("list"), DEVICE_STOCK);
        assertNullJson(stock.path("projectId"));
        assertNullJson(stock.path("projectName"));
        assertNullJson(stock.path("vehicleId"));
        assertNullJson(stock.path("vehiclePlateNumber"));

        observe("rv02-device-plate-scope", Map.of(
                "current", "R1-CURRENT-A",
                "endedHistorical", "R1-HIST-A",
                "gap", "null",
                "ambiguous", "null",
                "stock", "null-no-npe",
                "crossTenantRows", cross.path("total").asLong()));
    }

    @Test
    void vehicleHistorySearchUsesAuthorizedHistoryAndCapsDatabaseResults() throws Exception {
        String adminToken = login(TENANT_A, ADMIN_USERNAME);
        String scopeToken = login(TENANT_A, SCOPE_A_USERNAME);
        String crossToken = login(TENANT_B, CROSS_USERNAME);
        Map<String, Object> before = weighingSnapshot();
        List<Long> extraVehicles = new ArrayList<>();
        try {
            JsonNode currentOld = ok(http("GET", path("/sanitation/vehicle/search",
                    Map.of("keyword", "R1-HIST-A")), TENANT_A, adminToken, null));
            assertEquals(0, currentOld.size());
            JsonNode currentNew = ok(http("GET", path("/sanitation/vehicle/search",
                    Map.of("keyword", "R1-HIST-B")), TENANT_A, adminToken, null));
            assertEquals(1, currentNew.size());
            assertEquals(VEHICLE_MOVED, currentNew.get(0).path("id").asLong());

            JsonNode transferred = ok(http("GET", path("/sanitation/vehicle/history-search",
                    Map.of("keyword", "R1-HIST-A", "projectId", PROJECT_A)), TENANT_A, scopeToken, null));
            assertEquals(1, transferred.size());
            assertEquals(VEHICLE_MOVED, transferred.get(0).path("id").asLong());
            assertEquals("R1-HIST-A", transferred.get(0).path("plateNumber").asText());
            assertEquals(PROJECT_A, transferred.get(0).path("projectId").asLong());
            assertNullJson(transferred.get(0).path("vehicleCode"));
            assertNullJson(transferred.get(0).path("wasteType"));
            assertNullJson(transferred.get(0).path("status"));

            JsonNode deduplicated = ok(http("GET", path("/sanitation/vehicle/history-search",
                    Map.of("keyword", "R1-HIST")), TENANT_A, adminToken, null));
            assertEquals(1, deduplicated.size());
            assertEquals("R1-HIST-B", deduplicated.get(0).path("plateNumber").asText());

            assertEquals(0, ok(http("GET", path("/sanitation/vehicle/history-search",
                    Map.of("keyword", "R1-HIST-B")), TENANT_A, scopeToken, null)).size());
            assertBusinessError(http("GET", path("/sanitation/vehicle/history-search",
                    Map.of("keyword", "R1-HIST", "projectId", PROJECT_B)), TENANT_A, scopeToken, null), 403);
            assertBusinessError(http("GET", path("/sanitation/vehicle/history-search",
                    Map.of("keyword", "R1-HIST", "projectId", PROJECT_A)), TENANT_B, crossToken, null), 403);
            assertBusinessError(http("GET", path("/sanitation/vehicle/history-search",
                    Map.of("keyword", "A", "projectId", PROJECT_A)), TENANT_A, adminToken, null), 400);
            assertBusinessError(http("GET", path("/sanitation/vehicle/history-search",
                    Map.of("keyword", "A".repeat(129), "projectId", PROJECT_A)), TENANT_A, adminToken, null), 400);
            assertBusinessError(http("GET", path("/sanitation/vehicle/history-search",
                    Map.of("keyword", "R1-HIST", "projectId", 0)), TENANT_A, adminToken, null), 400);

            String limitToken = suffix().toUpperCase();
            for (int i = 0; i < 12; i++) {
                long vehicleId = uniqueId();
                extraVehicles.add(vehicleId);
                insertVehicleWithHistory(TENANT_A, vehicleId, PROJECT_A,
                        "R1LIMIT" + limitToken + String.format("%02d", i), "2026-02-01 00:00:00.000");
            }
            JsonNode limited = ok(http("GET", path("/sanitation/vehicle/history-search",
                    Map.of("keyword", "R1LIMIT" + limitToken, "projectId", PROJECT_A)), TENANT_A, scopeToken, null));
            assertEquals(10, limited.size());
            assertEquals(10, limited.findValues("id").stream().map(JsonNode::asLong).distinct().count());

            JsonNode weighing = ok(http("GET", path("/sanitation/weighing/page",
                    Map.of("projectId", PROJECT_A, "vehicleId", VEHICLE_MOVED, "pageNo", 1, "pageSize", 10)),
                    TENANT_A, scopeToken, null));
            assertEquals(1, weighing.path("list").size());
            assertEquals(WEIGHING_RECORD, weighing.path("list").get(0).path("id").asLong());
            assertEquals("R1-HIST-A", weighing.path("list").get(0).path("vehiclePlateSnapshot").asText());
            assertEquals("R1 项目 A", weighing.path("list").get(0).path("projectNameSnapshot").asText());
            assertEquals(before, weighingSnapshot());
            observe("rv03-history-search-and-snapshot", Map.of(
                    "transferredVehicleId", VEHICLE_MOVED,
                    "dedupCount", deduplicated.size(),
                    "limitCount", limited.size(),
                    "weighingId", WEIGHING_RECORD));
        } finally {
            if (!extraVehicles.isEmpty()) deleteVehiclesByIds(TENANT_A, extraVehicles);
        }
    }

    @Test
    void projectUserSearchRequiresGrantAndProjectAdministratorAtHttpBoundary() throws Exception {
        String adminToken = login(TENANT_A, ADMIN_USERNAME);
        String grantToken = login(TENANT_A, GRANT_MEMBER_USERNAME);
        String queryToken = login(TENANT_A, QUERY_ONLY_USERNAME);
        String crossToken = login(TENANT_B, CROSS_USERNAME);

        JsonNode allowed = ok(http("GET", path("/sanitation/project-user/user-search",
                Map.of("projectId", PROJECT_A, "keyword", "R1候选")), TENANT_A, grantToken, null));
        assertEquals(10, allowed.size());
        assertTrue(allowed.findValuesAsText("id").stream().noneMatch(DISABLED_CANDIDATE_ID::equals));
        for (JsonNode row : allowed) {
            Set<String> fields = new HashSet<>();
            row.fieldNames().forEachRemaining(fields::add);
            assertEquals(Set.of("id", "username", "nickname"), fields);
        }
        assertEquals(10, allowed.findValues("id").stream().map(JsonNode::asLong).distinct().count());
        assertTrue(distinctCandidateDepts(allowed) >= 2);

        assertBusinessError(http("GET", path("/sanitation/project-user/user-search",
                Map.of("projectId", PROJECT_B, "keyword", "R1候选")), TENANT_A, grantToken, null), 403);
        assertBusinessError(http("GET", path("/sanitation/project-user/user-search",
                Map.of("projectId", PROJECT_A, "keyword", "R1候选")), TENANT_A, queryToken, null), 403);
        assertBusinessError(http("GET", path("/sanitation/project-user/user-search",
                Map.of("projectId", PROJECT_OTHER, "keyword", "R1候选")), TENANT_A, grantToken, null), 403);
        assertBusinessError(http("GET", path("/sanitation/project-user/user-search",
                Map.of("projectId", PROJECT_A, "keyword", "R1候选")), TENANT_B, crossToken, null), 403);
        assertBusinessError(http("GET", path("/sanitation/project-user/user-search",
                Map.of("keyword", "R1候选")), TENANT_A, adminToken, null), 400);
        assertBusinessError(http("GET", path("/sanitation/project-user/user-search",
                Map.of("projectId", 0, "keyword", "R1候选")), TENANT_A, adminToken, null), 400);
        assertBusinessError(http("GET", path("/sanitation/project-user/user-search",
                Map.of("projectId", "not-a-number", "keyword", "R1候选")), TENANT_A, adminToken, null), 400);
        assertBusinessError(http("GET", path("/sanitation/project-user/user-search",
                Map.of("projectId", PROJECT_A, "keyword", "R1候选")), TENANT_A, null, null), 401);

        observe("rv05-member-search-permissions", Map.of(
                "grantProjectAdmin", "PASS",
                "grantProjectMember", 403,
                "queryOnly", 403,
                "sameTenantUnauthorized", 403,
                "crossTenant", 403,
                "invalidProject", 400,
                "missingLogin", 401));
    }

    private RaceOutcome runLockedRace(long blockedProject, Callable<JsonNode> first,
                                      Callable<JsonNode> second) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try (Connection control = fixtureConnection(); Connection observer = fixtureConnection()) {
            control.setAutoCommit(false);
            lockProject(control, TENANT_A, blockedProject);
            Future<JsonNode> a = pool.submit(first);
            waitForLockWait(observer, "sanitation_project", 1, 20_000);
            assertFalse(a.isDone(), "first transaction must remain blocked on the project row lock");
            long projectWaits = lockWaitCount(observer, "sanitation_project");
            Future<JsonNode> b = pool.submit(second);
            waitForLockWait(observer, "system_tenant", 1, 20_000);
            assertFalse(b.isDone(), "second transaction must wait on the tenant row lock");
            long tenantWaits = lockWaitCount(observer, "system_tenant");
            control.rollback();
            JsonNode left = a.get(30, TimeUnit.SECONDS);
            JsonNode right = b.get(30, TimeUnit.SECONDS);
            return new RaceOutcome(left, right, projectWaits, tenantWaits);
        } finally {
            pool.shutdownNow();
        }
    }

    private void assertSingleCreatorResult(RaceOutcome outcome, long tenant, String plate, List<String> codes)
            throws Exception {
        ok(outcome.first());
        assertBusinessError(outcome.second(), GlobalErrorCodeConstants.BAD_REQUEST.getCode());
        assertEquals(1, activePlateCount(tenant, plate));
        assertEquals(1, countVehiclesByCodes(tenant, codes));
        assertEquals(1, countHistoriesByCodes(tenant, codes));
    }

    private void assertSingleAssignWinner(RaceOutcome outcome, long tenant, long firstVehicle,
                                          long secondVehicle, String plate, String secondOldPlate)
            throws Exception {
        ok(outcome.first());
        assertBusinessError(outcome.second(), GlobalErrorCodeConstants.BAD_REQUEST.getCode());
        assertEquals(1, activePlateCount(tenant, plate));
        assertEquals(2, currentHistoryVersion(tenant, firstVehicle));
        assertEquals(plate, currentHistoryPlate(tenant, firstVehicle));
        assertEquals(1, currentHistoryVersion(tenant, secondVehicle));
        assertEquals(secondOldPlate, currentHistoryPlate(tenant, secondVehicle));
        assertEquals(1, historyCount(tenant, secondVehicle));
    }

    private Map<String, Object> raceDetail(String kind, RaceOutcome outcome, long tenant, String plate)
            throws Exception {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("kind", kind);
        detail.put("firstCode", outcome.first().path("code").asInt(-1));
        detail.put("secondCode", outcome.second().path("code").asInt(-1));
        detail.put("projectLockWaits", outcome.projectWaits());
        detail.put("tenantLockWaits", outcome.tenantWaits());
        detail.put("activePlateRows", activePlateCount(tenant, plate));
        return detail;
    }

    private void lockProject(Connection connection, long tenant, long project) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM sanitation_project WHERE tenant_id=? AND id=? FOR UPDATE")) {
            statement.setLong(1, tenant);
            statement.setLong(2, project);
            try (ResultSet row = statement.executeQuery()) {
                assertTrue(row.next(), "project fixture missing");
            }
        }
    }

    private void waitForLockWait(Connection observer, String table, int expected, long timeoutMillis)
            throws Exception {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        long observed = 0;
        while (System.nanoTime() < deadline) {
            observed = lockWaitCount(observer, table);
            if (observed >= expected) {
                observe("rv01-db-lock-barrier", Map.of("table", table, "waits", observed));
                return;
            }
            Thread.sleep(25);
        }
        throw new AssertionError("Timed out waiting for " + expected + " lock wait(s) on " + table
                + ", observed " + observed);
    }

    private long lockWaitCount(Connection observer, String table) throws SQLException {
        try (PreparedStatement statement = observer.prepareStatement("""
                SELECT COUNT(*) FROM performance_schema.data_lock_waits w
                JOIN performance_schema.data_locks l
                  ON w.REQUESTING_ENGINE_LOCK_ID = l.ENGINE_LOCK_ID
                WHERE l.OBJECT_SCHEMA = DATABASE() AND l.OBJECT_NAME = ?
                """)) {
            statement.setString(1, table);
            try (ResultSet row = statement.executeQuery()) {
                assertTrue(row.next());
                return row.getLong(1);
            }
        }
    }

    private JsonNode createVehicle(String token, long tenant, long project, String code, String plate)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", project);
        body.put("vehicleCode", code);
        body.put("plateNumber", plate);
        body.put("wasteType", "KITCHEN");
        body.put("status", 0);
        return http("POST", "/sanitation/vehicle/create", tenant, token, body);
    }

    private JsonNode assignVehicle(String token, long tenant, long vehicle, long project,
                                   String plate, long version) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", vehicle);
        body.put("projectId", project);
        body.put("plateNumber", plate);
        body.put("wasteType", "KITCHEN");
        body.put("expectedVersion", version);
        body.put("status", 0);
        return http("POST", "/sanitation/vehicle/assign", tenant, token, body);
    }

    private Map<String, Object> vehicleBody(long vehicle, long project, String code, String plate,
                                            long version, String remark) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", vehicle);
        body.put("projectId", project);
        body.put("vehicleCode", code);
        body.put("plateNumber", plate);
        body.put("wasteType", "KITCHEN");
        body.put("expectedVersion", version);
        body.put("status", 0);
        body.put("remark", remark);
        return body;
    }

    private long createProject(long tenant, long user, String marker) throws Exception {
        long id = uniqueId();
        String code = "R1P-" + marker + "-" + suffix();
        try (Connection connection = fixtureConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement project = connection.prepareStatement(
                    "INSERT INTO sanitation_project (id,tenant_id,project_code,project_name,status) VALUES (?,?,?,?,0)");
                 PreparedStatement member = connection.prepareStatement(
                         "INSERT INTO sanitation_project_user (tenant_id,project_id,user_id,access_role,version,valid_from) "
                                 + "VALUES (?,?,?,1,1,'2020-01-01 00:00:00.000')")) {
                project.setLong(1, id);
                project.setLong(2, tenant);
                project.setString(3, code);
                project.setString(4, "R1 临时项目 " + marker);
                project.executeUpdate();
                member.setLong(1, tenant);
                member.setLong(2, id);
                member.setLong(3, user);
                member.executeUpdate();
            }
            connection.commit();
        }
        return id;
    }

    private void deleteProjects(long tenant, List<Long> projectIds) throws Exception {
        if (projectIds.isEmpty()) return;
        try (Connection connection = fixtureConnection()) {
            for (long id : projectIds) {
                try (PreparedStatement member = connection.prepareStatement(
                        "DELETE FROM sanitation_project_user WHERE tenant_id=? AND project_id=?")) {
                    member.setLong(1, tenant);
                    member.setLong(2, id);
                    member.executeUpdate();
                }
                try (PreparedStatement project = connection.prepareStatement(
                        "DELETE FROM sanitation_project WHERE tenant_id=? AND id=?")) {
                    project.setLong(1, tenant);
                    project.setLong(2, id);
                    project.executeUpdate();
                }
            }
        }
    }

    private void deleteVehicles(long tenant, List<String> codes) throws Exception {
        if (codes.isEmpty()) return;
        try (Connection connection = fixtureConnection()) {
            StringJoiner marks = new StringJoiner(",", "(", ")");
            codes.forEach(code -> marks.add("?"));
            List<Long> ids = new ArrayList<>();
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT id FROM sanitation_vehicle WHERE tenant_id=? AND vehicle_code IN " + marks)) {
                query.setLong(1, tenant);
                for (int i = 0; i < codes.size(); i++) query.setString(i + 2, codes.get(i));
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) ids.add(rows.getLong(1));
                }
            }
            deleteVehiclesByIds(connection, tenant, ids);
        }
    }

    private void deleteVehiclesByIds(long tenant, List<Long> ids) throws Exception {
        try (Connection connection = fixtureConnection()) {
            deleteVehiclesByIds(connection, tenant, ids);
        }
    }

    private void deleteVehiclesByIds(Connection connection, long tenant, List<Long> ids) throws SQLException {
        for (long id : ids) {
            try (PreparedStatement history = connection.prepareStatement(
                    "DELETE FROM sanitation_vehicle_history WHERE tenant_id=? AND vehicle_id=?")) {
                history.setLong(1, tenant);
                history.setLong(2, id);
                history.executeUpdate();
            }
            try (PreparedStatement vehicle = connection.prepareStatement(
                    "DELETE FROM sanitation_vehicle WHERE tenant_id=? AND id=?")) {
                vehicle.setLong(1, tenant);
                vehicle.setLong(2, id);
                vehicle.executeUpdate();
            }
        }
    }

    private void insertVehicleWithHistory(long tenant, long vehicle, long project, String plate, String from)
            throws Exception {
        try (Connection connection = fixtureConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement v = connection.prepareStatement(
                    "INSERT INTO sanitation_vehicle (id,tenant_id,vehicle_code,status) VALUES (?,?,?,0)");
                 PreparedStatement h = connection.prepareStatement(
                         "INSERT INTO sanitation_vehicle_history "
                                 + "(id,tenant_id,vehicle_id,project_id,plate_number,waste_type,version,valid_from) "
                                 + "VALUES (?,?,?,?,?,'KITCHEN',1,?)")) {
                v.setLong(1, vehicle);
                v.setLong(2, tenant);
                v.setString(3, "R1L-" + vehicle);
                v.executeUpdate();
                h.setLong(1, uniqueId());
                h.setLong(2, tenant);
                h.setLong(3, vehicle);
                h.setLong(4, project);
                h.setString(5, plate);
                h.setString(6, from);
                h.executeUpdate();
            }
            connection.commit();
        }
    }

    private JsonNode http(String method, String path, long tenant, String token, Object body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + port + "/admin-api" + path))
                .timeout(Duration.ofSeconds(60))
                .header("tenant-id", Long.toString(tenant));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json").method(method,
                    HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body), StandardCharsets.UTF_8));
        }
        HttpResponse<String> response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), () -> method + " " + path + " -> " + response.statusCode()
                + " " + response.body());
        return JSON.readTree(response.body());
    }

    private String login(long tenant, String username) throws Exception {
        JsonNode response = http("POST", "/system/auth/login", tenant, null,
                Map.of("username", username, "password", requiredEnv("BUGFIX_R1_PASSWORD")));
        return ok(response).path("accessToken").asText();
    }

    private JsonNode ok(JsonNode reply) {
        assertEquals(0, reply.path("code").asInt(-1), reply::toString);
        return reply.path("data");
    }

    private void assertBusinessError(JsonNode reply, int code) {
        assertEquals(code, reply.path("code").asInt(-1), reply::toString);
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode(), reply::toString);
    }

    private static void assertNullJson(JsonNode node) {
        assertTrue(node.isNull() || node.isMissingNode(), String.valueOf(node));
    }

    private JsonNode findById(JsonNode rows, long id) {
        for (JsonNode row : rows) {
            if (row.path("id").asLong() == id) return row;
        }
        throw new AssertionError("Missing row id=" + id + " in " + rows);
    }

    private long activePlateCount(long tenant, String plate) throws Exception {
        try (Connection connection = fixtureConnection()) {
            return scalarLong(connection,
                    "SELECT COUNT(*) FROM sanitation_vehicle_history WHERE tenant_id=? AND deleted=0 "
                            + "AND valid_to IS NULL AND UPPER(TRIM(plate_number))=UPPER(TRIM(?))",
                    tenant, plate);
        }
    }

    private long countVehiclesByCodes(long tenant, List<String> codes) throws Exception {
        try (Connection connection = fixtureConnection()) {
            long count = 0;
            for (String code : codes) {
                count += scalarLong(connection,
                        "SELECT COUNT(*) FROM sanitation_vehicle WHERE tenant_id=? AND vehicle_code=?",
                        tenant, code);
            }
            return count;
        }
    }

    private long countHistoriesByCodes(long tenant, List<String> codes) throws Exception {
        try (Connection connection = fixtureConnection()) {
            long count = 0;
            for (String code : codes) {
                count += scalarLong(connection,
                        "SELECT COUNT(*) FROM sanitation_vehicle_history h "
                                + "WHERE h.tenant_id=? AND h.vehicle_id IN "
                                + "(SELECT id FROM sanitation_vehicle WHERE tenant_id=? AND vehicle_code=?)",
                        tenant, tenant, code);
            }
            return count;
        }
    }

    private long currentHistoryVersion(long tenant, long vehicle) {
        return jdbc.queryForObject(
                "SELECT version FROM sanitation_vehicle_history WHERE tenant_id=? AND vehicle_id=? "
                        + "AND valid_to IS NULL", Long.class, tenant, vehicle);
    }

    private String currentHistoryPlate(long tenant, long vehicle) {
        return jdbc.queryForObject(
                "SELECT plate_number FROM sanitation_vehicle_history WHERE tenant_id=? AND vehicle_id=? "
                        + "AND valid_to IS NULL", String.class, tenant, vehicle);
    }

    private long historyCount(long tenant, long vehicle) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM sanitation_vehicle_history WHERE tenant_id=? AND vehicle_id=?",
                Long.class, tenant, vehicle);
    }

    private long countHistory(long tenant, long vehicle, long version, String plate) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM sanitation_vehicle_history WHERE tenant_id=? AND vehicle_id=? "
                        + "AND version=? AND plate_number=?", Long.class, tenant, vehicle, version, plate);
    }

    private Map<String, Object> weighingSnapshot() throws Exception {
        try (Connection connection = fixtureConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id,project_id,vehicle_id,vehicle_history_id,waste_type,"
                             + "vehicle_plate_snapshot,project_name_snapshot,net_weight,measurement_status "
                             + "FROM sanitation_weighing_record WHERE id=?")) {
            statement.setLong(1, WEIGHING_RECORD);
            try (ResultSet row = statement.executeQuery()) {
                assertTrue(row.next());
                Map<String, Object> snapshot = new LinkedHashMap<>();
                for (int i = 1; i <= 9; i++) snapshot.put("c" + i, row.getObject(i));
                return snapshot;
            }
        }
    }

    private long distinctCandidateDepts(JsonNode rows) throws Exception {
        List<Long> ids = new ArrayList<>();
        rows.forEach(row -> ids.add(row.path("id").asLong()));
        StringJoiner marks = new StringJoiner(",", "(", ")");
        ids.forEach(id -> marks.add("?"));
        try (Connection connection = fixtureConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(DISTINCT dept_id) FROM system_users WHERE tenant_id=? AND id IN " + marks)) {
            statement.setLong(1, TENANT_A);
            for (int i = 0; i < ids.size(); i++) statement.setLong(i + 2, ids.get(i));
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getLong(1);
            }
        }
    }

    private Connection fixtureConnection() throws SQLException {
        return DriverManager.getConnection(requiredEnv("BUGFIX_R1_ROOT_DB_URL"),
                requiredEnv("BUGFIX_R1_ROOT_DB_USER"), requiredEnv("BUGFIX_R1_ROOT_DB_PASSWORD"));
    }

    private long scalarLong(Connection connection, String sql, Object... args) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
            try (ResultSet row = statement.executeQuery()) {
                assertTrue(row.next());
                return row.getLong(1);
            }
        }
    }

    private int scalarInt(Connection connection, String sql, Object... args) throws SQLException {
        return Math.toIntExact(scalarLong(connection, sql, args));
    }

    private TransactionTemplate transaction(int isolation, boolean readOnly) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        template.setIsolationLevel(isolation);
        template.setReadOnly(readOnly);
        return template;
    }

    private void setSecurity(long userId, long tenant) {
        clearContext();
        LoginUser login = new LoginUser();
        login.setId(userId);
        login.setTenantId(tenant);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(login, null, Collections.emptyList()));
        TenantContextHolder.setTenantId(tenant);
        TenantContextHolder.setIgnore(false);
    }

    private void clearContext() {
        SecurityContextHolder.clearContext();
        TenantContextHolder.clear();
    }

    private String path(String base, Map<String, ?> params) {
        StringJoiner query = new StringJoiner("&");
        params.forEach((key, value) -> query.add(URLEncoder.encode(key, StandardCharsets.UTF_8) + "="
                + URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8)));
        return query.length() == 0 ? base : base + "?" + query;
    }

    private static String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private static long uniqueId() {
        return ThreadLocalRandom.current().nextLong(10_000_000_000L, 90_000_000_000L);
    }

    private static String ProjectName(long projectId) {
        return projectId == PROJECT_A ? "R1 项目 A" : projectId == PROJECT_B ? "R1 项目 B"
                : "R1 跨租户项目";
    }

    private static void observe(String name, Map<String, Object> detail) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("sequence", SEQUENCE.incrementAndGet());
        row.put("name", name);
        row.putAll(detail);
        OBSERVATIONS.add(row);
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required test environment variable: " + name);
        }
        return value;
    }

    record RaceOutcome(JsonNode first, JsonNode second, long projectWaits, long tenantWaits) {
    }
}
