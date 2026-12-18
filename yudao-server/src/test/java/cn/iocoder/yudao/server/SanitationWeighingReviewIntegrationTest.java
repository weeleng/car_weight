package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G15_HTTP_TEST", matches = "enabled")
class SanitationWeighingReviewIntegrationTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final String REVIEW = "/admin-api/sanitation/weighing/review";

    record Session(long tenant, String token) {
        JsonNode get(String endpoint) throws Exception { return http("GET", REVIEW + endpoint, tenant, token, null); }
        JsonNode submit(Map<String, ?> payload) throws Exception { return http("POST", REVIEW + "/submit", tenant, token, payload); }
        JsonNode record(String fixture) throws Exception { return get("/get?weighingId=" + id(fixture)); }
    }

    static JsonNode http(String method, String path, long tenant, String token, Object payload) throws Exception {
        String port = System.getenv("ENG002G15_HTTP_PORT");
        assertNotNull(port);
        assertTrue(port.matches("[1-9][0-9]{3,4}") && Integer.parseInt(port) > 1024
                && Integer.parseInt(port) <= 65535 && !port.equals("3306"));
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(15)).header("tenant-id", Long.toString(tenant));
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (payload != null) req.header("Content-Type", "application/json");
        var body = payload == null ? HttpRequest.BodyPublishers.noBody() :
                HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(payload));
        var response = HTTP.send(req.method(method, body).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return JSON.readTree(response.body());
    }

    static Session login(long id, long tenant) throws Exception {
        var password = System.getenv("ENG002G15_TEST_USER_" + id);
        assertNotNull(password);
        var reply = ok(http("POST", "/admin-api/system/auth/login", tenant, null,
                Map.of("username", "eng13lab" + id, "password", password)));
        assertEquals(id, reply.path("userId").asLong());
        assertFalse(reply.path("accessToken").asText().isBlank());
        return new Session(tenant, reply.path("accessToken").asText());
    }

    static JsonNode ok(JsonNode reply) {
        assertEquals(0, reply.path("code").asInt(-1), () -> reply.path("msg").asText());
        return reply.path("data");
    }

    static void denied(JsonNode reply) {
        assertNotEquals(0, reply.path("code").asInt(-1));
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode());
    }

    private static JsonNode fixture(String name) throws Exception {
        String file = System.getenv("ENG002G15_TEST_FIXTURES");
        assertNotNull(file);
        var fixture = JSON.readTree(Files.readString(Path.of(file))).path(name);
        assertTrue(fixture.path("id").asText().matches("[1-9][0-9]*"));
        return fixture;
    }

    static String id(String fixture) throws Exception { return fixture(fixture).path("id").asText(); }

    static Map<String, Object> submit(String fixture, int revision, String decision) throws Exception {
        return new HashMap<>(Map.of("weighingId", id(fixture), "expectedRevision", revision, "decision", decision,
                "requestId", UUID.randomUUID().toString(), "reason", "  隔离人工审核  "));
    }

    static Map<String, Object> child(String fixture, int index, String weight, String action) throws Exception {
        var row = new HashMap<String, Object>();
        row.put("weighingDetailId", fixture(fixture).path("details").get(index).asText());
        row.put("reviewedNetWeight", weight);
        row.put("attributionAction", action);
        return row;
    }

    @SafeVarargs
    static Map<String, Object> accept(String fixture, int revision, String decision, String weight,
                                      Map<String, Object>... children) throws Exception {
        var input = submit(fixture, revision, decision);
        input.put("evidenceRef", "  隔离票据 G15  ");
        input.put("reviewedNetWeight", weight);
        input.put("details", new ArrayList<>(List.of(children)));
        return input;
    }

    @Test
    void lifecycleStoresOnlyTheLatestEffectiveWeightAndReplaysOldRequest() throws Exception {
        var admin = login(13401, 1301);
        var original = ok(admin.record("lifecycle"));
        assertEquals("PENDING", original.path("record").path("reviewStatus").asText());
        assertEquals(0, original.path("record").path("revision").asInt());
        assertTrue(original.path("latest").isNull());
        var waiting = ok(admin.submit(submit("lifecycle", 0, "NEEDS_EVIDENCE")));
        assertTrue(waiting.path("reviewedNetWeight").isNull());
        assertTrue(waiting.path("details").isEmpty());
        var accepted = accept("lifecycle", 1, "CONFIRMED", "12.345", child("lifecycle", 0, "12.345", "KEEP"));
        var confirmed = ok(admin.submit(accepted));
        assertEquals(2, confirmed.path("revision").asInt());
        assertEquals("13401", confirmed.path("reviewerUserId").asText());
        assertTrue(confirmed.path("reviewedAt").asText().matches(".*\\.\\d{3}Z"));
        assertEquals("原始主体快照", confirmed.path("details").get(0).path("producerName").asText());
        assertEquals("SOURCE_SNAPSHOT", confirmed.path("details").get(0).path("attributionOrigin").asText());
        denied(admin.submit(accept("lifecycle", 2, "CORRECTED", "12.345", child("lifecycle", 0, "12.345", "KEEP"))));
        ok(admin.submit(submit("lifecycle", 2, "EXCLUDED")));
        assertTrue(ok(admin.record("lifecycle")).path("record").path("effectiveNetWeight").isNull());
        var replay = ok(admin.submit(accepted));
        assertEquals(2, replay.path("revision").asInt());
        var conflict = new HashMap<>(accepted);
        conflict.put("reason", "其他提交内容");
        assertEquals(900, admin.submit(conflict).path("code").asInt());
        assertEquals(423, admin.submit(submit("lifecycle", 2, "EXCLUDED")).path("code").asInt());
        var restored = ok(admin.submit(accept("lifecycle", 3, "CORRECTED", "12.345",
                child("lifecycle", 0, "12.345", "UNRESOLVED"))));
        assertEquals(4, restored.path("revision").asInt());
        assertEquals("UNRESOLVED", restored.path("details").get(0).path("attributionState").asText());
        assertEquals(original.path("details"), ok(admin.record("lifecycle")).path("details"));
        var history = ok(admin.get("/history?weighingId=" + id("lifecycle") + "&pageNo=2&pageSize=2"));
        assertEquals("4", history.path("total").asText());
        assertEquals(2, history.path("list").get(0).path("revision").asInt());
        assertEquals(1, history.path("list").get(1).path("revision").asInt());
    }

    @Test
    void confirmsBinWeightsWithoutRoundingAndNeverAllocatesAnAggregate() throws Exception {
        var admin = login(13401, 1301);
        var a = child("double", 0, "1.234", "UNRESOLVED");
        var b = child("double", 1, "2.345", "UNRESOLVED");
        denied(admin.submit(accept("double", 0, "CONFIRMED", "3.580", a, b)));
        denied(admin.submit(accept("double", 0, "CONFIRMED", "3.579", a)));
        denied(admin.submit(accept("double", 0, "CONFIRMED", "3.579", a, a)));
        denied(admin.submit(accept("double", 0, "CONFIRMED", "3.579", a, child("lifecycle", 0, "2.345", "KEEP"))));
        assertEquals("3.579", ok(admin.submit(accept("double", 0, "CONFIRMED", "3.579", b, a)))
                .path("reviewedNetWeight").asText());
        denied(admin.submit(accept("aggregate", 0, "CONFIRMED", "12.345",
                child("aggregate", 0, "6.000", "KEEP"), child("aggregate", 1, "6.345", "KEEP"))));
        var aggregate = ok(admin.submit(accept("aggregate", 0, "CONFIRMED", "12.345",
                child("aggregate", 0, null, "KEEP"), child("aggregate", 1, null, "KEEP"))));
        assertTrue(aggregate.path("details").get(0).path("reviewedNetWeight").isNull());
        assertTrue(aggregate.path("details").get(1).path("reviewedNetWeight").isNull());
        assertEquals("0.000", ok(admin.submit(accept("unknown", 0, "CONFIRMED", "0")))
                .path("reviewedNetWeight").asText());
        for (String invalid : List.of("1e0", "-0.1", "1.0000", "1000000000.000", "1,000", "01.000")) {
            denied(admin.submit(accept("boundary", 0, "CONFIRMED", invalid)));
        }
        var numeric = accept("boundary", 0, "CONFIRMED", "999999999.999");
        numeric.put("reviewedNetWeight", 1);
        denied(admin.submit(numeric));
        assertEquals("999999999.999", ok(admin.submit(accept("boundary", 0, "CONFIRMED", "999999999.999")))
                .path("reviewedNetWeight").asText());
        var summary = ok(admin.get("/summary?projectId=13201&receivedFrom=2026-08-01T00%3A00%3A00.125Z&receivedTo=2026-08-01T00%3A00%3A00.126Z"));
        assertTrue(summary.path("effectiveNetWeight").isTextual());
        assertTrue(new java.math.BigDecimal(summary.path("effectiveNetWeight").asText())
                .compareTo(new java.math.BigDecimal("999999999.999")) > 0);
        assertTrue(Integer.parseInt(summary.path("unallocatableAcceptedCount").asText()) >= 3);
    }

    @Test
    void permitsEvidenceBasedCorrectionAndRejectsUntrustedAttribution() throws Exception {
        var admin = login(13401, 1301);
        denied(admin.submit(accept("missing", 0, "CONFIRMED", "0.001", child("missing", 0, "0.001", "UNRESOLVED"))));
        assertEquals("0.001", ok(admin.submit(accept("missing", 0, "CORRECTED", "0.001",
                child("missing", 0, "0.001", "UNRESOLVED")))).path("reviewedNetWeight").asText());
        denied(admin.submit(accept("conflict", 0, "CONFIRMED", "10", child("conflict", 0, "10", "UNRESOLVED"))));
        ok(admin.submit(accept("conflict", 0, "CORRECTED", "10", child("conflict", 0, "10", "UNRESOLVED"))));
        denied(admin.submit(accept("bad-history", 0, "CORRECTED", "12.345", manual("bad-history", "13501", "13601"))));
        denied(admin.submit(accept("wrong-original", 0, "CONFIRMED", "12.345",
                child("wrong-original", 0, "12.345", "UNRESOLVED"))));
        denied(admin.submit(accept("missing-original", 0, "CONFIRMED", "1",
                child("missing-original", 0, "1", "UNRESOLVED"))));
        denied(admin.submit(accept("incomplete-snapshot", 0, "CONFIRMED", "1",
                child("incomplete-snapshot", 0, "1", "KEEP"))));
        denied(admin.submit(accept("project-mismatch", 0, "CORRECTED", "1", manual("project-mismatch", "13501", "13601"))));
        var wrongParent = manual("manual", "13501", "13602");
        wrongParent.put("reviewedNetWeight", "0.001");
        denied(admin.submit(accept("manual", 0, "CORRECTED", "0.001", wrongParent)));
        var right = manual("manual", "13501", "13601");
        right.put("reviewedNetWeight", "0.001");
        var saved = ok(admin.submit(accept("manual", 0, "CORRECTED", "0.001", right)));
        assertEquals("审核来源甲", saved.path("details").get(0).path("servicePointName").asText());
        assertEquals("MANUAL_EVIDENCE", saved.path("details").get(0).path("attributionOrigin").asText());
        denied(admin.submit(accept("negative", 0, "CONFIRMED", "0.001", child("negative", 0, "0.001", "UNRESOLVED"))));
        ok(admin.submit(accept("negative", 0, "CORRECTED", "0.001", child("negative", 0, "0.001", "UNRESOLVED"))));
        assertEquals("-1.000", ok(admin.record("negative")).path("record").path("netWeight").asText());
        denied(admin.submit(accept("malformed", 0, "CONFIRMED", "1")));
        ok(admin.submit(submit("malformed", 0, "NEEDS_EVIDENCE")));
        var unknown = ok(admin.submit(accept("unknown-with-bin", 0, "CONFIRMED", "1", child("unknown-with-bin", 0, null, "KEEP"))));
        assertTrue(unknown.path("details").get(0).path("reviewedNetWeight").isNull());
    }

    private static Map<String, Object> manual(String key, String producer, String point) throws Exception {
        var child = child(key, 0, "1", "MANUAL");
        child.put("producerId", producer);
        child.put("servicePointId", point);
        return child;
    }
}
