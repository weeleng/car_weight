package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.server.SanitationCollectionTaskIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G17_HTTP_TEST", matches = "enabled")
class SanitationCollectionTaskConcurrencyTest {
    @Test
    void independentHttpSessionsCannotReserveTheSameVehicleWindowTwice() throws Exception {
        var first = login(13401, 1301);
        var second = login(13401, 1301);
        var start = businessNow().plusDays(3).withHour(10);
        var a = task(start, 13301, null);
        var b = task(start, 13301, null);
        var together = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var left = pool.submit(() -> {
                together.await(10, TimeUnit.SECONDS);
                return first.post("/task/create", a);
            });
            var right = pool.submit(() -> {
                together.await(10, TimeUnit.SECONDS);
                return second.post("/task/create", b);
            });
            var result = List.of(left.get(20, TimeUnit.SECONDS), right.get(20, TimeUnit.SECONDS));
            assertEquals(1, result.stream().filter(node -> node.path("code").asInt(-1) == 0).count());
            var successful = result.get(0).path("code").asInt(-1) == 0 ? a : b;
            assertEquals(ok(result.get(successful == a ? 0 : 1)), ok(second.post("/task/create", successful)));
            var modified = new HashMap<>(successful);
            modified.put("name", "更改载荷");
            denied(second.post("/task/create", modified));
            ok(second.post("/task/create", task(start.plusMinutes(20), 13301, null)));
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        }
    }
}
