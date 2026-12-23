package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static cn.iocoder.yudao.server.SanitationBillingIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G19_HTTP_TEST", matches = "enabled")
class SanitationBillingConcurrencyTest {
    @Test
    void twoIndependentRequestsCannotReserveTheSameMonthAndParents() throws Exception {
        String prefix = "/sanitation/billing";
        String month = "2026-09";
        var first = login(13401, 1301);
        var second = login(13401, 1301);
        var preview = data(request(prefix + "/preview?projectId=13201&month=" + month + "&runType=0",
                1301, first, null));
        assertEquals(1250, preview.path("basisCount").asInt());
        String digest = preview.path("digest").asText();
        var barrier = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var a = pool.submit(() -> generate(prefix, month, digest, first, barrier));
            var b = pool.submit(() -> generate(prefix, month, digest, second, barrier));
            var ra = a.get(40, TimeUnit.SECONDS);
            var rb = b.get(40, TimeUnit.SECONDS);
            assertNotEquals(ra.path("code").asInt() == 0, rb.path("code").asInt() == 0);
            var draft = data(ra.path("code").asInt() == 0 ? ra : rb);
            data(request(prefix + "/run/void", 1301, first, Map.of("projectId", "13201",
                    "id", draft.path("id").asText(), "expectedVersion", 1, "expectedDigest", digest,
                    "requestId", UUID.randomUUID().toString(), "reason", "隔离并发验证后释放草稿")));
        } finally {
            pool.shutdownNow();
        }
    }

    private static JsonNode generate(String prefix, String month, String digest, String token, CyclicBarrier barrier)
            throws Exception {
        barrier.await(10, TimeUnit.SECONDS);
        return request(prefix + "/run/generate", 1301, token, Map.of("month", month, "runType", 0,
                "acknowledgeBlocked", true, "command", Map.of("projectId", "13201", "expectedDigest", digest,
                        "requestId", UUID.randomUUID().toString(), "reason", "隔离并发占用试验")));
    }
}
