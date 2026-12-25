package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G22_HTTP_TEST", matches = "enabled")
class SanitationExceptionIntegrationTest {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String ROUTE = "/sanitation/exception";
    private static final String PROJECT = "13221";
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    @Test
    void weighingCandidatesUseLatestReviewQualityFlagsAndShanghaiReceiptWindow() throws Exception {
        String token = login(13401, 1301);
        JsonNode page = data(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "WEIGHING", "2026-11-01", "2026-11-15", 1, 100)));

        assertEquals("8", page.path("total").asText());
        List<String> keys = new ArrayList<>();
        for (JsonNode row : page.path("list")) {
            keys.add(row.path("sourceId").asText() + ":" + row.path("exceptionType").asText());
            assertEquals(PROJECT, row.path("projectId").asText());
            assertEquals("WEIGHING", row.path("sourceType").asText());
            assertEquals("WEIGHING_RECEIVED_AT", row.path("observedBasis").asText());
            assertEquals(64, row.path("canonicalDigest").asText().length());
            assertTrue(row.path("sourceSnapshot").isObject());
        }
        assertEquals(List.of(
                "21012:WEIGHING_QUALITY",
                "21009:WEIGHING_QUALITY",
                "21008:WEIGHING_UNRESOLVED",
                "21007:WEIGHING_UNRESOLVED",
                "21004:WEIGHING_QUALITY",
                "21002:WEIGHING_QUALITY",
                "21001:WEIGHING_NEEDS_EVIDENCE",
                "21010:WEIGHING_QUALITY"), keys);

        var byId = new LinkedHashMap<String, JsonNode>();
        page.path("list").forEach(row -> byId.put(row.path("sourceId").asText(), row));
        assertEquals("1", byId.get("21001").path("sourceVersion").asText());
        assertEquals("2026-11-01T01:01:00Z", byId.get("21001").path("sourceBusinessTime").asText());
        assertEquals("0", byId.get("21002").path("sourceVersion").asText());
        assertTrue(byId.get("21002").path("sourceSnapshot").path("measurementProblem").asBoolean());
        assertTrue(byId.get("21002").path("sourceSnapshot").path("timeProblem").asBoolean());
        assertTrue(byId.get("21002").path("sourceSnapshot").path("attributionProblem").asBoolean());
        assertTrue(byId.get("21002").path("sourceSnapshot").path("unallocatable").asBoolean());
        assertTrue(byId.get("21002").path("sourceSnapshot").path("netWeight").isNull());
        assertEquals("1", byId.get("21007").path("sourceVersion").asText());
        assertEquals("1", byId.get("21008").path("sourceVersion").asText());
        assertFalse(byId.containsKey("21005"), "EXCLUDED latest review must be excluded");
        assertFalse(byId.containsKey("21006"), "latest accepted resolved revision must override old NEEDS_EVIDENCE");

        JsonNode fullMonth = data(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "WEIGHING", "2026-11-01", "2026-12-01", 1, 100)));
        List<String> fullIds = new ArrayList<>();
        fullMonth.path("list").forEach(row -> fullIds.add(row.path("sourceId").asText()));
        assertTrue(fullIds.contains("21010"), "2026-10-31T16:00Z is 2026-11-01 in Asia/Shanghai and included");
        assertFalse(fullIds.contains("21011"), "2026-11-30T16:00Z is 2026-12-01 local and excluded by [from,to)");

        JsonNode repeated = data(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "WEIGHING", "2026-11-01", "2026-11-15", 1, 100)));
        assertEquals(page, repeated, "candidate query must be deterministic for unchanged facts");
    }

    @Test
    void taskAndPointCandidatesRespectStatusAndNaturalDayCohorts() throws Exception {
        String token = login(13401, 1301);
        JsonNode tasks = data(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "TASK", "2026-11-01", "2026-12-01", 1, 100)));
        List<String> taskIds = new ArrayList<>();
        tasks.path("list").forEach(row -> {
            assertEquals("TASK_OVERDUE", row.path("exceptionType").asText());
            assertEquals("TASK_PLANNED_END_UTC<DB_CUTOFF", row.path("observedBasis").asText());
            taskIds.add(row.path("sourceId").asText());
        });
        assertEquals(List.of("22012", "22002", "22001"), taskIds);
        assertFalse(taskIds.contains("22003"), "completed task is not overdue");
        assertFalse(taskIds.contains("22004"), "cancelled task is not overdue");
        assertFalse(taskIds.contains("22005"), "future planned_end is not overdue");

        JsonNode points = data(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "TASK_POINT", "2026-11-01", "2026-12-01", 1, 100)));
        assertEquals("1", points.path("total").asText());
        JsonNode point = points.path("list").get(0);
        assertEquals("22101", point.path("sourceId").asText());
        assertEquals("TASK_POINT_INCOMPLETE", point.path("exceptionType").asText());
        assertEquals("22010", point.path("sourceSnapshot").path("taskId").asText());
        assertEquals("4", point.path("sourceSnapshot").path("resultStatus").asText());
        assertEquals("2026-11-09T16:00:00Z", point.path("sourceBusinessTime").asText());
        assertEquals("TASK_WORK_DATE_ASIA_SHANGHAI", point.path("observedBasis").asText());

        JsonNode december = data(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "TASK_POINT", "2026-12-01", "2026-12-02", 1, 100)));
        assertEquals("1", december.path("total").asText());
        assertEquals("22108", december.path("list").get(0).path("sourceId").asText());
    }

    @Test
    void deliveryCandidatesUseLatestAcceptedRevisionAndExactDifferenceComparison() throws Exception {
        String token = login(13401, 1301);
        JsonNode page = data(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "DELIVERY", "2026-11-01", "2026-11-15", 1, 100)));
        assertEquals("5", page.path("total").asText());
        List<String> keys = new ArrayList<>();
        page.path("list").forEach(row ->
                keys.add(row.path("sourceId").asText() + ":" + row.path("exceptionType").asText()));
        assertEquals(List.of(
                "43027:DELIVERY_DIFFERENCE",
                "43024:DELIVERY_DIFFERENCE",
                "43022:DELIVERY_UNCOMPUTABLE",
                "43021:DELIVERY_UNCOMPUTABLE",
                "43033:DELIVERY_UNCOMPUTABLE"), keys);

        JsonNode exceeded = page.path("list").get(1);
        assertEquals("1", exceeded.path("sourceVersion").asText());
        assertEquals("2026-11-04T03:00:00Z", exceeded.path("sourceBusinessTime").asText());
        assertEquals("DELIVERY_LATEST_ACCEPTED_REVISION_BUSINESS_TIME", exceeded.path("observedBasis").asText());
        assertEquals("80.000", exceeded.path("sourceSnapshot").path("effectiveKg").asText());
        assertEquals("5.000", exceeded.path("sourceSnapshot").path("differenceKg").asText());
        assertEquals("5.000", exceeded.path("sourceSnapshot").path("reminderPct").asText());
        assertEquals("2", exceeded.path("sourceSnapshot").path("reconciliationStatus").asText());
        assertEquals(64, exceeded.path("sourceSnapshot").path("basisSha256").asText().length());

        List<String> ids = new ArrayList<>();
        page.path("list").forEach(row -> ids.add(row.path("sourceId").asText()));
        for (String excluded : List.of("43023", "43025", "43026", "43028", "43029", "43030", "43031",
                "43034", "43035", "43036")) {
            assertFalse(ids.contains(excluded), "delivery must be excluded: " + excluded);
        }
        assertEquals("DELIVERY_DIFFERENCE", page.path("list").get(0).path("exceptionType").asText(),
                "negative difference uses absolute value");

        JsonNode month = data(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "DELIVERY", "2026-11-01", "2026-12-01", 1, 100)));
        List<String> monthIds = new ArrayList<>();
        month.path("list").forEach(row -> monthIds.add(row.path("sourceId").asText()));
        assertTrue(monthIds.contains("43033"));
        assertFalse(monthIds.contains("43032"), "2026-11-30T16:00Z is 2026-12-01 local");
    }

    @Test
    void sourceRegistrationSnapshotsFactsAndBlocksDuplicateActiveEvents() throws Exception {
        String token = login(13401, 1301);
        JsonNode candidate = findCandidate(token, "WEIGHING", "21002", "2026-11-02", "2026-11-03");
        String requestId = requestId();
        Map<String, Object> body = sourceCreate(candidate, requestId, "来源登记验证", 2);

        JsonNode created = data(call("POST", ROUTE + "/create", 1301, token, body, null));
        String id = created.path("id").asText();
        assertEquals("0", created.path("status").asText());
        assertEquals("1", created.path("version").asText());

        JsonNode detail = data(call("GET", ROUTE + "/get", 1301, token, null,
                Map.of("projectId", PROJECT, "id", id)));
        assertEquals("WEIGHING", detail.path("sourceType").asText());
        assertEquals("21002", detail.path("sourceId").asText());
        assertEquals("WEIGHING_QUALITY", detail.path("exceptionType").asText());
        assertEquals("0", detail.path("sourceVersion").asText());
        assertEquals(candidate.path("canonicalDigest").asText(), detail.path("sourceSha256").asText());
        assertEquals(candidate.path("sourceSnapshot"), detail.path("sourceSnapshot"));
        assertEquals("来源登记验证", detail.path("title").asText());
        assertEquals("2", detail.path("severity").asText());

        JsonNode replay = data(call("POST", ROUTE + "/create", 1301, token, body, null));
        assertEquals(id, replay.path("id").asText());
        assertEquals("0", replay.path("status").asText());
        assertEquals("1", replay.path("version").asText());

        Map<String, Object> duplicate = new LinkedHashMap<>(body);
        duplicate.put("requestId", requestId());
        assertConflict(call("POST", ROUTE + "/create", 1301, token, duplicate, null));

        Map<String, Object> changedDigest = new LinkedHashMap<>(body);
        changedDigest.put("requestId", requestId());
        changedDigest.put("expectedDigest", "0".repeat(64));
        assertConflict(call("POST", ROUTE + "/create", 1301, token, changedDigest, null));

        Map<String, Object> invalidSourceType = new LinkedHashMap<>(body);
        invalidSourceType.put("requestId", requestId());
        invalidSourceType.put("exceptionType", "WEIGHING_UNRESOLVED");
        assertConflict(call("POST", ROUTE + "/create", 1301, token, invalidSourceType, null));

        String start = requestId();
        String resolve = requestId();
        String close = requestId();
        assertActionResult(transition(token, id, 1, "START", start, "开始核实"), 1, 2);
        assertActionResult(transition(token, id, 2, "RESOLVE", resolve, "现场已完成核实"), 2, 3);
        assertActionResult(transition(token, id, 3, "CLOSE", close, "确认处置闭环"), 3, 4);

        JsonNode afterClose = findCandidate(token, "WEIGHING", "21002", "2026-11-02", "2026-11-03");
        assertEquals(candidate.path("canonicalDigest").asText(), afterClose.path("canonicalDigest").asText(),
                "closing an exception must not alter source facts");
        assertTrue(afterClose.path("activeEventId").isNull() || afterClose.path("activeEventId").isMissingNode());

        String secondRequest = requestId();
        JsonNode second = data(call("POST", ROUTE + "/create", 1301, token,
                sourceCreate(afterClose, secondRequest, "独立后续事件", 1), null));
        assertNotEquals(id, second.path("id").asText());
        assertActionResult(transition(token, second.path("id").asText(), 1, "DISMISS", requestId(), "非异常复核"),
                4, 2);
    }

    @Test
    void manualEventEnforcesStateMachineIdempotencyAndImmutableHistory() throws Exception {
        String full = login(13401, 1301);
        String creatorOnly = login(13403, 1301);
        String handlerOnly = login(13404, 1301);
        String titlePrefix = "G22 manual lifecycle ";
        String createRequest = requestId();
        Map<String, Object> createBody = manualCreate(createRequest, titlePrefix + createRequest, 2);

        JsonNode createReply = call("POST", ROUTE + "/create", 1301, full, createBody, null);
        JsonNode created = data(createReply);
        String id = created.path("id").asText();
        assertActionResult(createReply, 0, 1);

        String startRequest = requestId();
        Map<String, Object> startBody = transitionBody(id, 1, "START", startRequest, "开始处理");
        assertActionResult(call("POST", ROUTE + "/transition", 1301, full, startBody, null), 1, 2);

        JsonNode createReplayReply = call("POST", ROUTE + "/create", 1301, full, createBody, null);
        JsonNode createReplay = data(createReplayReply);
        assertEquals(id, createReplay.path("id").asText());
        assertActionResult(createReplayReply, 0, 1);

        String noteRequest = requestId();
        assertActionResult(transition(full, id, 2, "NOTE", noteRequest, "补充现场说明"), 1, 3);
        JsonNode startReplay = call("POST", ROUTE + "/transition", 1301, full, startBody, null);
        assertActionResult(startReplay, 1, 2);

        String resolveRequest = requestId();
        assertActionResult(transition(full, id, 3, "RESOLVE", resolveRequest, "问题已解决"), 2, 4);
        String closeRequest = requestId();
        assertActionResult(transition(full, id, 4, "CLOSE", closeRequest, "确认关闭"), 3, 5);
        JsonNode closeReplay = call("POST", ROUTE + "/transition", 1301, full,
                transitionBody(id, 4, "CLOSE", closeRequest, "确认关闭"), null);
        assertActionResult(closeReplay, 3, 5);

        JsonNode detail = data(call("GET", ROUTE + "/get", 1301, full, null,
                Map.of("projectId", PROJECT, "id", id)));
        assertEquals("3", detail.path("status").asText());
        assertEquals("5", detail.path("version").asText());
        assertTrue(detail.path("sourceSnapshot").isNull());
        assertTrue(detail.path("sourceSha256").isNull());

        JsonNode logs = data(call("GET", ROUTE + "/logs", 1301, full, null,
                Map.of("projectId", PROJECT, "id", id, "pageNo", 1, "pageSize", 20)));
        assertEquals("5", logs.path("total").asText());
        assertEquals(List.of("CLOSE", "RESOLVE", "NOTE", "START", "CREATE"),
                fieldValues(logs.path("list"), "actionType"));
        assertEquals(List.of("5", "4", "3", "2", "1"),
                fieldValues(logs.path("list"), "resultVersion"));

        assertConflict(transition(full, id, 5, "DISMISS", requestId(), "终态不可改判"));
        assertConflict(transition(full, id, 5, "START", requestId(), "终态不可重开"));
        assertConflict(call("POST", ROUTE + "/transition", 1301, handlerOnly, startBody, null));

        Map<String, Object> changed = new LinkedHashMap<>(createBody);
        changed.put("title", titlePrefix + "changed");
        assertConflict(call("POST", ROUTE + "/create", 1301, full, changed, null));
        assertConflict(call("POST", ROUTE + "/create", 1301, creatorOnly, createBody, null));

        JsonNode second = data(call("POST", ROUTE + "/create", 1301, full,
                manualCreate(requestId(), "G22 resume lifecycle", 1), null));
        String secondId = second.path("id").asText();
        assertActionResult(transition(full, secondId, 1, "START", requestId(), "开始"), 1, 2);
        assertActionResult(transition(full, secondId, 2, "RESOLVE", requestId(), "已解决"), 2, 3);
        assertActionResult(transition(full, secondId, 3, "RESUME", requestId(), "复查未解决"), 1, 4);
        assertActionResult(transition(full, secondId, 4, "RESOLVE", requestId(), "再次解决"), 2, 5);
        assertActionResult(transition(full, secondId, 5, "DISMISS", requestId(), "最终确认非异常"), 4, 6);
        JsonNode secondLogs = data(call("GET", ROUTE + "/logs", 1301, full, null,
                Map.of("projectId", PROJECT, "id", secondId, "pageNo", 1, "pageSize", 20)));
        assertEquals("6", secondLogs.path("total").asText());
    }

    @Test
    void invalidRequestsAndCrossDomainParametersReturnNoBusinessData() throws Exception {
        String token = login(13401, 1301);
        assertBadRequest(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "WEIGHING", "2026-11-01", "2026-11-01", 1, 20)));
        assertBadRequest(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "WEIGHING", "2026-11-01", "2026-12-03", 1, 20)));
        assertBadRequest(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "WEIGHING", "2026-11-01", "2026-11-02", 1, 101)));
        assertBadRequest(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, "UNKNOWN", "2026-11-01", "2026-11-02", 1, 20)));
        assertBadRequest(call("GET", ROUTE + "/page", 1301, token, null,
                Map.of("projectId", PROJECT, "sourceType", "TASK", "from", "2026-11-01", "to", "2026-11-02",
                        "exceptionType", "DELIVERY_DIFFERENCE", "pageNo", 1, "pageSize", 20)));
        assertBadRequest(call("POST", ROUTE + "/create", 1301, token,
                Map.of("projectId", PROJECT, "sourceType", "MANUAL", "sourceId", "21001",
                        "requestId", requestId(), "title", "人工", "description", "描述", "severity", 1), null));
        JsonNode manual = data(call("POST", ROUTE + "/create", 1301, token,
                manualCreate(requestId(), "边界校验事件", 1), null));
        String id = manual.path("id").asText();
        assertConflict(transition(token, id, 1, "NOTE", requestId(), "非法状态"));
        assertBadRequest(transition(token, id, 1, "START", requestId(), "   "));
        assertBadRequest(transition(token, id, 0, "START", requestId(), "错误版本"));
        assertBadRequest(transition(token, id, 1, "UNKNOWN", requestId(), "未知动作"));
    }

    static String login(long user, long tenant) throws Exception {
        String password = System.getenv("ENG002G22_USER_" + user);
        assertNotNull(password, "Missing isolated fixture password for user " + user);
        JsonNode reply = call("POST", "/system/auth/login", tenant, null,
                Map.of("username", "eng22lab" + user, "password", password), null);
        return data(reply).path("accessToken").asText();
    }

    static JsonNode call(String method, String path, long tenant, String token, Object body,
                         Map<String, ?> params) throws Exception {
        int port = Integer.parseInt(System.getenv("ENG002G22_HTTP_PORT"));
        assertTrue(port > 1024 && port <= 65535 && port != 3306);
        String url = "http://127.0.0.1:" + port + "/admin-api" + path;
        if (params != null && !params.isEmpty()) {
            StringBuilder query = new StringBuilder();
            for (var entry : params.entrySet()) {
                if (entry.getValue() == null) continue;
                query.append(query.isEmpty() ? '?' : '&').append(enc(entry.getKey())).append('=')
                        .append(enc(String.valueOf(entry.getValue())));
            }
            url += query;
        }
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30)).header("tenant-id", Long.toString(tenant));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body == null) request.method(method, HttpRequest.BodyPublishers.noBody());
        else request.header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        HttpResponse<String> response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertTrue(response.statusCode() == 200 || response.statusCode() == 403,
                "Unexpected HTTP status " + response.statusCode());
        return response.body().isBlank() ? JSON.createObjectNode() : JSON.readTree(response.body());
    }

    static JsonNode data(JsonNode reply) {
        assertEquals(0, reply.path("code").asInt(), reply.toString());
        assertFalse(reply.path("data").isNull() || reply.path("data").isMissingNode(), reply.toString());
        return reply.path("data");
    }

    static void assertBadRequest(JsonNode reply) {
        assertEquals(400, reply.path("code").asInt(), reply.toString());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode());
    }

    static void assertConflict(JsonNode reply) {
        assertEquals(409, reply.path("code").asInt(), reply.toString());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode());
    }

    private static Map<String, Object> candidateParams(String project, String sourceType, String from,
                                                       String to, int pageNo, int pageSize) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("projectId", project);
        params.put("sourceType", sourceType);
        params.put("from", from);
        params.put("to", to);
        params.put("pageNo", pageNo);
        params.put("pageSize", pageSize);
        return params;
    }

    private static JsonNode findCandidate(String token, String sourceType, String sourceId,
                                          String from, String to) throws Exception {
        JsonNode page = data(call("GET", ROUTE + "/candidates", 1301, token, null,
                candidateParams(PROJECT, sourceType, from, to, 1, 100)));
        for (JsonNode row : page.path("list")) {
            if (sourceId.equals(row.path("sourceId").asText())) return row;
        }
        throw new AssertionError("Missing candidate " + sourceType + "/" + sourceId);
    }

    private static Map<String, Object> sourceCreate(JsonNode candidate, String requestId,
                                                    String title, int severity) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", candidate.path("projectId").asText());
        body.put("sourceType", candidate.path("sourceType").asText());
        body.put("sourceId", candidate.path("sourceId").asText());
        body.put("exceptionType", candidate.path("exceptionType").asText());
        body.put("expectedDigest", candidate.path("canonicalDigest").asText());
        body.put("requestId", requestId);
        body.put("title", title);
        body.put("description", "由真实候选快照登记，保留来源事实用于后续独立处置。");
        body.put("severity", severity);
        return body;
    }

    private static Map<String, Object> manualCreate(String requestId, String title, int severity) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", PROJECT);
        body.put("sourceType", "MANUAL");
        body.put("requestId", requestId);
        body.put("title", title);
        body.put("description", "人工现场运营问题，与既有来源业务事实无对应关系。");
        body.put("severity", severity);
        return body;
    }

    private static Map<String, Object> transitionBody(String id, int version, String action,
                                                      String requestId, String reason) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", PROJECT);
        body.put("id", id);
        body.put("expectedVersion", version);
        body.put("action", action);
        body.put("requestId", requestId);
        body.put("reason", reason);
        return body;
    }

    private static JsonNode transition(String token, String id, int version, String action,
                                       String requestId, String reason) throws Exception {
        return call("POST", ROUTE + "/transition", 1301, token,
                transitionBody(id, version, action, requestId, reason), null);
    }

    private static void assertActionResult(JsonNode reply, int status, int version) {
        JsonNode data = data(reply);
        assertEquals(status, data.path("status").asInt(), reply.toString());
        assertEquals(version, data.path("version").asInt(), reply.toString());
        assertFalse(data.path("id").asText().isBlank());
    }

    private static List<String> fieldValues(JsonNode rows, String field) {
        List<String> values = new ArrayList<>();
        rows.forEach(row -> values.add(row.path(field).asText()));
        return values;
    }

    static String requestId() {
        String id = "g22-" + UUID.randomUUID();
        assertTrue(id.length() <= 64);
        return id;
    }

    static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
