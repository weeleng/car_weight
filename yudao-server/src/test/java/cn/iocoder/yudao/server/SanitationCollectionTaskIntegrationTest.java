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

    @Test
    @EnabledIfEnvironmentVariable(named = "ENG002G17_FIND01_VEHICLE_BASE", matches = "[1-9][0-9]*")
    void pointResultsFollowCurrentProjectAndWasteTypeWhileOldTasksCanClose() throws Exception {
        var admin = login(13401, 1301);
        long vehicle = Long.parseLong(System.getenv("ENG002G17_FIND01_VEHICLE_BASE"));
        verifyPointResultBoundary(admin, vehicle, true);
        verifyPointResultBoundary(admin, vehicle + 1, false);

        var complete = createPointTask(admin, vehicle + 2, false);
        var point = pointIds(admin, complete).get(0);
        var recorded = ok(admin.post("/task/point-result", pointResult(complete, point, "COLLECTED")));
        assign(admin, vehicle + 2, PROJECT, "KITCHEN");
        var finished = ok(admin.post("/task/complete", input(recorded)));
        assertEquals(recorded.path("version").asInt() + 1, finished.path("version").asInt());
        assertEquals(2, view(admin, finished).path("task").path("status").asInt());
        assertEquals("OTHER", view(admin, finished).path("task").path("wasteType").asText());
    }

    private static void verifyPointResultBoundary(Session admin, long vehicle, boolean transfer) throws Exception {
        var running = createPointTask(admin, vehicle, true);
        var ids = pointIds(admin, running);
        var recorded = ok(admin.post("/task/point-result", pointResult(running, ids.get(0), "COLLECTED")));
        var corrected = ok(admin.post("/task/point-result", pointResult(recorded, ids.get(0), "NO_WASTE")));
        var before = view(admin, corrected);
        var logsBefore = logs(admin, corrected);
        assertEquals(2, before.path("points").path("list").get(0).path("result").asInt());
        assertEquals(0, before.path("points").path("list").get(1).path("result").asInt());

        assign(admin, vehicle, transfer ? 13202 : PROJECT, transfer ? "OTHER" : "KITCHEN");
        for (String id : ids) {
            var deniedResult = admin.post("/task/point-result", pointResult(corrected, id, "COLLECTED"));
            denied(deniedResult);
            assertTrue(deniedResult.path("data").isNull());
        }
        denied(admin.post("/task/complete", input(corrected)));
        assertEquals(before, view(admin, corrected));
        assertEquals(logsBefore, logs(admin, corrected));

        if (transfer) {
            var other = login(13401, 1301);
            var next = task(businessNow().plusDays(11).withHour(10), vehicle, null);
            next.put("projectId", 13202L);
            var newTask = ok(other.post("/task/create", next));
            var start = input(newTask);
            start.put("projectId", 13202L);
            var conflict = other.post("/task/start", start);
            denied(conflict);
            assertTrue(conflict.path("data").isNull());

            cancel(admin, corrected);
            var newRunning = ok(other.post("/task/start", start));
            var finish = input(newRunning);
            finish.put("projectId", 13202L);
            ok(other.post("/task/complete", finish));
        } else {
            cancel(admin, corrected);
        }
    }

    private static JsonNode createPointTask(Session admin, long vehicle, boolean secondPoint) throws Exception {
        var request = task(businessNow().plusDays(10).withHour(10), vehicle, null);
        var points = new ArrayList<Map<String, Object>>();
        points.add(Map.of("producerId", "13501", "servicePointId", "13601", "sequenceNo", 1));
        if (secondPoint) {
            points.add(Map.of("producerId", "13502", "servicePointId", "13602", "sequenceNo", 2));
        }
        request.put("points", points);
        return ok(admin.post("/task/start", input(ok(admin.post("/task/create", request)))));
    }

    private static List<String> pointIds(Session admin, JsonNode task) throws Exception {
        var ids = new ArrayList<String>();
        for (var point : view(admin, task).path("points").path("list")) {
            ids.add(point.path("id").asText());
        }
        return ids;
    }

    private static Map<String, Object> pointResult(JsonNode task, String point, String result) {
        var input = input(task);
        input.put("pointId", point);
        input.put("result", result);
        input.put("reason", "G17-FIND-01 隔离验收");
        return input;
    }

    private static void assign(Session admin, long vehicle, long project, String wasteType) throws Exception {
        assertTrue(ok(exchange(admin.tenant(), admin.token(), "/admin-api/sanitation/vehicle/assign",
                Map.of("id", vehicle, "projectId", project, "plateNumber", "G17-F01-" + vehicle,
                        "wasteType", wasteType, "expectedVersion", 1))).asBoolean());
    }

    private static void cancel(Session admin, JsonNode task) throws Exception {
        var request = input(task);
        request.put("reason", "保留历史结果并取消旧任务");
        var cancelled = ok(admin.post("/task/cancel", request));
        var detail = view(admin, cancelled).path("task");
        assertEquals(3, detail.path("status").asInt());
        assertFalse(detail.path("actualEnd").isNull());
    }

    private static JsonNode view(Session admin, JsonNode task) throws Exception {
        return ok(admin.get("/task/get?id=" + task.path("id").asText()));
    }

    private static JsonNode logs(Session admin, JsonNode task) throws Exception {
        return ok(admin.get("/task/logs?id=" + task.path("id").asText()));
    }
}
