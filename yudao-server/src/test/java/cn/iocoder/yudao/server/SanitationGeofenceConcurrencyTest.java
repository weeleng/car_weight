package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.server.SanitationGeofenceIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "ENG002G26_HTTP_TEST", matches = "enabled")
class SanitationGeofenceConcurrencyTest {
    @Test
    void sameUuidConcurrentCreateHasOneRowAndSameResult() throws Exception {
        String code = uniqueCode();
        String requestId = UUID.randomUUID().toString();
        Map<String, Object> body = createBody(code, requestId);
        List<JsonNode> replies = concurrent(
                () -> exchange(TENANT, login(26001, TENANT), "/sanitation/geofence/create", body),
                () -> exchange(TENANT, login(26001, TENANT), "/sanitation/geofence/create", body));
        assertTrue(replies.stream().allMatch(x -> x.path("code").asInt(-1) == 0), replies::toString);
        assertEquals(1, replies.stream().map(x -> x.path("data").path("geofenceId").asText()).distinct().count());
        assertEquals(1, replies.stream().map(x -> x.path("data").path("versionId").asText()).distinct().count());
        assertEquals(1, queryLong("SELECT COUNT(*) FROM sanitation_geofence WHERE tenant_id=2601 AND project_id=26101 AND geofence_code=" + sql(code)));
        assertEquals(1, queryLong("SELECT COUNT(*) FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND request_id=" + sql(requestId)));
    }

    @Test
    void differentUuidConcurrentCreateSameCodeHasOneWinner() throws Exception {
        String code = uniqueCode();
        String token = login(26001, TENANT);
        List<JsonNode> replies = concurrent(
                () -> exchange(TENANT, token, "/sanitation/geofence/create", createBody(code, UUID.randomUUID().toString())),
                () -> exchange(TENANT, token, "/sanitation/geofence/create", createBody(code, UUID.randomUUID().toString())));
        assertEquals(1, replies.stream().filter(x -> x.path("code").asInt(-1) == 0).count(), replies::toString);
        assertTrue(replies.stream().anyMatch(x -> x.path("code").asInt(-1) != 0), replies::toString);
        assertEquals(1, queryLong("SELECT COUNT(*) FROM sanitation_geofence WHERE tenant_id=2601 AND project_id=26101 AND geofence_code=" + sql(code)));
    }

    @Test
    void concurrentDifferentUuidSameExpectedVersionHasOneVersionWinner() throws Exception {
        String token = login(26001, TENANT);
        JsonNode area = createArea(TENANT, token, uniqueCode());
        long id = area.path("geofenceId").asLong();
        List<JsonNode> replies = concurrent(
                () -> exchange(TENANT, token, "/sanitation/geofence/revise",
                        reviseBody(id, 1, UUID.randomUUID().toString(), "G26 并发修订一", "100.011")),
                () -> exchange(TENANT, token, "/sanitation/geofence/revise",
                        reviseBody(id, 1, UUID.randomUUID().toString(), "G26 并发修订二", "100.012")));
        assertEquals(1, replies.stream().filter(x -> x.path("code").asInt(-1) == 0).count(), replies::toString);
        assertTrue(replies.stream().anyMatch(x -> x.path("code").asInt(-1) != 0), replies::toString);
        assertEquals(2, queryLong("SELECT COUNT(*) FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id));
    }

    private static List<JsonNode> concurrent(Callable<JsonNode> left, Callable<JsonNode> right) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<JsonNode> first = pool.submit(() -> { barrier.await(10, TimeUnit.SECONDS); return left.call(); });
            Future<JsonNode> second = pool.submit(() -> { barrier.await(10, TimeUnit.SECONDS); return right.call(); });
            return List.of(first.get(60, TimeUnit.SECONDS), second.get(60, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    private static String sql(String value) { return "'" + value.replace("'", "''") + "'"; }
}
