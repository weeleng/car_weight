package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.server.SanitationWeighingReviewIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G15_HTTP_TEST", matches = "enabled")
class SanitationWeighingReviewConcurrencyTest {
    @Test
    void independentlyLoggedInRequestsSerializeAndReplayOnlyOneVersion() throws Exception {
        var left = login(13401, 1301);
        var right = login(13401, 1301);
        assertNotEquals(left.token(), right.token());
        var first = accept("race", 0, "CONFIRMED", "12.345", child("race", 0, "12.345", "UNRESOLVED"));
        var second = accept("race", 0, "CONFIRMED", "12.345", child("race", 0, "12.345", "UNRESOLVED"));
        assertEquals(List.of(0, 423), race(left, right, first, second));
        var same = accept("race-same", 0, "CONFIRMED", "12.345", child("race-same", 0, "12.345", "UNRESOLVED"));
        assertEquals(List.of(0, 0), race(left, right, same, same));
        for (String key : List.of("race", "race-same")) {
            var history = ok(left.get("/history?weighingId=" + id(key)));
            assertEquals("1", history.path("total").asText());
            assertEquals(1, history.path("list").get(0).path("details").size());
        }
    }

    @Test
    void childInsertFaultRollsBackHeaderAndReviewVersion() throws Exception {
        var admin = login(13401, 1301);
        var input = accept("rollback", 0, "CONFIRMED", "12.345", child("rollback", 0, "12.345", "UNRESOLVED"));
        denied(admin.submit(input));
        assertEquals("0", ok(admin.get("/history?weighingId=" + id("rollback"))).path("total").asText());
        assertEquals(0, ok(admin.record("rollback")).path("record").path("revision").asInt());
    }

    private static List<Integer> race(Session left, Session right, Map<String, Object> a, Map<String, Object> b) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CyclicBarrier(2);
        try {
            var x = pool.submit(() -> { start.await(5, TimeUnit.SECONDS); return left.submit(a).path("code").asInt(-1); });
            var y = pool.submit(() -> { start.await(5, TimeUnit.SECONDS); return right.submit(b).path("code").asInt(-1); });
            return List.of(x.get(20, TimeUnit.SECONDS), y.get(20, TimeUnit.SECONDS)).stream().sorted().toList();
        } finally {
            pool.shutdownNow();
        }
    }
}
