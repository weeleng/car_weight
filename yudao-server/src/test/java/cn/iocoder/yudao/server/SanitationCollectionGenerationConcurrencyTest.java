package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.*;
import java.util.concurrent.*;

import static cn.iocoder.yudao.server.SanitationCollectionTemplateIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G24_HTTP_TEST", matches = "enabled")
class SanitationCollectionGenerationConcurrencyTest {

    @BeforeEach
    void clean() throws Exception { cleanProject(); }

    @Test
    void sameUuidAndDifferentUuidConcurrencyCreateExactlyOneBatch() throws Exception {
        Session admin = login(ADMIN, TENANT);
        var route = ok(admin.post("/route/create", routeCommand("G24 并发线路",
                List.of(point("24341", "24441", 1), point("24342", null, 2)), null)));
        var s1 = ok(admin.post("/schedule/create",
                scheduleCommand("G24 并发班次一", route, route.path("versionId").asText(), 24144, "10:00", "11:00", 127)));
        var s2 = ok(admin.post("/schedule/create",
                scheduleCommand("G24 并发班次二", route, route.path("versionId").asText(), 24145, "11:00", "12:00", 127)));
        List<Map<String, Object>> selections = List.of(
                selection(s1, route.path("versionId").asText()),
                selection(s2, route.path("versionId").asText()));
        Map<String, Object> shared = generateCommand("G24 并发同 UUID", selections);
        String requestId = UUID.randomUUID().toString();
        shared.put("requestId", requestId);
        List<JsonNode> sharedReplies = concurrent(
                () -> admin.post("/generation/generate", shared),
                () -> login(ADMIN, TENANT).post("/generation/generate", shared));
        assertEquals(2, sharedReplies.stream().filter(node -> node.path("code").asInt(-1) == 0).count());
        assertEquals(1, sharedReplies.stream().map(node -> node.path("data").path("id").asText()).distinct().count());
        long planId = sharedReplies.get(0).path("data").path("id").asLong();
        assertEquals(1, count("sanitation_collection_plan", "id=" + planId));
        assertEquals(2, count("sanitation_collection_task", "plan_id=" + planId));
        assertEquals(2, count("sanitation_collection_generation", "plan_id=" + planId));
        assertEquals(1, count("sanitation_collection_task_log", "action_code='PLAN_GENERATE' AND target_id=" + planId));

        // Another schedule/date with two different UUIDs: only one batch can succeed.
        Map<String, Object> a = generateCommand("G24 并发不同 UUID", List.of(
                selection(s1, route.path("versionId").asText())));
        a.put("workDate", "2031-02-04");
        Map<String, Object> b = new LinkedHashMap<>(a);
        b.put("requestId", UUID.randomUUID().toString());
        List<JsonNode> different = concurrent(
                () -> login(ADMIN, TENANT).post("/generation/generate", a),
                () -> login(ADMIN, TENANT).post("/generation/generate", b));
        assertEquals(1, different.stream().filter(node -> node.path("code").asInt(-1) == 0).count());
        assertEquals(1, count("sanitation_collection_generation", "schedule_id=" + s1.path("id").asLong()
                + " AND work_date='2031-02-04'"));
    }

    @Test
    void concurrentManualTaskAndGenerationNeverBothReserveSameWindow() throws Exception {
        Session admin = login(ADMIN, TENANT);
        var route = ok(admin.post("/route/create", routeCommand("G24 手工并发线路",
                List.of(point("24341", "24441", 1)), null)));
        var schedule = ok(admin.post("/schedule/create",
                scheduleCommand("G24 手工并发班次", route, route.path("versionId").asText(), 24146, "09:00", "10:00", 127)));
        Map<String, Object> manual = temporaryTask(24146, "G24 并发手工任务");
        Map<String, Object> generate = generateCommand("G24 并发生成计划",
                List.of(selection(schedule, route.path("versionId").asText())));
        List<JsonNode> replies = concurrent(
                () -> admin.post("/task/create", manual),
                () -> login(ADMIN, TENANT).post("/generation/generate", generate));
        assertEquals(1, replies.stream().filter(node -> node.path("code").asInt(-1) == 0).count(), () -> replies.toString());
        long nonCancelledTasks = queryLong("SELECT COUNT(*) FROM sanitation_collection_task WHERE tenant_id=2401 AND project_id=24203 "
                + "AND vehicle_id=24146 AND status<>3");
        assertEquals(1, nonCancelledTasks);
    }

    @Test
    void oppositeVehicleOrderInDisjointBatchesCompletesWithoutDeadlock() throws Exception {
        Session admin = login(ADMIN, TENANT);
        var route = ok(admin.post("/route/create", routeCommand("G24 锁序线路",
                List.of(point("24341", "24441", 1)), null)));
        var a1 = ok(admin.post("/schedule/create",
                scheduleCommand("G24 锁序A1", route, route.path("versionId").asText(), 24149, "09:00", "09:10", 127)));
        var a2 = ok(admin.post("/schedule/create",
                scheduleCommand("G24 锁序A2", route, route.path("versionId").asText(), 24150, "09:00", "09:10", 127)));
        var b1 = ok(admin.post("/schedule/create",
                scheduleCommand("G24 锁序B1", route, route.path("versionId").asText(), 24149, "10:00", "10:10", 127)));
        var b2 = ok(admin.post("/schedule/create",
                scheduleCommand("G24 锁序B2", route, route.path("versionId").asText(), 24150, "10:00", "10:10", 127)));
        // Every batch uses two different vehicles; server must lock vehicle IDs in ascending order.
        Map<String, Object> left = generateCommand("G24 锁序批次左", List.of(
                selection(a1, route.path("versionId").asText()), selection(a2, route.path("versionId").asText())));
        Map<String, Object> right = generateCommand("G24 锁序批次右", List.of(
                selection(b2, route.path("versionId").asText()), selection(b1, route.path("versionId").asText())));
        List<JsonNode> replies = concurrent(
                () -> login(ADMIN, TENANT).post("/generation/generate", left),
                () -> login(ADMIN, TENANT).post("/generation/generate", right));
        assertTrue(replies.stream().allMatch(node -> node.path("code").asInt(-1) == 0), () -> replies.toString());
        assertEquals(2, count("sanitation_collection_plan", "project_id=" + PROJECT));
        assertEquals(4, count("sanitation_collection_task", "project_id=" + PROJECT));
    }

    private static List<JsonNode> concurrent(Callable<JsonNode> left, Callable<JsonNode> right) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<JsonNode> a = pool.submit(() -> { barrier.await(10, TimeUnit.SECONDS); return left.call(); });
            Future<JsonNode> b = pool.submit(() -> { barrier.await(10, TimeUnit.SECONDS); return right.call(); });
            return List.of(a.get(60, TimeUnit.SECONDS), b.get(60, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    private static long queryLong(String sql) throws Exception {
        return SanitationCollectionTemplateIntegrationTest.queryLong(sql);
    }
}
