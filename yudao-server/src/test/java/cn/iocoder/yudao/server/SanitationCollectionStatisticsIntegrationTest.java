package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G16_HTTP_TEST", matches = "enabled")
class SanitationCollectionStatisticsIntegrationTest {
    private static final String ROUTE = "/admin-api/sanitation/statistics";
    private static final String WINDOW = "from=2026-08-01T00%3A00%3A00Z&to=2026-08-03T00%3A00%3A00Z";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private record Actor(int tenant, String token) {}

    @Test
    void effectiveWeightConservesAcrossOverviewLedgersAndTimeBuckets() throws Exception {
        var admin = login(1301, 13401);
        var totals = ok(request(admin, ROUTE + "/overview?" + WINDOW)).path("summary");
        assertTrue(totals.path("recordCount").asLong() > 0);
        assertTrue(totals.path("conservationErrorCount").asLong() == 0);
        assertTrue(totals.path("effectiveKg").isTextual());
        assertEquals(0, kg(totals, "effectiveKg").compareTo(kg(totals, "assignedKg")
                .add(kg(totals, "unassignedKg")).add(kg(totals, "unallocatableKg"))));
        var vehicles = ok(request(admin, ROUTE + "/vehicle/page?pageSize=100&" + WINDOW)).path("list");
        assertEquals(0, kg(totals, "effectiveKg").compareTo(sum(vehicles)));
        var producers = ok(request(admin, ROUTE + "/producer/page?pageSize=100&byServicePoint=true&" + WINDOW)).path("list");
        assertEquals(0, kg(totals, "assignedKg").compareTo(sum(producers)));
        var trend = ok(request(admin, ROUTE + "/trend?granularity=DAY&" + WINDOW)).path("list");
        assertEquals(0, kg(totals, "effectiveKg").compareTo(sum(trend)));
        assertEquals("2026-08-01", trend.get(0).path("period").asText());
        assertEquals(400, request(admin, ROUTE + "/overview?producerId=13501&" + WINDOW).path("code").asInt());
    }

    @Test
    void rejectsAnonymousAndExplicitOutOfScopeProjects() throws Exception {
        assertNotEquals(0, request(new Actor(1301, null), ROUTE + "/overview?" + WINDOW).path("code").asInt(-1));
        var reader = login(1301, 13402);
        assertEquals(403, request(reader, ROUTE + "/vehicle/detail-page?projectId=13202&" + WINDOW).path("code").asInt());
        assertEquals(400, request(reader, ROUTE + "/producer/page?pageSize=101&" + WINDOW).path("code").asInt());
        var other = login(1302, 13406);
        assertEquals(403, request(other, ROUTE + "/overview?projectId=13201&" + WINDOW).path("code").asInt());
        assertEquals("0", ok(request(other, ROUTE + "/overview?" + WINDOW)).path("summary").path("recordCount").asText());
    }

    private static BigDecimal sum(JsonNode rows) {
        BigDecimal result = BigDecimal.ZERO;
        for (var row : rows) if (!row.path("effectiveKg").isNull()) result = result.add(kg(row, "effectiveKg"));
        return result;
    }

    private static BigDecimal kg(JsonNode row, String key) {
        return new BigDecimal(row.path(key).asText());
    }

    private static JsonNode ok(JsonNode result) {
        assertEquals(0, result.path("code").asInt(-1), () -> result.path("msg").asText());
        return result.path("data");
    }

    private static Actor login(int tenant, int id) throws Exception {
        var password = System.getenv("ENG002G16_USER_"+id);
        assertNotNull(password);
        var result = ok(call(new Actor(tenant, null), "/admin-api/system/auth/login",
                MAPPER.writeValueAsString(Map.of("username","eng13lab"+id,"password",password))));
        assertEquals(id, result.path("userId").asInt());
        return new Actor(tenant, result.path("accessToken").asText());
    }

    private static JsonNode request(Actor actor, String path) throws Exception {
        return call(actor, path, null);
    }

    private static JsonNode call(Actor actor, String path, String body) throws Exception {
        int port = Integer.parseInt(System.getenv("ENG002G16_HTTP_PORT"));
        assertTrue(port > 1024 && port <= 65535 && port != 3306);
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path)).timeout(Duration.ofSeconds(10))
                .header("tenant-id", Integer.toString(actor.tenant()));
        if (actor.token() != null) request.header("Authorization","Bearer "+actor.token());
        if (body != null) request.header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body));
        var response = HTTP.send(request.build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return MAPPER.readTree(response.body());
    }
}
