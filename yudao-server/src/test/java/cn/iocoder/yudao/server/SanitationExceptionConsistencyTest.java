package cn.iocoder.yudao.server;

import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApiImpl;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.CreateReq;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.TransitionReq;
import cn.iocoder.yudao.module.sanitation.event.service.exceptioncase.OperationExceptionService;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.CandidateQuery;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.SourceType;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApiImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G22_HTTP_TEST", matches = "enabled")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SanitationExceptionConsistencyTest {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String ROUTE = "/sanitation/exception";
    private static final long TENANT = 1301L;
    private static final long PROJECT = 13221L;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    @Test
    @Order(1)
    void transactionAnnotationsAndMandatoryProxyContractArePreserved() throws Exception {
        Transactional candidates = OperationExceptionService.class
                .getMethod("candidates", String.class, String.class, String.class, String.class, int.class, int.class)
                .getAnnotation(Transactional.class);
        Transactional events = OperationExceptionService.class
                .getMethod("page", String.class, String.class, String.class, String.class, Integer.class,
                        String.class, int.class, int.class).getAnnotation(Transactional.class);
        Transactional detail = OperationExceptionService.class
                .getMethod("get", String.class, String.class).getAnnotation(Transactional.class);
        Transactional logs = OperationExceptionService.class
                .getMethod("logs", String.class, String.class, int.class, int.class).getAnnotation(Transactional.class);
        for (Transactional transaction : List.of(candidates, events, detail, logs)) {
            assertNotNull(transaction);
            assertTrue(transaction.readOnly());
            assertEquals(Isolation.REPEATABLE_READ, transaction.isolation());
        }
        Transactional create = OperationExceptionService.class
                .getMethod("create", CreateReq.class).getAnnotation(Transactional.class);
        Transactional transition = OperationExceptionService.class
                .getMethod("transition", TransitionReq.class).getAnnotation(Transactional.class);
        for (Transactional transaction : List.of(create, transition)) {
            assertNotNull(transaction);
            assertFalse(transaction.readOnly());
            assertEquals(Isolation.READ_COMMITTED, transaction.isolation());
        }

        Transactional source = OperationExceptionSourceApiImpl.class.getAnnotation(Transactional.class);
        assertNotNull(source);
        assertEquals(Propagation.MANDATORY, source.propagation());
        assertTrue(source.readOnly());
        Transactional lock = ProjectAccessApiImpl.class
                .getMethod("lockProject", long.class).getAnnotation(Transactional.class);
        assertNotNull(lock);
        assertEquals(Propagation.MANDATORY, lock.propagation());

        var target = new OperationExceptionSourceApiImpl(null, null, null);
        var manager = new AbstractPlatformTransactionManager() {
            @Override protected Object doGetTransaction() { return new Object(); }
            @Override protected void doBegin(Object transaction, TransactionDefinition definition) {}
            @Override protected void doCommit(DefaultTransactionStatus status) {}
            @Override protected void doRollback(DefaultTransactionStatus status) {}
        };
        manager.setTransactionSynchronization(AbstractPlatformTransactionManager.SYNCHRONIZATION_NEVER);
        ProxyFactory factory = new ProxyFactory(target);
        factory.setInterfaces(OperationExceptionSourceApi.class);
        factory.addAdvice(new TransactionInterceptor(manager, new AnnotationTransactionAttributeSource()));
        OperationExceptionSourceApi proxy = (OperationExceptionSourceApi) factory.getProxy();
        assertThrows(IllegalTransactionStateException.class, () -> proxy.readPage(new CandidateQuery(
                PROJECT, SourceType.TASK, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2), 1, 20)));
    }

    @Test
    @Order(2)
    void nonEmptyProtectedFactsRemainByteStableAcrossQueriesAndHandling() throws Exception {
        resetEvents(PROJECT);
        String token = login(13401, TENANT);
        Map<String, TableSnapshot> before = snapshotAllSanitationTables();
        assertTrue(before.size() >= 40, "Expected all pre-G22 sanitation tables in snapshot");
        before.forEach((table, snapshot) -> assertTrue(snapshot.rows() > 0,
                "Protected table must be non-empty for AC-18 evidence: " + table));
        IngestOriginal ingestBefore = ingestOriginal();
        assertEquals(HexFormat.of().formatHex(ingestBefore.sha256()),
                HexFormat.of().formatHex(ingestBefore.storedSha256()));

        for (String source : List.of("WEIGHING", "TASK", "TASK_POINT", "DELIVERY")) {
            data(call("GET", ROUTE + "/candidates", token, null,
                    Map.of("projectId", "13221", "sourceType", source, "from", "2026-11-01",
                            "to", "2026-12-01", "pageNo", 1, "pageSize", 100)));
        }

        Map<String, Object> manual = new LinkedHashMap<>();
        manual.put("projectId", "13221");
        manual.put("sourceType", "MANUAL");
        manual.put("requestId", requestId());
        manual.put("title", "保护事实联查人工事件");
        manual.put("description", "与真实业务保护表独立的人工运营问题。");
        manual.put("severity", 2);
        JsonNode created = data(call("POST", ROUTE + "/create", token, manual, null));
        String eventId = created.path("id").asText();
        assertActionResult(transition(token, eventId, 1, "START", requestId(), "开始"), 1, 2);
        assertActionResult(transition(token, eventId, 2, "NOTE", requestId(), "补充"), 1, 3);
        assertActionResult(transition(token, eventId, 3, "RESOLVE", requestId(), "已解决"), 2, 4);
        assertActionResult(transition(token, eventId, 4, "CLOSE", requestId(), "关闭"), 3, 5);

        JsonNode candidate = findCandidate(token, PROJECT, "WEIGHING", "21001", "2026-11-01", "2026-11-02");
        JsonNode sourceEvent = data(call("POST", ROUTE + "/create", token,
                sourceCreate(candidate, requestId(), "保护事实联查来源事件"), null));
        assertActionResult(transition(token, sourceEvent.path("id").asText(), 1, "DISMISS",
                requestId(), "验证清理"), 4, 2);

        JsonNode reviewPage = data(call("GET", "/sanitation/weighing/review/page", token, null,
                Map.of("projectId", "13221", "receivedFrom", "2026-11-01T00:00:00Z",
                        "receivedTo", "2026-12-01T00:00:00Z", "pageNo", 1, "pageSize", 20)));
        assertFalse(reviewPage.path("list").isEmpty());
        JsonNode taskPage = data(call("GET", "/sanitation/collection/task/page", token, null,
                Map.of("projectId", "13221", "workDateFrom", "2026-11-01", "workDateTo", "2026-11-30",
                        "pageNo", 1, "pageSize", 20)));
        assertFalse(taskPage.path("list").isEmpty());
        JsonNode deliveryPage = data(call("GET", "/sanitation/delivery/record/page", token, null,
                Map.of("projectId", "13221", "dateFrom", "2026-11-01", "dateTo", "2026-11-30",
                        "pageNo", 1, "pageSize", 20)));
        assertFalse(deliveryPage.path("list").isEmpty());

        Map<String, TableSnapshot> after = snapshotAllSanitationTables();
        assertEquals(before, after, "G22 read/write operations must not mutate protected sanitation facts");
        IngestOriginal ingestAfter = ingestOriginal();
        assertArrayEquals(ingestBefore.rawPayload(), ingestAfter.rawPayload());
        assertArrayEquals(ingestBefore.storedSha256(), ingestAfter.storedSha256());
        assertArrayEquals(ingestBefore.sha256(), ingestAfter.sha256());
        assertTrue(ingestBefore.rawPayload().length > 0);
        System.out.println("G22_PROTECTED_SNAPSHOT=" + JSON.writeValueAsString(Map.of(
                "tables", before.size(), "allNonEmpty", true, "ingestRawBytes", ingestBefore.rawPayload().length,
                "ingestSha256", HexFormat.of().formatHex(ingestBefore.sha256()),
                "unchanged", true)));
    }

    @Test
    @Order(3)
    void boundedScaleQueriesPageOnlyTheRequestedProject() throws Exception {
        String token = login(13401, TENANT);
        try (Connection connection = database()) {
            assertTrue(count(connection, "sanitation_weighing_record", 13225) >= 10_000,
                    "Scale fixture requires at least 10,000 weighing records");
            assertTrue(count(connection, "sanitation_collection_task", 13225) >= 1_000,
                    "Scale fixture requires task source records");
            assertTrue(count(connection, "sanitation_delivery_record", 13225) >= 1_000,
                    "Scale fixture requires delivery source records");
            assertTrue(count(connection, "sanitation_operation_exception", 13225) >= 1_000,
                    "Scale fixture requires at least 1,000 events");

            long start = System.nanoTime();
            JsonNode weighing = data(call("GET", ROUTE + "/candidates", token, null,
                    scaleCandidateParams("WEIGHING", 100, 100)));
            long weighingMs = elapsedMillis(start);
            assertEquals("10000", weighing.path("total").asText());
            assertEquals(100, weighing.path("list").size());

            start = System.nanoTime();
            JsonNode tasks = data(call("GET", ROUTE + "/candidates", token, null,
                    scaleCandidateParams("TASK", 10, 100)));
            long taskMs = elapsedMillis(start);
            assertEquals("1000", tasks.path("total").asText());
            assertEquals(100, tasks.path("list").size());

            start = System.nanoTime();
            JsonNode deliveries = data(call("GET", ROUTE + "/candidates", token, null,
                    scaleCandidateParams("DELIVERY", 10, 100)));
            long deliveryMs = elapsedMillis(start);
            assertEquals("1000", deliveries.path("total").asText());
            assertEquals(100, deliveries.path("list").size());

            Map<String, Object> eventParams = new LinkedHashMap<>();
            eventParams.put("projectId", "13225");
            eventParams.put("sourceType", "TASK");
            eventParams.put("from", shanghaiToday().toString());
            eventParams.put("to", shanghaiToday().plusDays(1).toString());
            eventParams.put("pageNo", 10);
            eventParams.put("pageSize", 100);
            start = System.nanoTime();
            JsonNode eventPage = data(call("GET", ROUTE + "/page", token, null, eventParams));
            long eventMs = elapsedMillis(start);
            assertTrue(eventPage.path("total").asLong() >= 1000);
            assertEquals(100, eventPage.path("list").size());

            JsonNode isolated = data(call("GET", ROUTE + "/candidates", token, null,
                    Map.of("projectId", "13221", "sourceType", "WEIGHING", "from", "2026-11-01",
                            "to", "2026-12-01", "pageNo", 1, "pageSize", 100)));
            assertEquals("8", isolated.path("total").asText(),
                    "Scale rows in another project must never enter the query cohort");
            assertTrue(List.of(weighingMs, taskMs, deliveryMs, eventMs).stream().allMatch(ms -> ms < 5000));

            String weighingExplain = explain(connection, """
                    SELECT w.id FROM sanitation_weighing_record w
                    WHERE w.tenant_id=1301 AND w.project_id=13225 AND w.deleted=0
                      AND w.received_at>='2026-10-31 16:00:00' AND w.received_at<'2026-11-30 16:00:00'
                    ORDER BY w.received_at DESC,w.id DESC LIMIT 100 OFFSET 9900
                    """);
            String taskExplain = explain(connection, """
                    SELECT t.id FROM sanitation_collection_task t
                    WHERE t.tenant_id=1301 AND t.project_id=13225 AND t.deleted=0
                      AND t.status IN (0,1) AND t.planned_end<UTC_TIMESTAMP(3)
                      AND t.planned_end>='2026-10-31 16:00:00' AND t.planned_end<'2026-11-30 16:00:00'
                    ORDER BY t.planned_end DESC,t.id DESC LIMIT 100 OFFSET 900
                    """);
            String deliveryExplain = explain(connection, """
                    SELECT r.id FROM sanitation_delivery_revision r
                    JOIN sanitation_delivery_record d ON d.tenant_id=r.tenant_id AND d.project_id=r.project_id
                      AND d.id=r.delivery_id AND d.deleted=0
                    WHERE r.tenant_id=1301 AND r.project_id=13225 AND r.deleted=0
                      AND r.business_time>='2026-10-31 16:00:00' AND r.business_time<'2026-11-30 16:00:00'
                    ORDER BY r.business_time DESC,r.delivery_id DESC,r.revision DESC LIMIT 100 OFFSET 900
                    """);
            String eventExplain = explain(connection, """
                    SELECT e.id FROM sanitation_operation_exception e
                    WHERE e.tenant_id=1301 AND e.project_id=13225 AND e.deleted=0 AND e.source_type='TASK'
                      AND e.observed_at>='2026-12-24 16:00:00' AND e.observed_at<'2026-12-25 16:00:00'
                    ORDER BY e.observed_at DESC,e.id DESC LIMIT 100 OFFSET 900
                    """);
            assertExplainPlan(weighingExplain, "ix_received_time", 6_000, true);
            assertExplainPlan(taskExplain, "ix_collection_task_date", 1_200, false);
            assertExplainPlan(deliveryExplain, "ix_delivery_revision_time", 1_200, false);
            assertExplainPlan(eventExplain, "ix_exception_page", 1_200, false);
            System.out.println("G22_SCALE_RESULT=" + JSON.writeValueAsString(Map.of(
                    "sourceRecords", 12000, "events", 1000,
                    "weighingMs", weighingMs, "taskMs", taskMs, "deliveryMs", deliveryMs,
                    "eventMs", eventMs, "explain", Map.of(
                            "weighing", weighingExplain, "task", taskExplain,
                            "delivery", deliveryExplain, "events", eventExplain))));
        }
    }

    @Test
    @Order(4)
    void concurrentCreatesAndTransitionsAreExactlyOnce() throws Exception {
        resetEvents(PROJECT);
        String token = login(13401, TENANT);
        JsonNode candidate = findCandidate(token, PROJECT, "TASK", "22001", "2026-11-01", "2026-11-02");

        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<JsonNode> createReplies = new ArrayList<>();
        try {
            List<Future<JsonNode>> futures = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                String requestId = requestId();
                futures.add(pool.submit(() -> call("POST", ROUTE + "/create", token,
                        sourceCreate(candidate, requestId, "并发同源创建"), null)));
            }
            for (Future<JsonNode> future : futures) createReplies.add(future.get(30, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        long success = createReplies.stream().filter(reply -> reply.path("code").asInt() == 0).count();
        long activeConflict = createReplies.stream().filter(reply -> reply.path("code").asInt() == 409).count();
        assertEquals(1, success, createReplies.toString());
        assertEquals(7, activeConflict, createReplies.toString());
        JsonNode active = findCandidate(token, PROJECT, "TASK", "22001", "2026-11-01", "2026-11-02");
        assertFalse(active.path("activeEventId").isNull());
        try (Connection connection = database()) {
            assertEquals(1, countWhere(connection,
                    "SELECT COUNT(*) FROM sanitation_operation_exception WHERE tenant_id=1301 "
                            + "AND project_id=13221 AND source_type='TASK' AND source_id=22001 AND active_marker=1"));
            assertDuplicateOpenRejected(connection, active.path("activeEventId").asLong());
        }

        String sharedRequest = requestId();
        Map<String, Object> manual = manualCreate(sharedRequest, "并发幂等人工事件");
        ExecutorService sameRequestPool = Executors.newFixedThreadPool(8);
        List<JsonNode> idempotentReplies = new ArrayList<>();
        try {
            List<Future<JsonNode>> futures = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                futures.add(sameRequestPool.submit(() -> call("POST", ROUTE + "/create", token, manual, null)));
            }
            for (Future<JsonNode> future : futures) idempotentReplies.add(future.get(30, TimeUnit.SECONDS));
        } finally {
            sameRequestPool.shutdownNow();
        }
        Set<String> ids = new LinkedHashSet<>();
        for (JsonNode reply : idempotentReplies) {
            JsonNode result = data(reply);
            ids.add(result.path("id").asText());
            assertEquals("0", result.path("status").asText());
            assertEquals("1", result.path("version").asText());
        }
        assertEquals(1, ids.size(), "same requestId must resolve to one idempotent result");
        String eventId = ids.iterator().next();

        ExecutorService transitionPool = Executors.newFixedThreadPool(8);
        List<JsonNode> transitionReplies = new ArrayList<>();
        try {
            List<Future<JsonNode>> futures = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                String requestId = requestId();
                futures.add(transitionPool.submit(() -> transition(token, eventId, 1, "START", requestId, "并发开始")));
            }
            for (Future<JsonNode> future : futures) transitionReplies.add(future.get(30, TimeUnit.SECONDS));
        } finally {
            transitionPool.shutdownNow();
        }
        assertEquals(1, transitionReplies.stream().filter(reply -> reply.path("code").asInt() == 0).count());
        assertEquals(7, transitionReplies.stream().filter(reply -> reply.path("code").asInt() == 409).count());
        JsonNode eventDetail = data(call("GET", ROUTE + "/get", token, null,
                Map.of("projectId", "13221", "id", eventId)));
        assertEquals("1", eventDetail.path("status").asText());
        assertEquals("2", eventDetail.path("version").asText());
        JsonNode logs = data(call("GET", ROUTE + "/logs", token, null,
                Map.of("projectId", "13221", "id", eventId, "pageNo", 1, "pageSize", 20)));
        assertEquals("2", logs.path("total").asText());
    }

    @Test
    @Order(5)
    void injectedLogFailuresRollBackMainRowsAndAllowSafeRetry() throws Exception {
        resetEvents(PROJECT);
        String token = login(13401, TENANT);
        String title = "故障回滚创建-" + UUID.randomUUID();
        String createRequest = requestId();
        Map<String, Object> createBody = manualCreate(createRequest, title);

        try (Connection connection = database()) {
            dropFailureTrigger(connection);
            createFailureTrigger(connection);
        }
        RawResponse failedCreate;
        try {
            failedCreate = rawCall("POST", ROUTE + "/create", token, createBody, null);
        } finally {
            try (Connection connection = database()) { dropFailureTrigger(connection); }
        }
        assertFailureResponse(failedCreate, "event-log insert failure");
        try (Connection connection = database()) {
            assertEquals(0, countWhere(connection,
                    "SELECT COUNT(*) FROM sanitation_operation_exception WHERE tenant_id=1301 AND project_id=13221 "
                            + "AND title=" + quote(title)));
            assertEquals(0, countWhere(connection,
                    "SELECT COUNT(*) FROM sanitation_operation_exception_log WHERE tenant_id=1301 "
                            + "AND project_id=13221 AND request_id=" + quote(createRequest)));
        }

        JsonNode createReply = call("POST", ROUTE + "/create", token, createBody, null);
        JsonNode created = data(createReply);
        String eventId = created.path("id").asText();
        assertActionResult(createReply, 0, 1);

        String transitionRequest = requestId();
        Map<String, Object> startBody = transitionBody(eventId, 1, "START", transitionRequest, "故障注入前开始");
        try (Connection connection = database()) { createFailureTrigger(connection); }
        RawResponse failedTransition;
        try {
            failedTransition = rawCall("POST", ROUTE + "/transition", token, startBody, null);
        } finally {
            try (Connection connection = database()) { dropFailureTrigger(connection); }
        }
        assertFailureResponse(failedTransition, "transition-log insert failure");
        JsonNode unchanged = data(call("GET", ROUTE + "/get", token, null,
                Map.of("projectId", "13221", "id", eventId)));
        assertEquals("0", unchanged.path("status").asText());
        assertEquals("1", unchanged.path("version").asText());
        JsonNode beforeLogs = data(call("GET", ROUTE + "/logs", token, null,
                Map.of("projectId", "13221", "id", eventId, "pageNo", 1, "pageSize", 20)));
        assertEquals("1", beforeLogs.path("total").asText());

        JsonNode retried = call("POST", ROUTE + "/transition", token, startBody, null);
        assertActionResult(retried, 1, 2);
        JsonNode afterLogs = data(call("GET", ROUTE + "/logs", token, null,
                Map.of("projectId", "13221", "id", eventId, "pageNo", 1, "pageSize", 20)));
        assertEquals("2", afterLogs.path("total").asText());
        System.out.println("G22_FAULT_INJECTION=" + JSON.writeValueAsString(Map.of(
                "createFailure", failedCreate.summary(), "createRolledBack", true,
                "transitionFailure", failedTransition.summary(), "transitionRolledBack", true,
                "safeRetry", true)));
    }

    @Test
    @Order(6)
    void vehicleTransferAndClosureKeepHistoricalEventAndProjectScopeIndependent() throws Exception {
        resetEvents(13224L);
        String token = login(13401, TENANT);
        try (Connection connection = database()) { prepareTransferFixture(connection); }
        try {
            JsonNode candidate = findCandidate(token, 13224L, "TASK", "230001", "2026-11-20", "2026-11-21");
            JsonNode created = data(call("POST", ROUTE + "/create", token,
                    sourceCreate(candidate, requestId(), "车辆调拨历史事件"), null));
            String eventId = created.path("id").asText();
            JsonNode before = call("GET", ROUTE + "/get", token, null,
                    Map.of("projectId", "13224", "id", eventId));
            JsonNode logsBefore = call("GET", ROUTE + "/logs", token, null,
                    Map.of("projectId", "13224", "id", eventId, "pageNo", 1, "pageSize", 20));

            try (Connection connection = database()) { transferTestVehicle(connection); }

            assertEquals(before, call("GET", ROUTE + "/get", token, null,
                    Map.of("projectId", "13224", "id", eventId)),
                    "vehicle transfer must not rewrite the registered source snapshot");
            assertEquals(logsBefore, call("GET", ROUTE + "/logs", token, null,
                    Map.of("projectId", "13224", "id", eventId, "pageNo", 1, "pageSize", 20)));
            assertTrue(findCandidateOptional(token, 13224L, "TASK", "230001", "2026-11-20", "2026-11-21") != null);
            assertNull(findCandidateOptional(token, 13221L, "TASK", "230001", "2026-11-20", "2026-11-21"));
            assertNoDataError(call("GET", ROUTE + "/get", token, null,
                    Map.of("projectId", "13221", "id", eventId)));

            assertActionResult(transitionForProject(token, 13224L, eventId, 1, "START", requestId(),
                    "开始处置调拨事件"), 1, 2);
            assertActionResult(transitionForProject(token, 13224L, eventId, 2, "RESOLVE", requestId(),
                    "已解决"), 2, 3);
            assertActionResult(transitionForProject(token, 13224L, eventId, 3, "CLOSE", requestId(),
                    "确认关闭"), 3, 4);
            JsonNode closed = data(call("GET", ROUTE + "/get", token, null,
                    Map.of("projectId", "13224", "id", eventId)));
            JsonNode closedLogs = data(call("GET", ROUTE + "/logs", token, null,
                    Map.of("projectId", "13224", "id", eventId, "pageNo", 1, "pageSize", 20)));
            try (Connection connection = database()) {
                assertEquals(1, countWhere(connection,
                        "SELECT COUNT(*) FROM sanitation_collection_task WHERE id=230001 AND status=0 AND version=1"));
            }
            JsonNode afterCloseCandidate = findCandidate(token, 13224L, "TASK", "230001",
                    "2026-11-20", "2026-11-21");
            assertTrue(afterCloseCandidate.path("activeEventId").isNull()
                    || afterCloseCandidate.path("activeEventId").isMissingNode());

            try (Connection connection = database()) {
                execute(connection, "UPDATE sanitation_collection_task SET status=2,version=2 "
                        + "WHERE id=230001 AND tenant_id=1301 AND project_id=13224");
            }
            assertNull(findCandidateOptional(token, 13224L, "TASK", "230001", "2026-11-20", "2026-11-21"));
            assertEquals(closed, data(call("GET", ROUTE + "/get", token, null,
                    Map.of("projectId", "13224", "id", eventId))));
            assertEquals(closedLogs, data(call("GET", ROUTE + "/logs", token, null,
                    Map.of("projectId", "13224", "id", eventId, "pageNo", 1, "pageSize", 20))));
        } finally {
            try (Connection connection = database()) { cleanupTransferFixture(connection); }
        }
    }

    @Test
    @Order(7)
    void projectActionAndSourcePermissionsAreReauthorizedAfterProjectLock() throws Exception {
        resetEvents(PROJECT);
        String operator = login(13401, TENANT);
        String creator = login(13403, TENANT);
        String handler = login(13404, TENANT);

        long membershipVersion;
        try (Connection connection = database()) { membershipVersion = activeMembershipVersion(connection, 13403); }
        String membershipRequest = requestId();
        Map<String, Object> membershipCreate = manualCreate(membershipRequest, "锁后项目撤权验证");
        Connection holder = database();
        holder.setAutoCommit(false);
        Future<JsonNode> membershipCall;
        ExecutorService pool = Executors.newSingleThreadExecutor();
        boolean membershipRevoked = false;
        try {
            lockProject(holder);
            membershipCall = pool.submit(() -> call("POST", ROUTE + "/create", creator, membershipCreate, null));
            Thread.sleep(750);
            assertFalse(membershipCall.isDone(), "create must wait on project lock after initial authorization");
            try (Connection update = database()) {
                assertEquals(1, execute(update,
                        "UPDATE sanitation_project_user SET valid_to=UTC_TIMESTAMP(3) WHERE tenant_id=1301 "
                                + "AND project_id=13221 AND user_id=13403 AND valid_to IS NULL"));
            }
            membershipRevoked = true;
            holder.rollback();
            JsonNode denied = membershipCall.get(20, TimeUnit.SECONDS);
            assertForbidden(denied);
        } finally {
            try { holder.rollback(); } catch (Exception ignored) {}
            holder.close();
            pool.shutdownNow();
            if (membershipRevoked) {
                data(call("POST", "/sanitation/project-user/grant", operator,
                        Map.of("projectId", 13221L, "userId", 13403L, "expectedVersion", membershipVersion,
                                "accessRole", 0), null));
            }
        }
        try (Connection connection = database()) {
            assertEquals(0, countWhere(connection,
                    "SELECT COUNT(*) FROM sanitation_operation_exception_log WHERE project_id=13221 AND request_id="
                            + quote(membershipRequest)));
        }
        JsonNode retriedCreateReply = call("POST", ROUTE + "/create", creator, membershipCreate, null);
        JsonNode retriedCreate = data(retriedCreateReply);
        String membershipEvent = retriedCreate.path("id").asText();
        assertActionResult(retriedCreateReply, 0, 1);
        assertActionResult(transition(operator, membershipEvent, 1, "DISMISS", requestId(), "成员锁验证清理"), 4, 2);

        Set<Long> roleMenus = roleMenus(operator, 36504);
        assertTrue(roleMenus.contains(341215L) && roleMenus.contains(341143L));
        String lockEvent = data(call("POST", ROUTE + "/create", operator,
                manualCreate(requestId(), "锁后操作权限验证"), null)).path("id").asText();
        String actionRequest = requestId();
        Map<String, Object> actionBody = transitionBody(lockEvent, 1, "START", actionRequest, "锁后撤权动作验证");
        Future<JsonNode> actionCall;
        pool = Executors.newSingleThreadExecutor();
        boolean actionMenuRevoked = false;
        holder = database();
        holder.setAutoCommit(false);
        try {
            lockProject(holder);
            actionCall = pool.submit(() -> call("POST", ROUTE + "/transition", handler, actionBody, null));
            Thread.sleep(750);
            assertFalse(actionCall.isDone(), "transition must wait on project lock after initial authorization");
            Set<Long> withoutHandle = new LinkedHashSet<>(roleMenus);
            withoutHandle.remove(341215L);
            assignMenus(operator, 36504, withoutHandle);
            actionMenuRevoked = true;
            holder.rollback();
            assertForbidden(actionCall.get(20, TimeUnit.SECONDS));
        } finally {
            try { holder.rollback(); } catch (Exception ignored) {}
            holder.close();
            pool.shutdownNow();
            if (actionMenuRevoked) assignMenus(operator, 36504, roleMenus);
        }
        JsonNode actionUnchanged = data(call("GET", ROUTE + "/get", operator, null,
                Map.of("projectId", "13221", "id", lockEvent)));
        assertEquals("0", actionUnchanged.path("status").asText());
        assertEquals("1", actionUnchanged.path("version").asText());
        assertActionResult(call("POST", ROUTE + "/transition", handler, actionBody, null), 1, 2);
        assertActionResult(transition(operator, lockEvent, 2, "DISMISS", requestId(), "动作锁验证清理"), 4, 3);

        JsonNode taskCandidate = findCandidate(operator, PROJECT, "TASK", "22001", "2026-11-01", "2026-11-02");
        String sourceEvent = data(call("POST", ROUTE + "/create", operator,
                sourceCreate(taskCandidate, requestId(), "锁后来源权限验证"), null)).path("id").asText();
        String sourceRequest = requestId();
        Map<String, Object> sourceBody = transitionBody(sourceEvent, 1, "START", sourceRequest, "锁后撤来源权限");
        Future<JsonNode> sourceCall;
        pool = Executors.newSingleThreadExecutor();
        boolean sourceMenuRevoked = false;
        holder = database();
        holder.setAutoCommit(false);
        try {
            lockProject(holder);
            sourceCall = pool.submit(() -> call("POST", ROUTE + "/transition", handler, sourceBody, null));
            Thread.sleep(750);
            assertFalse(sourceCall.isDone(), "transition must wait on project lock before source recheck");
            Set<Long> withoutCollection = new LinkedHashSet<>(roleMenus);
            withoutCollection.remove(341143L);
            assignMenus(operator, 36504, withoutCollection);
            sourceMenuRevoked = true;
            holder.rollback();
            assertForbidden(sourceCall.get(20, TimeUnit.SECONDS));
        } finally {
            try { holder.rollback(); } catch (Exception ignored) {}
            holder.close();
            pool.shutdownNow();
            if (sourceMenuRevoked) assignMenus(operator, 36504, roleMenus);
        }
        JsonNode sourceUnchanged = data(call("GET", ROUTE + "/get", operator, null,
                Map.of("projectId", "13221", "id", sourceEvent)));
        assertEquals("0", sourceUnchanged.path("status").asText());
        assertEquals("1", sourceUnchanged.path("version").asText());
        assertActionResult(call("POST", ROUTE + "/transition", handler, sourceBody, null), 1, 2);
        assertActionResult(transition(operator, sourceEvent, 2, "DISMISS", requestId(), "来源锁验证清理"), 4, 3);
        System.out.println("G22_LOCK_REAUTH=" + JSON.writeValueAsString(Map.of(
                "projectRevoked", true, "actionPermissionRevoked", true,
                "sourcePermissionRevoked", true, "allDeniedAfterLock", true, "retrySucceeded", true)));
    }

    private static void prepareTransferFixture(Connection connection) throws Exception {
        cleanupTransferFixture(connection);
        try {
            connection.setAutoCommit(false);
            execute(connection, "INSERT INTO sanitation_vehicle (id,vehicle_code,status,tenant_id,creator,updater) "
                    + "VALUES (13322,'G22-TRANSFER-VEH',0,1301,'13401','13401')");
            execute(connection, "INSERT INTO sanitation_vehicle_history (id,vehicle_id,project_id,plate_number,"
                    + "waste_type,version,valid_from,remark,tenant_id,creator,updater) VALUES "
                    + "(13730,13322,13221,'G22-TRANSFER','OTHER',1,'2026-12-19 00:00:00.000',"
                    + "'G22 transfer fixture',1301,'13401','13401')");
            connection.commit();
        } catch (Exception error) {
            connection.rollback();
            throw error;
        } finally {
            connection.setAutoCommit(true);
        }
        execute(connection, "UPDATE sanitation_vehicle_history SET valid_to='2026-12-20 00:00:00.000' "
                + "WHERE id=13730 AND tenant_id=1301");
        execute(connection, "INSERT INTO sanitation_vehicle_history (id,vehicle_id,project_id,plate_number,"
                + "waste_type,version,valid_from,remark,tenant_id,creator,updater) VALUES "
                + "(13731,13322,13224,'G22-TRANSFER','OTHER',2,'2026-12-20 00:00:01.000',"
                + "'G22 transfer target project',1301,'13401','13401')");
        execute(connection, "INSERT INTO sanitation_collection_task (id,tenant_id,project_id,task_type,task_name,"
                + "vehicle_id,planned_vehicle_history_id,planned_plate_snapshot,planned_waste_type,work_date,"
                + "planned_start,planned_end,status,version,creator,updater) VALUES "
                + "(230001,1301,13224,0,'G22 调拨隔离任务',13322,13731,'G22-TRANSFER','OTHER',"
                + "'2026-11-20','2026-11-20 00:00:00.000','2026-11-20 01:00:00.000',0,1,'13401','13401')");
    }

    private static void transferTestVehicle(Connection connection) throws Exception {
        execute(connection, "UPDATE sanitation_vehicle_history SET valid_to='2026-12-21 00:00:00.000' "
                + "WHERE id=13731 AND tenant_id=1301");
        execute(connection, "INSERT INTO sanitation_vehicle_history (id,vehicle_id,project_id,plate_number,"
                + "waste_type,version,valid_from,remark,tenant_id,creator,updater) VALUES "
                + "(13732,13322,13221,'G22-TRANSFER-NEW','OTHER',3,'2026-12-21 00:00:01.000',"
                + "'G22 transfer back to other project',1301,'13401','13401')");
    }

    private static void cleanupTransferFixture(Connection connection) throws Exception {
        execute(connection, "DELETE FROM sanitation_vehicle_history WHERE tenant_id=1301 AND vehicle_id=13322");
        execute(connection, "DELETE FROM sanitation_collection_task WHERE tenant_id=1301 AND id=230001");
        execute(connection, "DELETE FROM sanitation_vehicle WHERE tenant_id=1301 AND id=13322");
        deleteEvents(connection, 13224L);
    }

    private static void resetEvents(long projectId) throws Exception {
        try (Connection connection = database()) { deleteEvents(connection, projectId); }
    }

    private static void deleteEvents(Connection connection, long projectId) throws Exception {
        try (PreparedStatement logs = connection.prepareStatement(
                "DELETE FROM sanitation_operation_exception_log WHERE tenant_id=? AND project_id=?");
             PreparedStatement events = connection.prepareStatement(
                     "DELETE FROM sanitation_operation_exception WHERE tenant_id=? AND project_id=?")) {
            logs.setLong(1, TENANT); logs.setLong(2, projectId); logs.executeUpdate();
            events.setLong(1, TENANT); events.setLong(2, projectId); events.executeUpdate();
        }
    }

    private static void createFailureTrigger(Connection connection) throws Exception {
        dropFailureTrigger(connection);
        execute(connection, "CREATE TRIGGER g22_fail_log_insert BEFORE INSERT ON "
                + "sanitation_operation_exception_log FOR EACH ROW SIGNAL SQLSTATE '45000' "
                + "SET MESSAGE_TEXT='G22 injected log insert failure'");
    }

    private static void dropFailureTrigger(Connection connection) throws Exception {
        execute(connection, "DROP TRIGGER IF EXISTS g22_fail_log_insert");
    }

    private static void assertDuplicateOpenRejected(Connection connection, long eventId) throws Exception {
        connection.setAutoCommit(false);
        try {
            execute(connection, "INSERT INTO sanitation_operation_exception "
                    + "(tenant_id,project_id,source_type,source_id,exception_type,source_version,source_snapshot,"
                    + "source_sha256,observed_at,title,description,severity,status,version,active_marker,"
                    + "created_by_user_id,creator,create_time,updater,update_time,deleted) SELECT "
                    + "tenant_id,project_id,source_type,source_id,exception_type,source_version,source_snapshot,"
                    + "source_sha256,observed_at,title,description,severity,status,version,active_marker,"
                    + "created_by_user_id,creator,create_time,updater,update_time,deleted "
                    + "FROM sanitation_operation_exception WHERE id=" + eventId);
            fail("Duplicate open event must be rejected by database unique constraint");
        } catch (SQLException expected) {
            assertTrue(expected.getSQLState() != null && expected.getSQLState().startsWith("23"), expected.toString());
            connection.rollback();
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private static Map<String, TableSnapshot> snapshotAllSanitationTables() throws Exception {
        try (Connection connection = database()) {
            List<String> tables = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet rows = statement.executeQuery("SELECT table_name FROM information_schema.tables "
                         + "WHERE table_schema=DATABASE() AND table_name LIKE 'sanitation_%' ORDER BY table_name")) {
                while (rows.next()) {
                    String table = rows.getString(1);
                    if (!table.equals("sanitation_operation_exception")
                            && !table.equals("sanitation_operation_exception_log")) tables.add(table);
                }
            }
            Map<String, TableSnapshot> result = new LinkedHashMap<>();
            for (String table : tables) result.put(table, snapshotTable(connection, table));
            return result;
        }
    }

    private static TableSnapshot snapshotTable(Connection connection, String table) throws Exception {
        List<String> rowHashes = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT * FROM " + table)) {
            ResultSetMetaData metadata = rows.getMetaData();
            while (rows.next()) {
                MessageDigest digest = sha256();
                for (int column = 1; column <= metadata.getColumnCount(); column++) {
                    Object value = rows.getObject(column);
                    String canonical = value == null ? "<NULL>"
                            : value instanceof byte[] bytes ? "B:" + HexFormat.of().formatHex(bytes)
                            : "V:" + value.getClass().getName() + ":" + value;
                    byte[] bytes = canonical.getBytes(StandardCharsets.UTF_8);
                    digest.update(Integer.toString(bytes.length).getBytes(StandardCharsets.US_ASCII));
                    digest.update((byte) 0x1f);
                    digest.update(bytes);
                    digest.update((byte) 0x1e);
                }
                rowHashes.add(HexFormat.of().formatHex(digest.digest()));
            }
        }
        Collections.sort(rowHashes);
        MessageDigest tableDigest = sha256();
        for (String hash : rowHashes) {
            tableDigest.update(hash.getBytes(StandardCharsets.US_ASCII));
            tableDigest.update((byte) '\n');
        }
        return new TableSnapshot(rowHashes.size(), HexFormat.of().formatHex(tableDigest.digest()));
    }

    private static IngestOriginal ingestOriginal() throws Exception {
        try (Connection connection = database();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT raw_payload,payload_sha256 FROM sanitation_ingest_event WHERE id=850021");
             ResultSet row = statement.executeQuery()) {
            assertTrue(row.next());
            byte[] raw = row.getBytes(1);
            byte[] stored = row.getBytes(2);
            return new IngestOriginal(raw, stored, sha256().digest(raw));
        }
    }

    private static void lockProject(Connection holder) throws Exception {
        try (PreparedStatement statement = holder.prepareStatement(
                "SELECT id FROM sanitation_project WHERE tenant_id=? AND id=? FOR UPDATE")) {
            statement.setLong(1, TENANT);
            statement.setLong(2, PROJECT);
            try (ResultSet row = statement.executeQuery()) { assertTrue(row.next()); }
        }
    }

    private static long activeMembershipVersion(Connection connection, long userId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT version FROM sanitation_project_user WHERE tenant_id=? AND project_id=? "
                        + "AND user_id=? AND valid_to IS NULL ORDER BY version DESC LIMIT 1")) {
            statement.setLong(1, TENANT);
            statement.setLong(2, PROJECT);
            statement.setLong(3, userId);
            try (ResultSet row = statement.executeQuery()) {
                assertTrue(row.next());
                return row.getLong(1);
            }
        }
    }

    private static Set<Long> roleMenus(String operator, long roleId) throws Exception {
        JsonNode reply = data(call("GET", "/system/permission/list-role-menus", operator, null,
                Map.of("roleId", roleId)));
        Set<Long> result = new LinkedHashSet<>();
        reply.forEach(node -> result.add(node.asLong()));
        return result;
    }

    private static void assignMenus(String operator, long roleId, Set<Long> menus) throws Exception {
        data(call("POST", "/system/permission/assign-role-menu", operator,
                Map.of("roleId", roleId, "menuIds", menus), null));
    }

    private static String explain(Connection connection, String sql) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("EXPLAIN " + sql)) {
            ArrayNode result = JSON.createArrayNode();
            ResultSetMetaData metadata = rows.getMetaData();
            while (rows.next()) {
                ObjectNode row = JSON.createObjectNode();
                for (int column = 1; column <= metadata.getColumnCount(); column++) {
                    row.put(metadata.getColumnLabel(column), rows.getString(column));
                }
                result.add(row);
            }
            assertFalse(result.isEmpty());
            return JSON.writeValueAsString(result);
        }
    }

    private static void assertExplainPlan(String plan, String expectedPossibleIndex, long maxRowsExamined,
                                          boolean requireSelectedKey) throws Exception {
        JsonNode root = JSON.readTree(plan);
        assertTrue(plan.contains("\"possible_keys\""), plan);
        boolean available = false;
        for (JsonNode row : root) {
            for (String candidate : row.path("possible_keys").asText("").split(",")) {
                available |= expectedPossibleIndex.equals(candidate.trim());
            }
        }
        assertTrue(available, "Expected optimizer to identify available index "
                + expectedPossibleIndex + ": " + plan);
        if (requireSelectedKey) {
            boolean selected = false;
            for (JsonNode row : root) selected |= expectedPossibleIndex.equals(row.path("key").asText());
            assertTrue(selected, plan);
        }
        List<Long> examined = new ArrayList<>();
        collectRowsExamined(root, examined);
        assertFalse(examined.isEmpty(), plan);
        assertTrue(examined.stream().allMatch(rows -> rows <= maxRowsExamined),
                "Plan examined beyond bounded project cohort: " + examined + "\n" + plan);
    }

    private static void collectRowsExamined(JsonNode node, List<Long> output) {
        if (node == null) return;
        if (node.isObject()) {
            if (node.has("rows")) output.add(node.path("rows").asLong());
            node.elements().forEachRemaining(child -> collectRowsExamined(child, output));
        } else if (node.isArray()) {
            node.elements().forEachRemaining(child -> collectRowsExamined(child, output));
        }
    }

    private static long elapsedMillis(long start) {
        return Duration.ofNanos(System.nanoTime() - start).toMillis();
    }

    private static Map<String, Object> scaleCandidateParams(String sourceType, int pageNo, int pageSize) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("projectId", "13225");
        params.put("sourceType", sourceType);
        params.put("from", "2026-11-01");
        params.put("to", "2026-12-01");
        params.put("pageNo", pageNo);
        params.put("pageSize", pageSize);
        return params;
    }

    private static long count(Connection connection, String table, long projectId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM " + table + " WHERE tenant_id=? AND project_id=?")) {
            statement.setLong(1, TENANT);
            statement.setLong(2, projectId);
            try (ResultSet row = statement.executeQuery()) { assertTrue(row.next()); return row.getLong(1); }
        }
    }

    private static long countWhere(Connection connection, String sql) throws Exception {
        try (Statement statement = connection.createStatement(); ResultSet row = statement.executeQuery(sql)) {
            assertTrue(row.next());
            return row.getLong(1);
        }
    }

    private static int execute(Connection connection, String sql) throws Exception {
        try (Statement statement = connection.createStatement()) { return statement.executeUpdate(sql); }
    }

    private static Connection database() throws Exception {
        String url = System.getenv("ENG002G22_DB_URL");
        String user = System.getenv("ENG002G22_DB_USER");
        String password = System.getenv("ENG002G22_DB_PASSWORD");
        assertNotNull(url, "ENG002G22_DB_URL is required");
        assertNotNull(user, "ENG002G22_DB_USER is required");
        assertNotNull(password, "ENG002G22_DB_PASSWORD is required");
        assertFalse(url.contains(":3306/"), "Consistency tests must not target the default shared database port");
        return DriverManager.getConnection(url, user, password);
    }

    private static JsonNode findCandidate(String token, long project, String source, String sourceId,
                                          String from, String to) throws Exception {
        JsonNode found = findCandidateOptional(token, project, source, sourceId, from, to);
        assertNotNull(found, "Missing candidate " + project + "/" + source + "/" + sourceId);
        return found;
    }

    private static JsonNode findCandidateOptional(String token, long project, String source, String sourceId,
                                                  String from, String to) throws Exception {
        JsonNode page = data(call("GET", ROUTE + "/candidates", token, null,
                Map.of("projectId", Long.toString(project), "sourceType", source, "from", from, "to", to,
                        "pageNo", 1, "pageSize", 100)));
        for (JsonNode row : page.path("list")) {
            if (sourceId.equals(row.path("sourceId").asText())) return row;
        }
        return null;
    }

    private static Map<String, Object> sourceCreate(JsonNode candidate, String requestId, String title) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", candidate.path("projectId").asText());
        body.put("sourceType", candidate.path("sourceType").asText());
        body.put("sourceId", candidate.path("sourceId").asText());
        body.put("exceptionType", candidate.path("exceptionType").asText());
        body.put("expectedDigest", candidate.path("canonicalDigest").asText());
        body.put("requestId", requestId);
        body.put("title", title);
        body.put("description", "一致性验证来源事件。");
        body.put("severity", 1);
        return body;
    }

    private static Map<String, Object> manualCreate(String requestId, String title) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", "13221");
        body.put("sourceType", "MANUAL");
        body.put("requestId", requestId);
        body.put("title", title);
        body.put("description", "一致性测试人工现场运营问题。");
        body.put("severity", 1);
        return body;
    }

    private static Map<String, Object> transitionBody(String id, int version, String action,
                                                      String requestId, String reason) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", "13221");
        body.put("id", id);
        body.put("expectedVersion", version);
        body.put("action", action);
        body.put("requestId", requestId);
        body.put("reason", reason);
        return body;
    }

    private static JsonNode transition(String token, String id, int version, String action,
                                       String requestId, String reason) throws Exception {
        return call("POST", ROUTE + "/transition", token,
                transitionBody(id, version, action, requestId, reason), null);
    }

    private static JsonNode transitionForProject(String token, long projectId, String id, int version,
                                                 String action, String requestId, String reason) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", Long.toString(projectId));
        body.put("id", id);
        body.put("expectedVersion", version);
        body.put("action", action);
        body.put("requestId", requestId);
        body.put("reason", reason);
        return call("POST", ROUTE + "/transition", token, body, null);
    }

    private static RawResponse rawCall(String method, String path, String token, Object body,
                                       Map<String, ?> params) throws Exception {
        HttpRequest request = request(method, path, token, body, params);
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        String raw = response.body();
        JsonNode json = null;
        if (raw != null && !raw.isBlank()) {
            try { json = JSON.readTree(raw); } catch (Exception ignored) {}
        }
        return new RawResponse(response.statusCode(), json, raw);
    }

    private static HttpRequest request(String method, String path, String token, Object body,
                                       Map<String, ?> params) throws Exception {
        int port = Integer.parseInt(System.getenv("ENG002G22_HTTP_PORT"));
        assertTrue(port > 1024 && port <= 65535 && port != 3306);
        String url = "http://127.0.0.1:" + port + "/admin-api" + path;
        if (params != null && !params.isEmpty()) {
            StringBuilder query = new StringBuilder();
            for (var entry : params.entrySet()) {
                if (entry.getValue() == null) continue;
                query.append(query.isEmpty() ? '?' : '&').append(urlEncode(entry.getKey())).append('=')
                        .append(urlEncode(String.valueOf(entry.getValue())));
            }
            url += query;
        }
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30)).header("tenant-id", Long.toString(TENANT));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body == null) request.method(method, HttpRequest.BodyPublishers.noBody());
        else request.header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        return request.build();
    }

    private static void assertFailureResponse(RawResponse response, String stage) {
        assertTrue(response.httpStatus() == 200 || response.httpStatus() >= 500, response.toString());
        if (response.json() != null) {
            assertNotEquals(0, response.json().path("code").asInt(), response.json().toString());
            assertTrue(response.json().path("data").isNull()
                    || response.json().path("data").isMissingNode(), response.json().toString());
        } else {
            assertTrue(response.httpStatus() >= 500, "Expected sanitized server failure for " + stage);
        }
    }

    private static void assertActionResult(JsonNode reply, int status, int version) {
        JsonNode result = data(reply);
        assertEquals(status, result.path("status").asInt(), reply.toString());
        assertEquals(version, result.path("version").asInt(), reply.toString());
    }

    private static void assertNoDataError(JsonNode reply) {
        assertNotEquals(0, reply.path("code").asInt(), reply.toString());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode(), reply.toString());
    }

    private static void assertForbidden(JsonNode reply) {
        assertEquals(403, reply.path("code").asInt(), reply.toString());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode(), reply.toString());
    }

    private static JsonNode call(String method, String path, String token, Object body,
                                 Map<String, ?> params) throws Exception {
        return SanitationExceptionIntegrationTest.call(method, path, TENANT, token, body, params);
    }

    private static JsonNode data(JsonNode reply) {
        return SanitationExceptionIntegrationTest.data(reply);
    }

    private static String login(long user, long tenant) throws Exception {
        return SanitationExceptionIntegrationTest.login(user, tenant);
    }

    private static String requestId() {
        return "g22-con-" + UUID.randomUUID();
    }

    private static String quote(String value) {
        return "'" + value.replace("\\", "\\\\").replace("'", "''") + "'";
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static LocalDate shanghaiToday() {
        return LocalDate.now(BUSINESS_ZONE);
    }

    private static MessageDigest sha256() throws Exception {
        return MessageDigest.getInstance("SHA-256");
    }

    private record TableSnapshot(long rows, String sha256) {}

    private record IngestOriginal(byte[] rawPayload, byte[] storedSha256, byte[] sha256) {}

    private record RawResponse(int httpStatus, JsonNode json, String raw) {
        Map<String, Object> summary() {
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("httpStatus", httpStatus);
            value.put("code", json == null ? null : json.path("code").asInt());
            value.put("dataAbsent", json == null || json.path("data").isNull() || json.path("data").isMissingNode());
            return value;
        }
    }
}
