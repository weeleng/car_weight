package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G24_HTTP_TEST", matches = "enabled")
class SanitationCollectionTemplateIntegrationTest {
    static final HttpClient HTTP = HttpClient.newHttpClient();
    static final ObjectMapper JSON = new ObjectMapper();
    static final long TENANT = 2401;
    static final long PROJECT = 24203;
    static final long ADMIN = 24001;
    static final String ROOT = "/admin-api/sanitation/collection";
    static final String WORK_DATE = "2031-02-03";

    record Session(String token) {
        JsonNode get(String path) throws Exception { return exchange(TENANT, token, ROOT + path, null); }
        JsonNode post(String path, Object body) throws Exception { return exchange(TENANT, token, ROOT + path, body); }
    }

    @BeforeEach
    void cleanAutoProject() throws Exception {
        cleanProject();
    }

    static void cleanProject() throws Exception {
        try (Connection c = database()) {
            for (String table : List.of("sanitation_collection_generation",
                    "sanitation_collection_task_log", "sanitation_collection_task_point",
                    "sanitation_collection_task_weighing", "sanitation_collection_task",
                    "sanitation_collection_plan", "sanitation_collection_schedule_version",
                    "sanitation_collection_schedule", "sanitation_collection_route_point",
                    "sanitation_collection_route_version", "sanitation_collection_route")) {
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM " + table + " WHERE tenant_id=? AND project_id=?")) {
                    ps.setLong(1, TENANT);
                    ps.setLong(2, PROJECT);
                    ps.executeUpdate();
                }
            }
        }
    }

    @Test
    void routeAndScheduleVersionsRemainImmutableAndBindExplicitOldRouteVersion() throws Exception {
        Session admin = login(ADMIN, TENANT);
        var route = ok(admin.post("/route/create", routeCommand("G24 自动线路",
                List.of(point("24341", "24441", 1), point("24342", null, 2)), null)));
        assertEquals(1, route.path("version").asInt());
        var detailV1 = ok(admin.get("/route/get?projectId=" + PROJECT + "&id=" + route.path("id").asText()));
        assertEquals("G24 自动线路", detailV1.path("name").asText());
        assertEquals(2, detailV1.path("points").size());
        assertEquals("G24 测试主体1", detailV1.path("points").get(0).path("producerName").asText());
        assertEquals("G24 测试点位1", detailV1.path("points").get(0).path("pointName").asText());
        assertEquals("G24 测试主体2", detailV1.path("points").get(1).path("producerName").asText());

        deny(admin.post("/route/create", routeCommand("空对象", List.of(), null)));
        deny(admin.post("/route/create", routeCommand("缺口顺序",
                List.of(point("24341", "24441", 1), point("24342", null, 3)), null)));
        deny(admin.post("/route/create", routeCommand("重复对象",
                List.of(point("24341", "24441", 1), point("24341", "24441", 2)), null)));
        deny(admin.post("/route/create", routeCommand("整主体与子点混选",
                List.of(point("24341", null, 1), point("24341", "24441", 2)), null)));
        deny(admin.post("/route/create", routeCommand("禁用对象",
                List.of(point("24344", null, 1)), null)));
        List<Map<String, Object>> tooMany = new ArrayList<>();
        for (int i = 0; i < 101; i++) tooMany.add(point("24341", null, i + 1));
        deny(admin.post("/route/create", routeCommand("超过一百对象", tooMany, null)));
        assertEquals(1, count("sanitation_collection_route_version", "route_id=" + route.path("id").asText()));

        Map<String, Object> update = routeCommand("G24 自动线路 v2",
                List.of(point("24341", "24441", 1), point("24342", null, 2), point("24343", null, 3)),
                route.path("id").asText());
        update.put("expectedVersion", 1);
        var routeV2 = ok(admin.post("/route/update", update));
        assertEquals(2, routeV2.path("version").asInt());
        var oldDetail = ok(admin.get("/route/get?projectId=" + PROJECT + "&id=" + route.path("id").asText()
                + "&versionId=" + route.path("versionId").asText()));
        assertEquals("G24 自动线路", oldDetail.path("name").asText());
        assertEquals(2, oldDetail.path("points").size());
        var newDetail = ok(admin.get("/route/get?projectId=" + PROJECT + "&id=" + route.path("id").asText()));
        assertEquals("G24 自动线路 v2", newDetail.path("name").asText());
        assertEquals(3, newDetail.path("points").size());

        var schedule = ok(admin.post("/schedule/create", scheduleCommand("G24 旧线路班次", route,
                route.path("versionId").asText(), 24141, "10:00", "11:00", 127)));
        assertEquals(1, schedule.path("version").asInt());
        var scheduleDetail = ok(admin.get("/schedule/get?projectId=" + PROJECT + "&id=" + schedule.path("id").asText()));
        assertEquals(route.path("versionId").asText(), scheduleDetail.path("routeVersionId").asText());
        assertEquals("G24 自动线路", scheduleDetail.path("routeName").asText());

        Map<String, Object> disable = enabledCommand(schedule.path("id").asText(), 1, 0, "停用班次");
        var disabled = ok(admin.post("/schedule/set-enabled", disable));
        assertEquals(2, disabled.path("version").asInt());
        assertEquals(0, disabled.path("enabled").asInt());
        var disabledDetail = ok(admin.get("/schedule/get?projectId=" + PROJECT + "&id=" + schedule.path("id").asText()));
        assertEquals(0, disabledDetail.path("currentEnabled").asInt());
        assertEquals(route.path("versionId").asText(), disabledDetail.path("routeVersionId").asText());
        var versions = ok(admin.get("/schedule/versions?projectId=" + PROJECT + "&id=" + schedule.path("id").asText()
                + "&pageNo=1&pageSize=20"));
        assertEquals(2, versions.path("total").asInt());
        assertEquals(2, versions.path("list").get(0).path("version").asInt());
        assertEquals(1, versions.path("list").get(1).path("version").asInt());

        var enabled = ok(admin.post("/schedule/set-enabled",
                enabledCommand(schedule.path("id").asText(), 2, 1, "恢复班次")));
        assertEquals(3, enabled.path("version").asInt());
        assertEquals(1, enabled.path("enabled").asInt());
        deny(admin.post("/schedule/set-enabled",
                enabledCommand(schedule.path("id").asText(), 3, 1, "重复状态")));
        deny(admin.post("/schedule/create", scheduleCommand("类别不符", route,
                route.path("versionId").asText(), 24151, "12:00", "13:00", 127)));
        assertEquals(1, count("sanitation_collection_schedule", "id=" + schedule.path("id").asText()));
        assertEquals(3, count("sanitation_collection_schedule_version", "schedule_id=" + schedule.path("id").asText()));
    }


    @Test
    void disabledRouteKeepsHistoryButEnableRevalidatesAndRefreshesPointSnapshots() throws Exception {
        Session admin = login(ADMIN, TENANT);
        var route = ok(admin.post("/route/create", routeCommand("G24 停用线路",
                List.of(point("24341", "24441", 1), point("24342", null, 2)), null)));
        var schedule = ok(admin.post("/schedule/create",
                scheduleCommand("G24 停用线路班次", route, route.path("versionId").asText(),
                        24143, "08:00", "09:00", 127)));
        try {
            try (Connection c = database(); PreparedStatement ps = c.prepareStatement(
                    "UPDATE sanitation_service_point SET status=1 WHERE id=24441")) { ps.executeUpdate(); }
            var disabled = ok(admin.post("/route/set-enabled",
                    enabledCommand(route.path("id").asText(), 1, 0, "停用并保留历史快照")));
            assertEquals(2, disabled.path("version").asInt());
            assertEquals(0, disabled.path("enabled").asInt());
            Map<String, Object> update = routeCommand("停用期间改版",
                    List.of(point("24341", "24441", 1)), route.path("id").asText());
            update.put("expectedVersion", 2);
            deny(admin.post("/route/update", update));
            deny(admin.post("/schedule/create", scheduleCommand("停用线路新班次", route,
                    route.path("versionId").asText(), 24144, "09:00", "10:00", 127)));
            Map<String, Object> enable = enabledCommand(route.path("id").asText(), 2, 1, "点位恢复前启用");
            deny(admin.post("/route/set-enabled", enable));
            try (Connection c = database(); PreparedStatement ps = c.prepareStatement(
                    "UPDATE sanitation_service_point SET status=0, point_name='G24 点位刷新名称' WHERE id=24441")) { ps.executeUpdate(); }
            var enabled = ok(admin.post("/route/set-enabled",
                    enabledCommand(route.path("id").asText(), 2, 1, "点位恢复后启用并刷新快照")));
            assertEquals(3, enabled.path("version").asInt());
            var current = ok(admin.get("/route/get?projectId=" + PROJECT + "&id=" + route.path("id").asText()));
            assertEquals("G24 点位刷新名称", current.path("points").get(0).path("pointName").asText());
            var old = ok(admin.get("/route/get?projectId=" + PROJECT + "&id=" + route.path("id").asText()
                    + "&versionId=" + route.path("versionId").asText()));
            assertEquals("G24 测试点位1", old.path("points").get(0).path("pointName").asText());
            var scheduleDetail = ok(admin.get("/schedule/get?projectId=" + PROJECT + "&id=" + schedule.path("id").asText()));
            assertEquals(route.path("versionId").asText(), scheduleDetail.path("routeVersionId").asText());
        } finally {
            try (Connection c = database(); PreparedStatement ps = c.prepareStatement(
                    "UPDATE sanitation_service_point SET status=0, point_name='G24 测试点位1' WHERE id=24441")) { ps.executeUpdate(); }
        }
    }

    @Test
    void previewGenerateReplayOccupancyAndG17LifecycleAreAtomic() throws Exception {
        Session admin = login(ADMIN, TENANT);
        var route = ok(admin.post("/route/create", routeCommand("G24 生成线路",
                List.of(point("24341", "24441", 1), point("24342", null, 2)), null)));
        var schedule1 = ok(admin.post("/schedule/create",
                scheduleCommand("G24 班次一", route, route.path("versionId").asText(), 24141, "10:00", "11:00", 127)));
        var schedule2 = ok(admin.post("/schedule/create",
                scheduleCommand("G24 班次二", route, route.path("versionId").asText(), 24142, "11:00", "12:00", 127)));

        Map<String, Long> beforePreview = counts();
        var preview = ok(admin.get("/generation/preview?projectId=" + PROJECT + "&workDate=" + WORK_DATE
                + "&pageNo=1&pageSize=50"));
        assertEquals(2, preview.path("total").asInt());
        assertEquals("READY", preview.path("list").get(0).path("status").asText());
        assertEquals("READY", preview.path("list").get(1).path("status").asText());
        assertTrue(preview.path("list").get(0).path("plannedStart").asText().endsWith("Z"));
        assertEquals(WORK_DATE, preview.path("list").get(0).path("workDate").asText());
        assertEquals(beforePreview, counts(), "preview must not write");

        List<Map<String, Object>> selections = new ArrayList<>();
        selections.add(selection(schedule2, route.path("versionId").asText()));
        selections.add(selection(schedule1, route.path("versionId").asText()));
        Map<String, Object> generate = generateCommand("G24 原子生成计划", selections);
        var created = ok(admin.post("/generation/generate", generate));
        long planId = created.path("id").asLong();
        assertEquals(1, created.path("version").asInt());
        assertTrue(created.path("relatedId").isNull());
        Map<String, Long> afterGenerate = counts();
        assertEquals(1, afterGenerate.get("plan") - beforePreview.get("plan"));
        assertEquals(2, afterGenerate.get("task") - beforePreview.get("task"));
        assertEquals(4, afterGenerate.get("taskPoint") - beforePreview.get("taskPoint"));
        assertEquals(2, afterGenerate.get("generation") - beforePreview.get("generation"));
        assertEquals(1, afterGenerate.get("taskLog") - beforePreview.get("taskLog"));
        assertEquals(beforePreview.get("weighing"), afterGenerate.get("weighing"));
        assertEquals(beforePreview.get("billingBill"), afterGenerate.get("billingBill"));

        assertEquals(created, ok(admin.post("/generation/generate", generate)));
        assertEquals(afterGenerate, counts(), "same request replay must not add facts");
        Map<String, Object> changed = new HashMap<>(generate);
        changed.put("planName", "G24 不同内容");
        deny(admin.post("/generation/generate", changed));
        assertEquals(afterGenerate, counts());
        Map<String, Object> another = generateCommand("G24 重复日期", List.of(selection(schedule1, route.path("versionId").asText())));
        deny(admin.post("/generation/generate", another));
        assertEquals(afterGenerate, counts());

        var plan = ok(admin.get("/plan/get?id=" + planId));
        assertEquals("G24 原子生成计划", plan.path("name").asText());
        assertEquals(0, plan.path("status").asInt());
        assertEquals(1, plan.path("version").asInt());
        var generationPage = ok(admin.get("/generation/page?projectId=" + PROJECT + "&planId=" + planId));
        assertEquals(2, generationPage.path("total").asInt());
        assertEquals(2, generationPage.path("list").size());
        assertEquals(WORK_DATE, generationPage.path("list").get(0).path("workDate").asText());
        assertTrue(generationPage.path("list").get(0).path("generatedAt").asText().endsWith("Z"));
        long task1 = generationPage.path("list").get(0).path("taskId").asLong();
        long task2 = generationPage.path("list").get(1).path("taskId").asLong();
        assertEquals("G24-TV42", jdbcString("SELECT planned_plate_snapshot FROM sanitation_collection_task WHERE id=" + task1));
        assertEquals("G24-TV41", jdbcString("SELECT planned_plate_snapshot FROM sanitation_collection_task WHERE id=" + task2));
        assertEquals("2031-02-03 02:00:00", jdbcString(
                "SELECT DATE_FORMAT(planned_start,'%Y-%m-%d %H:%i:%s') FROM sanitation_collection_task WHERE id=" + task2));
        assertEquals(2, count("sanitation_collection_task_point", "task_id=" + task1));
        assertEquals(2, count("sanitation_collection_task_point", "task_id=" + task2));

        var previewed = ok(admin.get("/generation/preview?projectId=" + PROJECT + "&workDate=" + WORK_DATE
                + "&pageNo=1&pageSize=50"));
        assertTrue(previewed.path("list").findValuesAsText("status").stream().allMatch("GENERATED"::equals));
        assertFalse(previewed.path("list").get(0).path("generationId").isNull());

        Map<String, Object> updateSchedule = scheduleCommand("G24 班次一改版", route,
                route.path("versionId").asText(), 24141, "13:00", "14:00", 127);
        updateSchedule.put("id", schedule1.path("id").asText());
        updateSchedule.put("expectedVersion", 1);
        var scheduleV2 = ok(admin.post("/schedule/update", updateSchedule));
        var afterUpdatePreview = ok(admin.get("/generation/preview?projectId=" + PROJECT + "&workDate=" + WORK_DATE
                + "&pageNo=1&pageSize=50"));
        JsonNode generatedRow = null;
        for (JsonNode row : afterUpdatePreview.path("list")) {
            if (schedule1.path("id").asText().equals(row.path("scheduleId").asText())) generatedRow = row;
        }
        assertNotNull(generatedRow);
        assertEquals("GENERATED", generatedRow.path("status").asText());
        Map<String, Object> staleVersionGenerate = generateCommand("G24 新版本同日", List.of(
                Map.of("scheduleId", schedule1.path("id").asText(),
                        "scheduleVersionId", scheduleV2.path("versionId").asText(),
                        "routeVersionId", route.path("versionId").asText())));
        deny(admin.post("/generation/generate", staleVersionGenerate));

        // G17 lifecycle remains available and does not alter immutable generation source.
        Map<String, Object> publish = action(planId, 1, "发布 G24 生成计划");
        assertEquals(2, ok(admin.post("/plan/publish", publish)).path("version").asInt());
        Map<String, Object> startTask1 = action(task1, 1, "启动生成任务");
        assertEquals(2, ok(admin.post("/task/start", startTask1)).path("version").asInt());
        var taskDetail = ok(admin.get("/task/get?id=" + task1 + "&pageNo=1&pageSize=20"));
        int expected = 2;
        for (JsonNode pointNode : taskDetail.path("points").path("list")) {
            Map<String, Object> result = action(task1, expected, null);
            result.put("pointId", pointNode.path("id").asText());
            result.put("result", "COLLECTED");
            assertEquals(++expected, ok(admin.post("/task/point-result", result)).path("version").asInt());
        }
        Map<String, Object> finish = action(task1, expected, null);
        assertEquals(++expected, ok(admin.post("/task/complete", finish)).path("version").asInt());
        var sourceAfterLifecycle = ok(admin.get("/generation/page?projectId=" + PROJECT + "&taskId=" + task1));
        assertEquals(1, sourceAfterLifecycle.path("total").asInt());
        assertEquals(created.path("id").asText(), sourceAfterLifecycle.path("list").get(0).path("planId").asText());
        assertEquals(beforePreview.get("weighing"), countAll("sanitation_weighing_record"));
        assertEquals(beforePreview.get("billingBill"), countAll("sanitation_billing_bill"));

        Map<String, Object> cancel = action(planId, 2, "取消已生成草稿计划");
        assertEquals(3, ok(admin.post("/plan/cancel", cancel)).path("version").asInt());
        assertEquals(2, count("sanitation_collection_generation", "plan_id=" + planId));
        Map<String, Object> afterCancel = generateCommand("G24 取消后仍占位", List.of(selection(schedule2, route.path("versionId").asText())));
        deny(admin.post("/generation/generate", afterCancel));
    }

    @Test
    void overlapAndInvalidBatchRollbackWithoutPartialWrites() throws Exception {
        Session admin = login(ADMIN, TENANT);
        var route = ok(admin.post("/route/create", routeCommand("G24 冲突线路",
                List.of(point("24341", "24441", 1)), null)));
        var a = ok(admin.post("/schedule/create",
                scheduleCommand("G24 冲突甲", route, route.path("versionId").asText(), 24143, "09:00", "10:00", 127)));
        var b = ok(admin.post("/schedule/create",
                scheduleCommand("G24 冲突乙", route, route.path("versionId").asText(), 24143, "09:30", "10:30", 127)));
        var before = counts();
        deny(admin.post("/generation/generate",
                generateCommand("G24 同批冲突", List.of(selection(a, route.path("versionId").asText()), selection(b, route.path("versionId").asText())))));
        assertEquals(before, counts());

        Map<String, Object> manual = temporaryTask(24143, "G24 手工冲突任务");
        var manualTask = ok(admin.post("/task/create", manual));
        Map<String, Long> afterManual = counts();
        deny(admin.post("/generation/generate", generateCommand("G24 与手工任务冲突", List.of(selection(a, route.path("versionId").asText())))));
        assertEquals(afterManual, counts());
        Map<String, Object> cancelManual = action(manualTask.path("id").asLong(), 1, "取消手工任务释放时间");
        ok(admin.post("/task/cancel", cancelManual));
        var made = ok(admin.post("/generation/generate", generateCommand("G24 取消后生成", List.of(selection(a, route.path("versionId").asText())))));
        assertEquals(1, count("sanitation_collection_generation", "plan_id=" + made.path("id").asLong()));
        deny(admin.post("/generation/generate", generateCommand("G24 单行跨日重复", List.of(selection(a, route.path("versionId").asText())))));
    }

    @Test
    void hundredScheduleThousandPointBatchAndBoundsUseRealSqlAndTransaction() throws Exception {
        Session admin = login(ADMIN, TENANT);
        List<Map<String, Object>> points = new ArrayList<>();
        for (int i = 0; i < 10; i++) points.add(point(Integer.toString(24350 + i), null, i + 1));
        var route = ok(admin.post("/route/create", routeCommand("G24 规模线路", points, null)));
        long routeId = route.path("id").asLong();
        long routeVersionId = route.path("versionId").asLong();
        // 101 distinct schedules, 10 vehicles and disjoint five-minute windows.
        try (Connection c = database()) {
            c.setAutoCommit(false);
            try {
                for (int i = 0; i < 101; i++) {
                    long scheduleId = 310001L + i;
                    long versionId = 320001L + i;
                    long vehicleId = 24141L + (i % 10);
                    int slot = i / 10;
                    try (PreparedStatement root = c.prepareStatement(
                            "INSERT INTO sanitation_collection_schedule (id,tenant_id,project_id,current_version,enabled) VALUES (?,?,?,1,1)")) {
                        root.setLong(1, scheduleId); root.setLong(2, TENANT); root.setLong(3, PROJECT); root.executeUpdate();
                    }
                    try (PreparedStatement version = c.prepareStatement("INSERT INTO sanitation_collection_schedule_version "
                            + "(id,tenant_id,project_id,schedule_id,version,enabled,request_id,request_sha256,actor_user_id,acted_at,"
                            + "schedule_name,route_id,route_version_id,vehicle_id,week_mask,valid_from,valid_to,start_minute,end_minute,end_day_offset) "
                            + "VALUES (?,?,?,?,1,1,?,?,24001,UTC_TIMESTAMP(3),?,?,?,?,127,'2030-01-01','2032-12-31',?,?,0)")) {
                        version.setLong(1, versionId); version.setLong(2, TENANT); version.setLong(3, PROJECT); version.setLong(4, scheduleId);
                        version.setString(5, String.format("24000000-0000-4000-8000-%012d", i + 1)); version.setString(6, "a".repeat(64));
                        version.setString(7, String.format("G24 规模班次%03d", i + 1)); version.setLong(8, routeId);
                        version.setLong(9, routeVersionId); version.setLong(10, vehicleId);
                        version.setInt(11, slot * 5); version.setInt(12, slot * 5 + 5); version.executeUpdate();
                    }
                }
                c.commit();
            } catch (Exception failure) {
                c.rollback(); throw failure;
            } finally { c.setAutoCommit(true); }
        }
        var preview1 = ok(admin.get("/generation/preview?projectId=" + PROJECT + "&workDate=" + WORK_DATE
                + "&pageNo=1&pageSize=50"));
        assertEquals(101, preview1.path("total").asInt());
        assertEquals(50, preview1.path("list").size());
        assertTrue(preview1.path("list").findValuesAsText("status").stream().allMatch("READY"::equals));
        var preview2 = ok(admin.get("/generation/preview?projectId=" + PROJECT + "&workDate=" + WORK_DATE
                + "&pageNo=2&pageSize=50"));
        assertEquals(50, preview2.path("list").size());

        List<Map<String, Object>> all101 = new ArrayList<>();
        for (int i = 0; i < 101; i++) {
            all101.add(Map.of("scheduleId", Long.toString(310001L + i), "scheduleVersionId",
                    Long.toString(320001L + i), "routeVersionId", Long.toString(routeVersionId)));
        }
        Map<String, Long> before = counts();
        deny(admin.post("/generation/generate", generateCommand("G24 超上百班次", all101)));
        assertEquals(before, counts());

        List<Map<String, Object>> first100 = new ArrayList<>(all101.subList(0, 100));
        var made = ok(admin.post("/generation/generate", generateCommand("G24 百班次千对象", first100)));
        long planId = made.path("id").asLong();
        assertEquals(1, count("sanitation_collection_plan", "id=" + planId));
        assertEquals(100, count("sanitation_collection_task", "plan_id=" + planId));
        assertEquals(1000, count("sanitation_collection_task_point", "task_id IN (SELECT id FROM sanitation_collection_task WHERE plan_id=" + planId + ")"));
        assertEquals(100, count("sanitation_collection_generation", "plan_id=" + planId));
        assertEquals(1, count("sanitation_collection_task_log", "action_code='PLAN_GENERATE' AND target_id=" + planId));
        assertEquals(101, count("sanitation_collection_schedule", "project_id=" + PROJECT));
    }

    static Session login(long user, long tenant) throws Exception {
        String password = requiredEnv("ENG002G24_USER_" + user);
        JsonNode reply = exchange(tenant, null, "/admin-api/system/auth/login",
                Map.of("username", "eng24u" + user, "password", password));
        return new Session(ok(reply).path("accessToken").asText());
    }

    static JsonNode exchange(long tenant, String token, String path, Object body) throws Exception {
        int port = Integer.parseInt(requiredEnv("ENG002G24_HTTP_PORT"));
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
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
        assertEquals(0, reply.path("code").asInt(-1), () -> reply.toString());
        return reply.path("data");
    }
    static void deny(JsonNode reply) {
        assertNotEquals(0, reply.path("code").asInt(-1), () -> reply.toString());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode());
    }

    static Map<String, Object> point(String producer, String source, int sequence) {
        Map<String, Object> point = new LinkedHashMap<>();
        point.put("producerId", producer);
        if (source != null) point.put("servicePointId", source);
        point.put("sequenceNo", sequence);
        return point;
    }
    static Map<String, Object> routeCommand(String name, List<Map<String, Object>> points, String id) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", Long.toString(PROJECT));
        body.put("requestId", UUID.randomUUID().toString());
        if (id != null) body.put("id", id);
        body.put("name", name); body.put("wasteType", "OTHER"); body.put("remark", "自动集成测试");
        body.put("reason", id == null ? "创建线路" : "更新线路");
        body.put("points", points);
        return body;
    }
    static Map<String, Object> scheduleCommand(String name, JsonNode route, String routeVersionId,
                                               long vehicleId, String start, String end, int weekMask) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", Long.toString(PROJECT));
        body.put("requestId", UUID.randomUUID().toString());
        body.put("name", name); body.put("routeId", route.path("id").asText());
        body.put("routeVersionId", routeVersionId); body.put("vehicleId", Long.toString(vehicleId));
        body.put("weekMask", weekMask); body.put("validFrom", "2030-01-01"); body.put("validTo", "2032-12-31");
        body.put("startTime", start); body.put("endTime", end); body.put("endDayOffset", 0);
        body.put("remark", "自动班次备注"); body.put("reason", "创建班次");
        return body;
    }
    static Map<String, Object> enabledCommand(String id, int expectedVersion, int enabled, String reason) {
        return new LinkedHashMap<>(Map.of("projectId", Long.toString(PROJECT),
                "requestId", UUID.randomUUID().toString(), "id", id, "expectedVersion", expectedVersion,
                "enabled", enabled, "reason", reason));
    }
    static Map<String, Object> selection(JsonNode schedule, String routeVersionId) {
        return Map.of("scheduleId", schedule.path("id").asText(),
                "scheduleVersionId", schedule.path("versionId").asText(), "routeVersionId", routeVersionId);
    }
    static Map<String, Object> generateCommand(String planName, List<Map<String, Object>> selections) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", Long.toString(PROJECT));
        body.put("requestId", UUID.randomUUID().toString());
        body.put("workDate", WORK_DATE); body.put("planName", planName);
        body.put("remark", "自动生成测试"); body.put("reason", "生成草稿计划"); body.put("selections", selections);
        return body;
    }
    static Map<String, Object> action(long id, int expectedVersion, String reason) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", Long.toString(PROJECT)); body.put("requestId", UUID.randomUUID().toString());
        body.put("id", Long.toString(id)); body.put("expectedVersion", expectedVersion);
        if (reason != null) body.put("reason", reason);
        return body;
    }
    static Map<String, Object> temporaryTask(long vehicle, String name) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", Long.toString(PROJECT)); body.put("requestId", UUID.randomUUID().toString());
        body.put("vehicleId", Long.toString(vehicle)); body.put("name", name); body.put("workDate", WORK_DATE);
        body.put("plannedStart", WORK_DATE + "T09:00:00+08:00"); body.put("plannedEnd", WORK_DATE + "T10:00:00+08:00");
        body.put("type", "TEMPORARY"); body.put("points", List.of(point("24341", "24441", 1)));
        return body;
    }

    static Map<String, Long> counts() throws Exception {
        Map<String, Long> result = new LinkedHashMap<>();
        result.put("route", count("sanitation_collection_route", "project_id=" + PROJECT));
        result.put("routeVersion", count("sanitation_collection_route_version", "project_id=" + PROJECT));
        result.put("routePoint", count("sanitation_collection_route_point", "project_id=" + PROJECT));
        result.put("schedule", count("sanitation_collection_schedule", "project_id=" + PROJECT));
        result.put("scheduleVersion", count("sanitation_collection_schedule_version", "project_id=" + PROJECT));
        result.put("plan", count("sanitation_collection_plan", "project_id=" + PROJECT));
        result.put("task", count("sanitation_collection_task", "project_id=" + PROJECT));
        result.put("taskPoint", count("sanitation_collection_task_point", "project_id=" + PROJECT));
        result.put("generation", count("sanitation_collection_generation", "project_id=" + PROJECT));
        result.put("taskLog", count("sanitation_collection_task_log", "project_id=" + PROJECT));
        result.put("weighing", countAll("sanitation_weighing_record"));
        result.put("billingBill", countAll("sanitation_billing_bill"));
        return result;
    }
    static long count(String table, String where) throws Exception { return queryLong("SELECT COUNT(*) FROM " + table + " WHERE " + where); }
    static long countAll(String table) throws Exception { return queryLong("SELECT COUNT(*) FROM " + table); }
    static String jdbcString(String sql) throws Exception {
        try (Connection c = database(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next()); return rs.getString(1);
        }
    }
    static long queryLong(String sql) throws Exception {
        try (Connection c = database(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next()); return rs.getLong(1);
        }
    }
    static Connection database() throws Exception {
        return DriverManager.getConnection(requiredEnv("ENG002G24_DB_URL"),
                requiredEnv("ENG002G24_DB_USER"), requiredEnv("ENG002G24_DB_PASSWORD"));
    }
    static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Missing isolated env " + name);
        return value;
    }
}
