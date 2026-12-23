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

@EnabledIfEnvironmentVariable(named = "ENG002G19_HTTP_TEST", matches = "enabled")
class SanitationBillingIntegrationTest {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    static final String BILLS = "/sanitation/billing/bills?projectId=13201&month=2026-11";

    @Test
    void confirmedOriginalAndSignedAdjustmentsRemainSeparate() throws Exception {
        var data = data(request(BILLS, 1301, login(13401, 1301), null));
        assertEquals("10.02", data.path("confirmedOriginal").asText());
        assertEquals("0.75", data.path("confirmedAdjustment").asText());
        assertEquals("10.77", data.path("confirmedReceivable").asText());
        assertEquals(5, data.path("total").asInt());
    }

    static String login(long user, long tenant) throws Exception {
        var payload = Map.of("username", "eng13lab" + user, "password",
                java.util.Objects.requireNonNull(System.getenv("ENG002G19_USER_" + user)));
        return data(request("/system/auth/login", tenant, null, payload)).path("accessToken").asText();
    }

    static JsonNode request(String path, long tenant, String token, Object body) throws Exception {
        int port = Integer.parseInt(System.getenv("ENG002G19_HTTP_PORT"));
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
