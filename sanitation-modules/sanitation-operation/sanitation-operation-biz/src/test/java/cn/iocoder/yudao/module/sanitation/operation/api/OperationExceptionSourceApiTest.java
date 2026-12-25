package cn.iocoder.yudao.module.sanitation.operation.api;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.Candidate;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.CandidatePage;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.CandidateQuery;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.SourceKey;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.SourceType;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase.OperationExceptionSourceMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase.OperationExceptionSourceMapper.DeliveryRow;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase.OperationExceptionSourceMapper.TaskPointRow;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase.OperationExceptionSourceMapper.TaskRow;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase.OperationExceptionSourceMapper.WeighingRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static org.junit.jupiter.api.Assertions.*;

class OperationExceptionSourceApiTest {
    private static final long TENANT = 1301L;
    private static final long PROJECT = 13201L;
    private StubProjects projects;
    private StubSecurity security;
    private StubMapper mapper;
    private OperationExceptionSourceApiImpl api;

    @BeforeEach
    void setUp() {
        projects = new StubProjects();
        security = new StubSecurity();
        mapper = new StubMapper();
        api = new OperationExceptionSourceApiImpl(projects, security, mapper);
    }

    @Test
    void taskPointMappingBuildsStableSnapshotAndVersion() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 4);
        mapper.taskPointRows = List.of(new TaskPointRow(22105L, 22003L, 7, 2,
                LocalDate.of(2026, 11, 3), 4, LocalDateTime.of(2026, 11, 3, 4, 5, 6, 123_000_000)));

        CandidatePage page = api.readPage(new CandidateQuery(PROJECT, SourceType.TASK_POINT, from, to, 1, 20));
        Candidate candidate = page.rows().get(0);

        assertEquals(1L, page.total());
        assertEquals(new SourceKey(PROJECT, SourceType.TASK_POINT, 22105L, "TASK_POINT_INCOMPLETE"),
                candidate.key());
        assertEquals("2026-11-02T16:00:00Z", candidate.sourceBusinessTime());
        assertEquals("TASK_WORK_DATE_ASIA_SHANGHAI", candidate.observedBasis());
        assertTrue(candidate.sourceVersion().matches("[0-9a-f]{64}"));
        assertEquals(sha256(candidate.sourceSnapshot()), candidate.canonicalDigest());
        assertTrue(candidate.sourceSnapshot().contains("\"taskId\" : \"22003\""));
        assertTrue(candidate.sourceSnapshot().contains("\"resultAt\" : \"2026-11-03T04:05:06.123Z\""));
        assertTrue(candidate.sourceSnapshot().contains("\"sourceId\" : \"22105\""));

        CandidatePage repeated = api.readPage(new CandidateQuery(PROJECT, SourceType.TASK_POINT, from, to, 1, 20));
        assertEquals(candidate.sourceSnapshot(), repeated.rows().get(0).sourceSnapshot());
        assertEquals(candidate.canonicalDigest(), repeated.rows().get(0).canonicalDigest());
    }

    @Test
    void weighingRequiresBothPermissionsAndMapsFlags() {
        security.allowed.remove("sanitation:weighing-review:query");
        ServiceException denied = assertThrows(ServiceException.class, () -> api.readPage(
                new CandidateQuery(PROJECT, SourceType.WEIGHING, LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 2), 1, 20)));
        assertEquals(403, denied.getCode());
        assertEquals(0, mapper.calls);

        security.allowed.add("sanitation:weighing-review:query");
        mapper.weighingCountValue = 1L;
        mapper.weighingRows = List.of(new WeighingRow(21004L, 0, "PENDING",
                LocalDateTime.of(2026, 11, 1, 1, 0), LocalDateTime.of(2026, 10, 31, 18, 0),
                "VERIFIED_DEVICE_TIME", "CONFIRMED", "DOUBLE_BIN_AGGREGATE", new BigDecimal("12.000"),
                13701L, false, false, true, true, false, false, "WEIGHING_QUALITY"));

        Candidate candidate = api.readPage(new CandidateQuery(PROJECT, SourceType.WEIGHING,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2), 1, 20)).rows().get(0);
        assertEquals("0", candidate.sourceVersion());
        assertEquals("2026-11-01T01:00:00Z", candidate.sourceBusinessTime());
        assertEquals(sha256(candidate.sourceSnapshot()), candidate.canonicalDigest());
        assertTrue(candidate.sourceSnapshot().contains("\"attributionProblem\" : true"));
        assertTrue(candidate.sourceSnapshot().contains("\"unallocatable\" : true"));
        assertTrue(candidate.sourceSnapshot().contains("\"netWeight\" : \"12.000\""));
        assertTrue(candidate.sourceSnapshot().contains("\"vehicleHistoryId\" : \"13701\""));
    }

    @Test
    void taskAndDeliveryEnforcePermissionsAndExactDifferenceBoundary() {
        security.allowed.remove("sanitation:collection:query");
        assertEquals(403, assertThrows(ServiceException.class, () -> api.readPage(
                new CandidateQuery(PROJECT, SourceType.TASK, LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 2), 1, 20))).getCode());
        assertEquals(0, mapper.calls);

        security.allowed.add("sanitation:collection:query");
        mapper.databaseTime = LocalDateTime.of(2026, 12, 24, 12, 0);
        mapper.taskRows = List.of(new TaskRow(22001L, 3, 0, LocalDate.of(2026, 11, 1),
                LocalDateTime.of(2026, 10, 31, 16, 0), LocalDateTime.of(2026, 10, 31, 17, 0)));
        Candidate task = api.readPage(new CandidateQuery(PROJECT, SourceType.TASK,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2), 1, 20)).rows().get(0);
        assertEquals("3", task.sourceVersion());
        assertEquals("2026-10-31T17:00:00Z", task.sourceBusinessTime());
        assertEquals("TASK_PLANNED_END_UTC<DB_CUTOFF", task.observedBasis());

        security.allowed.remove("sanitation:weighing-review:query");
        assertEquals(403, assertThrows(ServiceException.class, () -> api.readPage(
                new CandidateQuery(PROJECT, SourceType.DELIVERY, LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 2), 1, 20))).getCode());
        security.allowed.add("sanitation:weighing-review:query");
        mapper.deliveryCountValue = 2L;
        mapper.deliveryRows = List.of(
                new DeliveryRow(4301L, 2, 2, 2, 0, 0,
                        new BigDecimal("80.000"), new BigDecimal("80.000"), null, null,
                        LocalDateTime.of(2026, 11, 1, 3, 0), LocalDateTime.of(2026, 11, 1, 3, 0),
                        "basis-1", "DELIVERY_UNCOMPUTABLE"),
                new DeliveryRow(4302L, 2, 3, 2, 2, 0,
                        new BigDecimal("80.000"), new BigDecimal("85.000"), new BigDecimal("5.000"),
                        new BigDecimal("5.00"), LocalDateTime.of(2026, 11, 1, 4, 0),
                        LocalDateTime.of(2026, 11, 1, 4, 0), "basis-2", "DELIVERY_DIFFERENCE"));
        CandidatePage delivery = api.readPage(new CandidateQuery(PROJECT, SourceType.DELIVERY,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2), 1, 20));
        assertEquals(2, delivery.rows().size());
        assertEquals("DELIVERY_UNCOMPUTABLE", delivery.rows().get(0).key().exceptionType());
        assertEquals("3", delivery.rows().get(1).sourceVersion());
        assertTrue(delivery.rows().get(1).sourceSnapshot().contains("\"differenceKg\" : \"5.000\""));
        assertTrue(delivery.rows().get(1).sourceSnapshot().contains("\"reminderPct\" : \"5.00\""));

        mapper.deliveryCountValue = 1L;
        mapper.deliveryRows = List.of(new DeliveryRow(4303L, 2, 1, 2, 2, 0,
                new BigDecimal("80.000"), new BigDecimal("84.000"), new BigDecimal("4.000"),
                new BigDecimal("5.00"), LocalDateTime.of(2026, 11, 1, 5, 0),
                LocalDateTime.of(2026, 11, 1, 5, 0), "basis-3", "DELIVERY_DIFFERENCE"));
        assertThrows(IllegalStateException.class, () -> api.readPage(new CandidateQuery(PROJECT,
                SourceType.DELIVERY, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2), 1, 20)));
    }

    @Test
    void resolveReusesCurrentScopeRulesWithoutListRangeAndValidatesKey() {
        mapper.databaseTime = LocalDateTime.of(2026, 12, 24, 12, 0);
        mapper.taskByIdResult = new TaskRow(22001L, 3, 1, LocalDate.of(2026, 11, 1),
                LocalDateTime.of(2026, 10, 31, 16, 0), LocalDateTime.of(2026, 10, 31, 17, 0));
        Candidate resolved = api.resolve(new SourceKey(PROJECT, SourceType.TASK, 22001L, "TASK_OVERDUE"));
        assertNotNull(resolved);
        assertEquals("3", resolved.sourceVersion());
        mapper.taskByIdResult = null;
        assertNull(api.resolve(new SourceKey(PROJECT, SourceType.TASK, 22999L, "TASK_OVERDUE")));

        ServiceException invalid = assertThrows(ServiceException.class, () -> api.resolve(
                new SourceKey(PROJECT, SourceType.TASK, 22001L, "TASK_POINT_INCOMPLETE")));
        assertEquals(400, invalid.getCode());
    }

    @Test
    void queryValidationAndProjectAuthorizationFailBeforeQueries() {
        ServiceException range = assertThrows(ServiceException.class, () -> api.readPage(
                new CandidateQuery(PROJECT, SourceType.TASK, LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 12, 3), 1, 20)));
        assertEquals(400, range.getCode());
        ServiceException page = assertThrows(ServiceException.class, () -> api.readPage(
                new CandidateQuery(PROJECT, SourceType.TASK, LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 2), 0, 101)));
        assertEquals(400, page.getCode());
        assertEquals(0, mapper.calls);

        projects.forbidden = true;
        ServiceException project = assertThrows(ServiceException.class, () -> api.readPage(
                new CandidateQuery(PROJECT, SourceType.TASK, LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 2), 1, 20)));
        assertEquals(403, project.getCode());
        assertEquals(0, mapper.calls);
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception error) {
            throw new AssertionError(error);
        }
    }

    private static final class StubProjects implements ProjectAccessApi {
        private boolean forbidden;

        @Override
        public long requireTenant() {
            return TENANT;
        }

        @Override
        public Optional<Scope> currentScope() {
            return Optional.of(new Scope(TENANT, Set.of(PROJECT)));
        }

        @Override
        public void requireProject(long projectId) {
            if (forbidden || projectId != PROJECT) throw exception(FORBIDDEN);
        }

        @Override
        public void requireAdministrator(long projectId) {
            requireProject(projectId);
        }

        @Override
        public void lockProject(long projectId) {
            requireProject(projectId);
        }

        @Override
        public String historicalProjectName(long tenantId, long projectId) {
            return "测试项目";
        }
    }

    private static final class StubSecurity implements SecurityFrameworkService {
        private final Set<String> allowed = new HashSet<>(Set.of(
                "sanitation:weighing:query", "sanitation:weighing-review:query",
                "sanitation:collection:query", "sanitation:delivery:query"));

        @Override
        public boolean hasPermission(String permission) {
            return allowed.contains(permission);
        }

        @Override
        public boolean hasAnyPermissions(String... permissions) {
            for (String permission : permissions) if (hasPermission(permission)) return true;
            return false;
        }

        @Override
        public boolean hasRole(String role) {
            return false;
        }

        @Override
        public boolean hasAnyRoles(String... roles) {
            return false;
        }

        @Override
        public boolean hasScope(String scope) {
            return false;
        }

        @Override
        public boolean hasAnyScopes(String... scopes) {
            return false;
        }
    }

    private static final class StubMapper implements OperationExceptionSourceMapper {
        private int calls;
        private LocalDateTime databaseTime = LocalDateTime.of(2026, 12, 24, 12, 0);
        private long weighingCountValue;
        private long deliveryCountValue;
        private List<WeighingRow> weighingRows = List.of();
        private List<TaskRow> taskRows = List.of();
        private List<TaskPointRow> taskPointRows = List.of();
        private List<DeliveryRow> deliveryRows = List.of();
        private TaskRow taskByIdResult;
        private TaskPointRow taskPointByIdResult;

        @Override
        public List<WeighingRow> weighingPage(long tenant, long project, Long sourceId,
                                              LocalDateTime fromUtc, LocalDateTime toUtc,
                                              String exceptionType, int limit, long offset) {
            calls++;
            return weighingRows;
        }

        @Override
        public long weighingCount(long tenant, long project, Long sourceId,
                                  LocalDateTime fromUtc, LocalDateTime toUtc, String exceptionType) {
            calls++;
            return weighingCountValue;
        }

        @Override
        public List<TaskRow> taskPage(long tenant, long project, LocalDateTime fromUtc,
                                      LocalDateTime toUtc, LocalDateTime dbCutoff, int limit, long offset) {
            calls++;
            return taskRows;
        }

        @Override
        public long taskCount(long tenant, long project, LocalDateTime fromUtc, LocalDateTime toUtc,
                              LocalDateTime dbCutoff) {
            calls++;
            return taskRows.size();
        }

        @Override
        public TaskRow taskById(long tenant, long project, long sourceId, LocalDateTime dbCutoff) {
            calls++;
            return taskByIdResult;
        }

        @Override
        public List<TaskPointRow> taskPointPage(long tenant, long project, LocalDate fromDate,
                                                LocalDate toDate, int limit, long offset) {
            calls++;
            return taskPointRows;
        }

        @Override
        public long taskPointCount(long tenant, long project, LocalDate fromDate, LocalDate toDate) {
            calls++;
            return taskPointRows.size();
        }

        @Override
        public TaskPointRow taskPointById(long tenant, long project, long sourceId) {
            calls++;
            return taskPointByIdResult;
        }

        @Override
        public List<DeliveryRow> deliveryPage(long tenant, long project, LocalDateTime fromUtc,
                                              LocalDateTime toUtc, int limit, long offset) {
            calls++;
            return deliveryRows;
        }

        @Override
        public long deliveryCount(long tenant, long project, LocalDateTime fromUtc, LocalDateTime toUtc) {
            calls++;
            return deliveryCountValue;
        }

        @Override
        public DeliveryRow deliveryById(long tenant, long project, long sourceId, String exceptionType) {
            calls++;
            return null;
        }

        @Override
        public LocalDateTime databaseTime() {
            calls++;
            return databaseTime;
        }
    }
}
