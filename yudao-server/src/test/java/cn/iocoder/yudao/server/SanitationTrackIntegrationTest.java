package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G20_HTTP_TEST", matches = "enabled")
class SanitationTrackIntegrationTest {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    static final String LATEST = "/sanitation/track/latest?projectId=13201";

    @Test
    void latestAndHistoryUseRealCommittedPoints() throws Exception {
        String token = login(13401, 1301);
        var latest = data(request(LATEST, 1301, token, null));
        var vehicles = latest.path("list");
        assertTrue(vehicles.isArray());
        assertTrue(vehicles.findValuesAsText("vehicleId").contains("13301"));
        var first = data(request(history() + "&limit=1", 1301, token, null));
        assertEquals(1, first.path("list").size());
        var point = first.path("list").get(0);
        assertEquals("121.1234567", point.path("longitude").asText());
        assertTrue(point.path("eventId").isTextual());
        String cursor = first.path("nextCursor").asText();
        assertFalse(cursor.isBlank());
        var next = data(request(history() + "&limit=1&cursor=" + cursor, 1301, token, null));
        assertEquals(1, next.path("list").size());
        assertNotEquals(point.path("eventId"), next.path("list").get(0).path("eventId"));
    }

    static String history() {
        return "/sanitation/track/history?projectId=13201&vehicleId=13301&from="
                + java.util.Objects.requireNonNull(System.getenv("ENG002G20_HISTORY_FROM"))
                + "&to=" + java.util.Objects.requireNonNull(System.getenv("ENG002G20_HISTORY_TO"));
    }

    static String login(long user, long tenant) throws Exception {
        var payload = Map.of("username", "eng13lab" + user, "password",
                java.util.Objects.requireNonNull(System.getenv("ENG002G20_USER_" + user)));
        return data(request("/system/auth/login", tenant, null, payload)).path("accessToken").asText();
    }

    static JsonNode request(String path, long tenant, String token, Object body) throws Exception {
        int port = Integer.parseInt(System.getenv("ENG002G20_HTTP_PORT"));
        assertTrue(port > 1024 && port != 3306);
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/admin-api" + path))
                .timeout(Duration.ofSeconds(25)).header("tenant-id", Long.toString(tenant));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        var response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return JSON.readTree(response.body());
    }

    static JsonNode data(JsonNode reply) {
        assertEquals(0, reply.path("code").asInt(-1), () -> reply.path("msg").asText());
        return reply.path("data");
    }

    static void denied(JsonNode reply) {
        assertNotEquals(0, reply.path("code").asInt());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode());
    }
}
