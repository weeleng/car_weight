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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G22_HTTP_TEST", matches = "enabled")
class SanitationExceptionSecurityTest {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String ROUTE = "/sanitation/exception";
    private static final String PROJECT = "13221";
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    @Test
    void sourceAndExceptionPermissionsAreBidirectionalAndSourceSpecific() throws Exception {
        String full = login(13401, 1301);
        String queryOnly = login(13402, 1301);
        String createOnly = login(13403, 1301);
        String handleOnly = login(13404, 1301);
        String closeOnly = login(13405, 1301);
        String noSource = login(13406, 1301);
        String collection = login(13407, 1301);
        String weighingQueryOnly = login(13408, 1301);
        String weighingBoth = login(13409, 1301);
        String queryAllSources = login(13410, 1301);
        String sourcesOnly = login(13411, 1301);
        String deliveryOnly = login(13413, 1301);

        for (String source : List.of("WEIGHING", "TASK", "TASK_POINT", "DELIVERY")) {
            data(candidates(full, source));
            assertForbidden(candidates(noSource, source));
            assertForbidden(candidates(weighingQueryOnly, source));
            assertForbidden(candidates(sourcesOnly, source));
            assertForbidden(eventPage(sourcesOnly, source));
        }
        data(candidates(weighingBoth, "WEIGHING"));
        assertForbidden(candidates(weighingBoth, "DELIVERY"));
        assertForbidden(candidates(weighingBoth, "TASK"));
        data(candidates(collection, "TASK"));
        data(candidates(collection, "TASK_POINT"));
        assertForbidden(candidates(collection, "WEIGHING"));
        assertForbidden(candidates(collection, "DELIVERY"));
        assertForbidden(candidates(deliveryOnly, "DELIVERY"));
        assertForbidden(candidates(deliveryOnly, "WEIGHING"));
        for (String source : List.of("WEIGHING", "TASK", "TASK_POINT", "DELIVERY")) {
            assertForbidden(candidates(queryOnly, source));
            data(candidates(createOnly, source));
            data(candidates(handleOnly, source));
            data(candidates(closeOnly, source));
            data(candidates(queryAllSources, source));
        }
        data(eventPage(noSource, "MANUAL"));

        JsonNode candidate = findCandidate(full, "WEIGHING", "21001", "2026-11-01", "2026-11-02");
        JsonNode created = data(call("POST", ROUTE + "/create", 1301, full,
                sourceCreate(candidate, requestId(), "权限组合事件"), null));
        String eventId = created.path("id").asText();
        JsonNode before = detail(full, eventId);

        for (String account : List.of(noSource, sourcesOnly)) {
            assertForbidden(getTokenCall("GET", ROUTE + "/get", account,
                    Map.of("projectId", PROJECT, "id", eventId)));
            assertForbidden(getTokenCall("GET", ROUTE + "/logs", account,
                    Map.of("projectId", PROJECT, "id", eventId, "pageNo", 1, "pageSize", 20)));
        }
        data(getTokenCall("GET", ROUTE + "/get", queryAllSources,
                Map.of("projectId", PROJECT, "id", eventId)));
        data(getTokenCall("GET", ROUTE + "/logs", queryAllSources,
                Map.of("projectId", PROJECT, "id", eventId, "pageNo", 1, "pageSize", 20)));
        assertForbidden(getTokenCall("GET", ROUTE + "/get", weighingQueryOnly,
                Map.of("projectId", PROJECT, "id", eventId)));
        data(getTokenCall("GET", ROUTE + "/get", weighingBoth,
                Map.of("projectId", PROJECT, "id", eventId)));
        assertForbidden(getTokenCall("GET", ROUTE + "/get", collection,
                Map.of("projectId", PROJECT, "id", eventId)));

        assertForbidden(call("POST", ROUTE + "/create", 1301, noSource,
                sourceCreate(candidate, requestId(), "无权来源登记"), null));
        assertForbidden(call("POST", ROUTE + "/create", 1301, queryAllSources,
                sourceCreate(candidate, requestId(), "只读账号登记"), null));
        assertForbidden(call("POST", ROUTE + "/create", 1301, sourcesOnly,
                sourceCreate(candidate, requestId(), "无异常模块登记"), null));
        assertForbidden(call("POST", ROUTE + "/transition", 1301, queryOnly,
                transitionBody(eventId, 1, "START", requestId(), "仅查询账号处置"), null));
        assertForbidden(call("POST", ROUTE + "/transition", 1301, closeOnly,
                transitionBody(eventId, 1, "START", requestId(), "仅关闭权限不能开始"), null));
        assertEquals(before, detail(full, eventId), "denied calls must not alter event or log facts");

        JsonNode after = data(call("POST", ROUTE + "/create", 1301, noSource,
                manualCreate(requestId(), "无来源权限的人工登记"), null));
        assertEquals("0", after.path("status").asText());
        assertEquals("MANUAL", detail(noSource, after.path("id").asText()).path("sourceType").asText());

        assertActionResult(transition(full, eventId, 1, "DISMISS", requestId(), "权限测试清理"), 4, 2);
    }

    @Test
    void createHandleAndClosePermissionsAreSeparated() throws Exception {
        String creator = login(13403, 1301);
        String handler = login(13404, 1301);
        String closer = login(13405, 1301);
        String queryOnly = login(13402, 1301);
        String queryAllSources = login(13410, 1301);

        JsonNode created = data(call("POST", ROUTE + "/create", 1301, creator,
                manualCreate(requestId(), "角色分离人工事件"), null));
        String id = created.path("id").asText();
        assertForbidden(transition(creator, id, 1, "START", requestId(), "仅创建不能处理"));
        assertForbidden(create(handler, requestId()));
        assertForbidden(create(closer, requestId()));
        assertForbidden(create(queryOnly, requestId()));
        assertForbidden(create(queryAllSources, requestId()));

        assertActionResult(transition(handler, id, 1, "START", requestId(), "开始处理"), 1, 2);
        assertActionResult(transition(handler, id, 2, "NOTE", requestId(), "补充说明"), 1, 3);
        assertActionResult(transition(handler, id, 3, "RESOLVE", requestId(), "已解决"), 2, 4);
        assertForbidden(transition(handler, id, 4, "CLOSE", requestId(), "无关闭权限"));
        assertForbidden(transition(handler, id, 4, "DISMISS", requestId(), "无关闭权限"));
        assertForbidden(transition(queryOnly, id, 4, "CLOSE", requestId(), "无处理权限"));
        assertForbidden(transition(queryAllSources, id, 4, "CLOSE", requestId(), "无关闭权限"));
        assertActionResult(transition(closer, id, 4, "CLOSE", requestId(), "确认关闭"), 3, 5);

        JsonNode second = data(call("POST", ROUTE + "/create", 1301, creator,
                manualCreate(requestId(), "误报权限分离事件"), null));
        assertForbidden(transition(closer, second.path("id").asText(), 1, "START", requestId(), "仅关闭"));
        assertActionResult(transition(closer, second.path("id").asText(), 1, "DISMISS", requestId(), "误报判定"), 4, 2);
    }

    @Test
    void tenantProjectAndGuessedIdIsolationReturnNoData() throws Exception {
        String full = login(13401, 1301);
        String collectionOnly = login(13407, 1301);
        String ownOtherTenant = login(13412, 1302);

        data(candidates(collectionOnly, "TASK", PROJECT));
        assertForbidden(candidates(collectionOnly, "TASK", "13222"));
        assertForbidden(candidates(collectionOnly, "TASK", "13223"));
        assertForbidden(eventPage(collectionOnly, "TASK", "13222"));
        assertForbidden(eventPage(collectionOnly, "TASK", "13223"));
        assertForbidden(candidates(full, "TASK", "13223"));
        assertForbidden(candidates(full, "TASK", "13222"));

        data(candidatesForTenant(ownOtherTenant, 1302, "TASK", "13223"));
        assertForbidden(candidatesForTenant(ownOtherTenant, 1302, "TASK", "13221"));
        assertForbidden(candidatesForTenant(ownOtherTenant, 1302, "TASK", "13222"));

        JsonNode manual = data(call("POST", ROUTE + "/create", 1301, full,
                manualCreate(requestId(), "跨项目隔离探针"), null));
        String manualId = manual.path("id").asText();
        assertForbidden(call("POST", ROUTE + "/create", 1301, full,
                manualCreate(requestId(), "同租户无权项目", "13222"), null));
        detail(collectionOnly, manualId);

        JsonNode candidate = findCandidate(full, "WEIGHING", "21001", "2026-11-01", "2026-11-02");
        JsonNode source = data(call("POST", ROUTE + "/create", 1301, full,
                sourceCreate(candidate, requestId(), "跨来源 ID 隔离探针"), null));
        String id = source.path("id").asText();
        assertForbidden(getTokenCall("GET", ROUTE + "/get", collectionOnly,
                Map.of("projectId", PROJECT, "id", id)));
        JsonNode crossProjectGet = call("GET", ROUTE + "/get", 1301, full, null,
                Map.of("projectId", "13222", "id", id));
        assertForbidden(crossProjectGet);
        JsonNode crossTenantGet = call("GET", ROUTE + "/get", 1302, ownOtherTenant, null,
                Map.of("projectId", "13223", "id", id));
        assertNoDataError(crossTenantGet);
        JsonNode crossTenantLogs = call("GET", ROUTE + "/logs", 1302, ownOtherTenant, null,
                Map.of("projectId", "13223", "id", id, "pageNo", 1, "pageSize", 20));
        assertNoDataError(crossTenantLogs);
        JsonNode crossTransition = call("POST", ROUTE + "/transition", 1302, ownOtherTenant,
                Map.of("projectId", "13223", "id", id, "expectedVersion", 1, "action", "START",
                        "requestId", requestId(), "reason", "跨租户猜测"), null);
        assertNoDataError(crossTransition);
        assertEquals("0", detail(full, id).path("status").asText());
        assertEquals("1", detail(full, id).path("version").asText());

        assertActionResult(transition(full, id, 1, "DISMISS", requestId(), "隔离测试清理"), 4, 2);
        assertActionResult(transition(full, manualId, 1, "DISMISS", requestId(), "人工隔离清理"), 4, 2);
    }

    @Test
    void projectAndRoleRevocationImmediatelyBlockNewRequestsAndRestoreCleanly() throws Exception {
        String operator = login(13401, 1301);
        String target = login(13410, 1301);
        String handlerTarget = login(13404, 1301);
        JsonNode candidate = findCandidate(operator, "WEIGHING", "21001", "2026-11-01", "2026-11-02");
        JsonNode created = data(call("POST", ROUTE + "/create", 1301, operator,
                sourceCreate(candidate, requestId(), "撤权隔离事件"), null));
        String id = created.path("id").asText();

        data(candidates(target, "WEIGHING"));
        detail(target, id);

        long membershipVersion = activeMembershipVersion(operator, 13404);
        boolean membershipRevoked = false;
        try {
            data(call("POST", "/sanitation/project-user/revoke", 1301, operator,
                    Map.of("projectId", 13221L, "userId", 13404L, "expectedVersion", membershipVersion), null));
            membershipRevoked = true;
            assertForbidden(candidates(handlerTarget, "WEIGHING"));
            assertForbidden(detailReply(handlerTarget, id));
            assertForbidden(call("POST", ROUTE + "/transition", 1301, handlerTarget,
                    transitionBody(id, 1, "START", requestId(), "撤权后请求"), null));
        } finally {
            if (membershipRevoked) {
                data(call("POST", "/sanitation/project-user/grant", 1301, operator,
                        Map.of("projectId", 13221L, "userId", 13404L, "expectedVersion", membershipVersion,
                                "accessRole", 0), null));
            }
        }
        data(candidates(handlerTarget, "WEIGHING"));
        detail(handlerTarget, id);
        data(candidates(target, "WEIGHING"));
        detail(target, id);

        Set<Long> originalMenus = roleMenus(operator, 36510);
        assertTrue(originalMenus.contains(341090L));
        Set<Long> withoutReview = new LinkedHashSet<>(originalMenus);
        withoutReview.remove(341090L);
        boolean roleRevoked = false;
        try {
            assignMenus(operator, 36510, withoutReview);
            roleRevoked = true;
            assertForbidden(candidates(target, "WEIGHING"));
            assertForbidden(detailReply(target, id));
            assertForbidden(call("GET", ROUTE + "/logs", 1301, target, null,
                    Map.of("projectId", PROJECT, "id", id, "pageNo", 1, "pageSize", 20)));
        } finally {
            if (roleRevoked) assignMenus(operator, 36510, originalMenus);
        }
        data(candidates(target, "WEIGHING"));
        detail(target, id);

        Set<Long> withoutExceptionQuery = new LinkedHashSet<>(originalMenus);
        withoutExceptionQuery.remove(341211L);
        withoutExceptionQuery.remove(341214L);
        boolean exceptionQueryRevoked = false;
        try {
            assignMenus(operator, 36510, withoutExceptionQuery);
            exceptionQueryRevoked = true;
            assertForbidden(candidates(target, "WEIGHING"));
            assertForbidden(detailReply(target, id));
        } finally {
            if (exceptionQueryRevoked) assignMenus(operator, 36510, originalMenus);
        }
        data(candidates(target, "WEIGHING"));
        assertEquals("0", detail(target, id).path("status").asText());

        assertActionResult(transition(operator, id, 1, "DISMISS", requestId(), "撤权测试清理"), 4, 2);
    }

    private static JsonNode candidates(String token, String source) throws Exception {
        return candidates(token, source, PROJECT);
    }

    private static JsonNode candidates(String token, String source, String project) throws Exception {
        return candidatesForTenant(token, 1301, source, project);
    }

    private static JsonNode candidatesForTenant(String token, long tenant, String source,
                                                String project) throws Exception {
        return call("GET", ROUTE + "/candidates", tenant, token, null,
                candidateParams(project, source, 1, 20));
    }

    private static JsonNode eventPage(String token, String source) throws Exception {
        return eventPage(token, source, PROJECT);
    }

    private static JsonNode eventPage(String token, String source, String project) throws Exception {
        Map<String, Object> params = candidateParams(project, source, 1, 20);
        params.put("from", shanghaiToday().toString());
        params.put("to", shanghaiToday().plusDays(1).toString());
        return call("GET", ROUTE + "/page", 1301, token, null, params);
    }

    private static Map<String, Object> candidateParams(String project, String source, int pageNo, int pageSize) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("projectId", project);
        params.put("sourceType", source);
        params.put("from", "2026-11-01");
        params.put("to", "2026-11-02");
        params.put("pageNo", pageNo);
        params.put("pageSize", pageSize);
        return params;
    }

    private static JsonNode findCandidate(String token, String source, String sourceId,
                                          String from, String to) throws Exception {
        JsonNode page = data(call("GET", ROUTE + "/candidates", 1301, token, null,
                Map.of("projectId", PROJECT, "sourceType", source, "from", from, "to", to,
                        "pageNo", 1, "pageSize", 100)));
        for (JsonNode row : page.path("list")) {
            if (sourceId.equals(row.path("sourceId").asText())) return row;
        }
        throw new AssertionError("Missing candidate " + sourceId);
    }

    private static JsonNode detail(String token, String id) throws Exception {
        return data(detailReply(token, id));
    }

    private static JsonNode detailReply(String token, String id) throws Exception {
        return call("GET", ROUTE + "/get", 1301, token, null, Map.of("projectId", PROJECT, "id", id));
    }

    private static JsonNode create(String token, String requestId) throws Exception {
        return call("POST", ROUTE + "/create", 1301, token,
                manualCreate(requestId, "权限拒绝人工事件"), null);
    }

    private static JsonNode transition(String token, String id, int version, String action,
                                       String requestId, String reason) throws Exception {
        return call("POST", ROUTE + "/transition", 1301, token,
                transitionBody(id, version, action, requestId, reason), null);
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
        body.put("description", "权限隔离测试登记。");
        body.put("severity", 1);
        return body;
    }

    private static Map<String, Object> manualCreate(String requestId, String title) {
        return manualCreate(requestId, title, PROJECT);
    }

    private static Map<String, Object> manualCreate(String requestId, String title, String project) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", project);
        body.put("sourceType", "MANUAL");
        body.put("requestId", requestId);
        body.put("title", title);
        body.put("description", "人工现场运营问题。");
        body.put("severity", 1);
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

    private static long activeMembershipVersion(String operator, long userId) throws Exception {
        JsonNode page = data(call("GET", "/sanitation/project-user/page", 1301, operator, null,
                Map.of("projectId", PROJECT, "userId", userId, "pageNo", 1, "pageSize", 100)));
        for (JsonNode row : page.path("list")) {
            if (row.path("validTo").isNull() || row.path("validTo").isMissingNode()) {
                return row.path("version").asLong();
            }
        }
        throw new AssertionError("Missing active membership for user " + userId);
    }

    private static Set<Long> roleMenus(String operator, long roleId) throws Exception {
        JsonNode reply = data(call("GET", "/system/permission/list-role-menus", 1301, operator, null,
                Map.of("roleId", roleId)));
        Set<Long> result = new LinkedHashSet<>();
        reply.forEach(node -> result.add(node.asLong()));
        return result;
    }

    private static void assignMenus(String operator, long roleId, Set<Long> menus) throws Exception {
        data(call("POST", "/system/permission/assign-role-menu", 1301, operator,
                Map.of("roleId", roleId, "menuIds", menus), null));
    }

    private static LocalDate shanghaiToday() {
        return LocalDate.now(BUSINESS_ZONE);
    }

    private static String login(long user, long tenant) throws Exception {
        String password = System.getenv("ENG002G22_USER_" + user);
        assertNotNull(password, "Missing fixture password for " + user);
        return data(call("POST", "/system/auth/login", tenant, null,
                Map.of("username", "eng22lab" + user, "password", password), null))
                .path("accessToken").asText();
    }

    private static JsonNode getTokenCall(String method, String path, String token,
                                         Map<String, ?> params) throws Exception {
        return call(method, path, 1301, token, null, params);
    }

    private static JsonNode call(String method, String path, long tenant, String token, Object body,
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

    private static JsonNode data(JsonNode reply) {
        assertEquals(0, reply.path("code").asInt(), reply.toString());
        assertFalse(reply.path("data").isNull() || reply.path("data").isMissingNode(), reply.toString());
        return reply.path("data");
    }

    private static void assertForbidden(JsonNode reply) {
        assertEquals(403, reply.path("code").asInt(), reply.toString());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode(), reply.toString());
    }

    private static void assertNoDataError(JsonNode reply) {
        assertNotEquals(0, reply.path("code").asInt(), reply.toString());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode(), reply.toString());
    }

    private static void assertActionResult(JsonNode reply, int status, int version) {
        JsonNode data = data(reply);
        assertEquals(status, data.path("status").asInt(), reply.toString());
        assertEquals(version, data.path("version").asInt(), reply.toString());
    }

    private static String requestId() {
        return "g22-sec-" + UUID.randomUUID();
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
