package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G17_HTTP_TEST", matches = "enabled")
class SanitationCollectionTaskIntegrationTest {
    static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    static final long PROJECT = 13201;
    static final String ROOT = "/admin-api/sanitation/collection";

    record Session(long tenant, String token) {
        JsonNode get(String path) throws Exception {
            return exchange(tenant, token, ROOT + path, null);
        }
        JsonNode post(String path, Map<String, ?> payload) throws Exception {
            return exchange(tenant, token, ROOT + path, payload);
        }
    }

    static JsonNode exchange(long tenant, String token, String path, Object payload) throws Exception {
        int port = Integer.parseInt(Objects.requireNonNull(System.getenv("ENG002G17_HTTP_PORT")));
        assertTrue(port > 1024 && port <= 65535);
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(15)).header("tenant-id", Long.toString(tenant));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (payload == null) {
            request.GET();
        } else {
            request.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(payload)));
        }
        var response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), path);
        return JSON.readTree(response.body());
    }

    static Session login(long user, long tenant) throws Exception {
        var password = Objects.requireNonNull(System.getenv("ENG002G17_USER_" + user));
        var auth = ok(exchange(tenant, null, "/admin-api/system/auth/login",
                Map.of("username", "eng13lab" + user, "password", password)));
        return new Session(tenant, auth.path("accessToken").asText());
    }

    static JsonNode ok(JsonNode response) {
        assertEquals(0, response.path("code").asInt(-1), () -> response.path("msg").asText());
        return response.path("data");
    }

    static void denied(JsonNode response) {
        assertNotEquals(0, response.path("code").asInt(-1));
    }

    static Map<String, Object> input(JsonNode result) {
        var data = new HashMap<String, Object>();
        data.put("projectId", PROJECT);
        data.put("requestId", UUID.randomUUID().toString());
        if (result != null) {
            data.put("id", result.path("id").asText());
            data.put("expectedVersion", result.path("version").asInt());
        }
        return data;
    }

    static Map<String, Object> plan(String date) {
        var data = input(null);
        data.put("name", "隔离收运计划");
        data.put("workDate", date);
        data.put("type", "REGULAR");
        return data;
    }

    static Map<String, Object> task(ZonedDateTime start, long vehicle, String planId) {
        var data = input(null);
        data.put("vehicleId", Long.toString(vehicle));
        data.put("name", "隔离车辆任务");
        data.put("workDate", start.toLocalDate().toString());
        data.put("plannedStart", start.toOffsetDateTime().truncatedTo(ChronoUnit.MILLIS).toString());
        data.put("plannedEnd", start.plusMinutes(20).toOffsetDateTime().truncatedTo(ChronoUnit.MILLIS).toString());
        data.put("type", planId == null ? "TEMPORARY" : "REGULAR");
        if (planId != null) {
            data.put("planId", planId);
        }
        data.put("points", List.of());
        return data;
    }

    static ZonedDateTime businessNow() {
        int dayOffset = Integer.parseInt(System.getenv().getOrDefault("ENG002G17_TEST_DAY_OFFSET", "0"));
        return ZonedDateTime.now(ZoneId.of("Asia/Shanghai")).plusDays(dayOffset);
    }

    @Test
    void planTaskAndPointLifecycleUsesRealHttpAndDoesNotInventWeight() throws Exception {
        var admin = login(13401, 1301);
        var start = businessNow().plusDays(1).withHour(10);
        var plan = ok(admin.post("/plan/create", plan(start.toLocalDate().toString())));
        denied(admin.post("/plan/publish", input(plan)));
        var request = task(start, 13301, plan.path("id").asText());
        request.put("points", List.of(Map.of("producerId", "13501", "servicePointId", "13601", "sequenceNo", 1)));
        var task = ok(admin.post("/task/create", request));
        assertEquals(task, ok(admin.post("/task/create", request)));
        denied(admin.post("/task/start", input(task)));
        denied(admin.post("/task/create", task(start, 13301, null)));
        var copy = input(plan);
        copy.put("workDate", start.plusDays(1).toLocalDate().toString());
        assertNotEquals(plan.path("id"), ok(admin.post("/plan/copy", copy)).path("id"));
        var published = ok(admin.post("/plan/publish", input(plan)));
        var running = ok(admin.post("/task/start", input(task)));
        denied(admin.post("/task/complete", input(running)));
        var cancel = input(published);
        cancel.put("reason", "执行中不取消整个计划");
        denied(admin.post("/plan/cancel", cancel));
        var id = task.path("id").asText();
        var detail = ok(admin.get("/task/get?id=" + id));
        var point = input(running);
        point.put("pointId", detail.path("points").path("list").get(0).path("id").asText());
        point.put("result", "NO_WASTE");
        denied(admin.post("/task/point-result", point));
        point.put("reason", "隔离对象确认无垃圾");
        var marked = ok(admin.post("/task/point-result", point));
        var complete = ok(admin.post("/task/complete", input(marked)));
        denied(admin.post("/task/start", input(complete)));
        var ledger = ok(admin.get("/ledger/detail?id=" + id));
        assertEquals(0, ledger.path("totals").path("effectiveRecords").asInt(-1));
        assertTrue(ledger.path("totals").path("effectiveKg").isNull());
        assertEquals(2, ledger.path("points").path("list").get(0).path("result").asInt(-1));
    }
}
