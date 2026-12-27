package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "ENG002G26_HTTP_TEST", matches = "enabled")
class SanitationGeofenceIntegrationTest {
    static final long TENANT = 2601L;
    static final long PROJECT = 26101L;
    static final long VEHICLE = 26501L;
    static final long PRODUCER = 26301L;
    static final long SERVICE_POINT = 26401L;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void createReviseDisableEnableQueryAndRealVerificationAreAppendOnly() throws Exception {
        String token = login(26001, TENANT);
        String code = uniqueCode();
        String requestId = UUID.randomUUID().toString();
        JsonNode made = ok(exchange(TENANT, token, "/sanitation/geofence/create", createBody(code, requestId)));
        long id = made.path("geofenceId").asLong();
        long versionId1 = made.path("versionId").asLong();
        assertEquals(1, made.path("version").asInt());
        assertEquals("ENABLED", made.path("areaStatus").asText());

        JsonNode page = ok(exchange(TENANT, token, "/sanitation/geofence/page?projectId=26101&pageNo=1&pageSize=20&name=" + code, null));
        assertEquals(1, page.path("total").asInt());
        assertEquals("G26-" + code, page.path("list").get(0).path("latestVersion").path("areaName").asText());
        assertEquals(5, page.path("list").get(0).path("latestVersion").path("polygon").size());
        assertTrue(page.path("list").get(0).path("latestVersion").path("polygon").get(0).get(0).isTextual());

        JsonNode get = ok(exchange(TENANT, token, "/sanitation/geofence/get?projectId=26101&geofenceId=" + id, null));
        assertEquals(code, get.path("code").asText());
        assertEquals("SERVICE_AREA", get.path("areaType").asText());

        var reviseRequest = UUID.randomUUID().toString();
        JsonNode revised = ok(exchange(TENANT, token, "/sanitation/geofence/revise",
                reviseBody(id, 1, reviseRequest, "G26 服务区修订", "100.012")));
        assertEquals(2, revised.path("version").asInt());
        long versionId2 = revised.path("versionId").asLong();
        JsonNode disabled = ok(exchange(TENANT, token, "/sanitation/geofence/disable",
                statusBody(id, 2, UUID.randomUUID().toString(), "G26 停用", "G26 停用")));
        assertEquals(3, disabled.path("version").asInt());
        assertEquals("DISABLED", disabled.path("areaStatus").asText());
        JsonNode enabled = ok(exchange(TENANT, token, "/sanitation/geofence/enable",
                statusBody(id, 3, UUID.randomUUID().toString(), "G26 启用", "G26 启用")));
        assertEquals(4, enabled.path("version").asInt());
        assertEquals("ENABLED", enabled.path("areaStatus").asText());

        JsonNode history = ok(exchange(TENANT, token,
                "/sanitation/geofence/history?projectId=26101&geofenceId=" + id + "&pageNo=1&pageSize=10", null));
        assertEquals(4, history.path("total").asInt());
        assertEquals(List.of(4, 3, 2, 1), history.path("list").findValuesAsText("version").stream().map(Integer::parseInt).toList());
        assertEquals("REVISE", history.path("list").get(2).path("actionType").asText());
        assertEquals(4, queryLong("SELECT COUNT(*) FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id));
        assertEquals(versionId1, queryLong("SELECT id FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id + " AND version=1"));
        assertEquals(versionId2, queryLong("SELECT id FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id + " AND version=2"));

        JsonNode latest = ok(exchange(TENANT, token, "/sanitation/geofence/verify/latest",
                verifyLatest(id, 4, VEHICLE)));
        assertEquals("LATEST", latest.path("mode").asText());
        assertEquals("NOMINAL_POINT_RELATION", latest.path("interpretation").asText());
        assertEquals("INSIDE", latest.path("items").get(0).path("result").asText());
        assertEquals("FRESH", latest.path("items").get(0).path("source").path("positionState").asText());
        JsonNode location = ok(exchange(TENANT, token, "/sanitation/geofence/verify/location",
                verifyLocation(id, 4, "PRODUCER", PRODUCER, null)));
        assertEquals("INSIDE", location.path("items").get(0).path("result").asText());
        assertEquals("LOCATION", location.path("mode").asText());
        JsonNode point = ok(exchange(TENANT, token, "/sanitation/geofence/verify/location",
                verifyLocation(id, 4, "SERVICE_POINT", PRODUCER, SERVICE_POINT)));
        assertEquals("INSIDE", point.path("items").get(0).path("result").asText());

        Instant effective = Instant.parse(enabled.path("effectiveFrom").asText());
        JsonNode historyVerify = ok(exchange(TENANT, token, "/sanitation/geofence/verify/history",
                verifyHistory(id, 4, effective.minusSeconds(120).toString(), effective.toString(), null, 100)));
        assertEquals("HISTORY", historyVerify.path("mode").asText());
        assertTrue(historyVerify.path("items").isArray());
        assertEquals(historyVerify.path("items").size(), historyVerify.path("summary").path("total").asInt());
    }

    @Test
    void replayConflictAndMalformedRequestsNeverAddRows() throws Exception {
        String token = login(26001, TENANT);
        String code = uniqueCode();
        String requestId = UUID.randomUUID().toString();
        Map<String, Object> body = createBody(code, requestId);
        JsonNode first = ok(exchange(TENANT, token, "/sanitation/geofence/create", body));
        long id = first.path("geofenceId").asLong();
        long before = queryLong("SELECT COUNT(*) FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id);
        JsonNode replay = ok(exchange(TENANT, token, "/sanitation/geofence/create", body));
        assertEquals(first.path("versionId").asText(), replay.path("versionId").asText());
        assertEquals(before, queryLong("SELECT COUNT(*) FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id));
        Map<String, Object> wrongAction = reviseBody(id, 1, requestId, "wrong action", "100.011");
        denied(exchange(TENANT, token, "/sanitation/geofence/revise", wrongAction));
        assertEquals(before, queryLong("SELECT COUNT(*) FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id));

        Map<String, Object> malformed = new LinkedHashMap<>(createBody(uniqueCode(), UUID.randomUUID().toString()));
        malformed.put("unknown", 1);
        denied(exchange(TENANT, token, "/sanitation/geofence/create", malformed));
        assertNotEquals(0, exchange(TENANT, token, "/sanitation/geofence/create", malformed).path("code").asInt());
        denied(exchange(TENANT, token, "/sanitation/geofence/get?projectId=26101&geofenceId=99999999", null));
    }

    static JsonNode createArea(long tenant, String token, String code) throws Exception {
        return ok(exchange(tenant, token, "/sanitation/geofence/create", createBody(code, UUID.randomUUID().toString())));
    }

    static String uniqueCode() { return "G26IT" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(); }

    static Map<String, Object> createBody(String code, String requestId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", "26101"); body.put("code", code); body.put("areaType", "SERVICE_AREA");
        body.put("expectedVersion", 0); body.put("requestId", requestId); body.put("reason", "G26 创建");
        Map<String, Object> shape = shape(); shape.put("name", "G26-" + code);
        body.put("shape", shape); return body;
    }

    static Map<String, Object> reviseBody(long id, int expected, String requestId, String name, String east) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", "26101"); body.put("geofenceId", Long.toString(id));
        body.put("expectedVersion", expected); body.put("requestId", requestId); body.put("reason", "G26 修改");
        Map<String, Object> shape = shape(); shape.put("name", name);
        shape.put("vertices", vertices(east)); body.put("shape", shape); return body;
    }

    static Map<String, Object> statusBody(long id, int expected, String requestId, String action, String reason) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", "26101"); body.put("geofenceId", Long.toString(id));
        body.put("expectedVersion", expected); body.put("requestId", requestId); body.put("reason", reason);
        return body;
    }

    static Map<String, Object> verifyLatest(long id, int version, long vehicle) {
        return Map.of("projectId", "26101", "geofenceId", Long.toString(id), "version", version,
                "vehicleId", Long.toString(vehicle));
    }

    static Map<String, Object> verifyLocation(long id, int version, String type, long producer, Long point) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", "26101"); body.put("geofenceId", Long.toString(id)); body.put("version", version);
        body.put("type", type); body.put("producerId", Long.toString(producer)); body.put("servicePointId", point == null ? null : Long.toString(point));
        return body;
    }

    static Map<String, Object> verifyHistory(long id, int version, String from, String to, String cursor, int limit) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", "26101"); body.put("geofenceId", Long.toString(id)); body.put("version", version);
        body.put("vehicleId", "26501"); body.put("from", from); body.put("to", to);
        if (cursor != null) body.put("cursor", cursor); body.put("limit", limit); return body;
    }

    static Map<String, Object> shape() {
        Map<String, Object> shape = new LinkedHashMap<>();
        shape.put("name", "G26 服务区"); shape.put("coordinateSystem", "WGS84"); shape.put("vertices", vertices("100.010"));
        shape.put("sourceProvider", "FIELD_SURVEY"); shape.put("sourceReference", "G26 项目资料"); return shape;
    }

    static List<List<String>> vertices(String east) {
        return List.of(List.of("100.0000000", "20.0000000"), List.of(east, "20.0000000"),
                List.of(east, "20.0100000"), List.of("100.0000000", "20.0100000"));
    }

    static String login(long user, long tenant) throws Exception {
        JsonNode reply = exchange(tenant, null, "/system/auth/login", Map.of("username", "g26u" + user,
                "password", requiredEnv("ENG002G26_USER_" + user)));
        return ok(reply).path("accessToken").asText();
    }

    static JsonNode exchange(long tenant, String token, String path, Object body) throws Exception {
        int port = Integer.parseInt(requiredEnv("ENG002G26_HTTP_PORT"));
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/admin-api" + path))
                .timeout(Duration.ofSeconds(45)).header("tenant-id", Long.toString(tenant));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        else builder.GET();
        var response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), path + " -> " + response.body());
        return JSON.readTree(response.body());
    }

    static JsonNode ok(JsonNode reply) {
        assertEquals(0, reply.path("code").asInt(-1), reply::toString);
        return reply.path("data");
    }

    static void denied(JsonNode reply) {
        assertNotEquals(0, reply.path("code").asInt(-1), reply::toString);
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode(), reply::toString);
    }

    static long queryLong(String sql) throws Exception {
        try (Connection connection = database(); PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            return result.getLong(1);
        }
    }

    static Connection database() throws Exception {
        return DriverManager.getConnection(requiredEnv("ENG002G26_DB_URL"),
                requiredEnv("ENG002G26_DB_USER"), requiredEnv("ENG002G26_DB_PASSWORD"));
    }

    static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Missing isolated env " + name);
        return value;
    }
}
