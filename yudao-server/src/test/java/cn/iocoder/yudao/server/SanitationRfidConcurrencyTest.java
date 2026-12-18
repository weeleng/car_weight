package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.server.SanitationArchiveIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G14_HTTP_TEST", matches = "enabled")
class SanitationRfidConcurrencyTest {
    @Test
    void independentRequestsCannotCreateTwoOpenRfidVersions() throws Exception {
        var left = login(13401, 1301);
        var right = login(13401, 1301);
        String random = UUID.randomUUID().toString().replace("-", "").toUpperCase(java.util.Locale.ROOT);
        String uid = "E0" + random.substring(0, 14);
        long producer = ok(left.post("producer/create", Map.of("projectId", 13201, "producerCode", uid,
                "producerName", "RFID integration", "producerType", "ENTERPRISE"))).asLong();
        var request = new HashMap<String, Object>(Map.of("projectId", 13201, "producerId", producer,
                "identificationType", "ISO15693_UID", "identificationNamespace", "GLOBAL",
                "identificationValue", uid.toLowerCase(java.util.Locale.ROOT), "expectedVersion", 0));
        denied(left.post("rfid/bind", request));
        request.put("identificationValue", uid);
        assertEquals(1, race(left, right, request));
        String filter = "?projectId=13201&identificationType=ISO15693_UID&identificationNamespace=GLOBAL&identificationValue=" + uid;
        var first = ok(left.get("rfid/page" + filter));
        assertEquals(1, first.path("total").asLong());
        assertEquals(120, first.path("list").get(0).path("capacityLiter").asInt());
        request.put("expectedVersion", 1);
        request.put("capacityLiter", 240);
        assertEquals(1, race(left, right, request));
        var history = ok(left.get("rfid/history-page" + filter));
        assertEquals(2, history.path("total").asLong());
        assertEquals(1, history.path("list").get(1).path("version").asLong());
        assertEquals(2, history.path("list").get(0).path("version").asLong());
        assertEquals(history.path("list").get(1).path("validTo"), history.path("list").get(0).path("validFrom"));
        assertEquals(240, history.path("list").get(0).path("capacityLiter").asInt());
    }

    @Test
    void rejectsNoncanonicalInputAndPreservesHistoryAcrossUnbindAndRebind() throws Exception {
        var admin = login(13401, 1301);
        String uid = "E0" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 14).toUpperCase(java.util.Locale.ROOT);
        long producer = ok(admin.post("producer/create", Map.of("projectId", 13201, "producerCode", uid,
                "producerName", "Historical ownership", "producerType", "ENTERPRISE"))).asLong();
        var request = new HashMap<String, Object>(Map.of("projectId", 13201, "producerId", producer,
                "identificationType", "ISO15693_UID", "identificationNamespace", "GLOBAL", "expectedVersion", 0));
        for (String invalid : java.util.List.of("01050403020104E0", "e004010203040501", "E0040102030405",
                "E00401020304050100", "E0:04:01:02:03:04:05:01", "E00401020304050G", "0000000000000000")) {
            request.put("identificationValue", invalid);
            denied(admin.post("rfid/bind", request));
        }
        request.put("identificationValue", uid);
        request.put("capacityLiter", 0);
        denied(admin.post("rfid/bind", request));
        request.remove("capacityLiter");
        ok(admin.post("rfid/bind", request));
        denied(admin.post("rfid/unbind", request));
        request.put("expectedVersion", 1);
        ok(admin.post("rfid/unbind", request));
        String filter = "?projectId=13201&identificationType=ISO15693_UID&identificationNamespace=GLOBAL&identificationValue=" + uid;
        assertEquals(0, ok(admin.get("rfid/page" + filter)).path("total").asLong());
        ok(admin.post("rfid/bind", request));
        var rows = ok(admin.get("rfid/history-page" + filter)).path("list");
        assertEquals(2, rows.size());
        assertEquals(2, rows.get(0).path("version").asLong());
        assertTrue(rows.get(0).path("validTo").isNull());
        long reopened = rows.get(0).path("validFrom").asLong(-1);
        long closed = rows.get(1).path("validTo").asLong(-1);
        assertTrue(closed > 0 && reopened >= closed);
    }

    private int race(Session left, Session right, Map<String, ?> request) throws Exception {
        var ready = new CyclicBarrier(2);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var a = executor.submit(() -> { ready.await(5, TimeUnit.SECONDS); return left.post("rfid/bind", request); });
            var b = executor.submit(() -> { ready.await(5, TimeUnit.SECONDS); return right.post("rfid/bind", request); });
            int successes = 0;
            for (var call : java.util.List.of(a, b)) {
                var result = call.get(20, TimeUnit.SECONDS);
                if (result.path("code").asInt() == 0) successes++;
                else assertEquals(409, result.path("code").asInt());
            }
            return successes;
        } finally {
            executor.shutdownNow();
        }
    }
}
