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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G14_HTTP_TEST", matches = "enabled")
class SanitationArchiveIntegrationTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    record Session(long user, long tenant, String token) {
        JsonNode get(String path) throws Exception {
            return http("GET", "/admin-api/sanitation/" + path, tenant, token, null);
        }

        JsonNode post(String path, Map<String, ?> value) throws Exception {
            return http("POST", "/admin-api/sanitation/" + path, tenant, token, value);
        }

        JsonNode put(String path, Map<String, ?> value) throws Exception {
            return http("PUT", "/admin-api/sanitation/" + path, tenant, token, value);
        }
    }

    static Session login(long user, long tenant) throws Exception {
        var result = http("POST", "/admin-api/system/auth/login", tenant, null,
                Map.of("username", "eng13lab" + user, "password", System.getenv("ENG002G14_TEST_USER_" + user)));
        var data = ok(result);
        assertEquals(user, data.path("userId").asLong());
        return new Session(user, tenant, data.path("accessToken").asText());
    }

    static JsonNode http(String method, String path, long tenant, String token, Object body) throws Exception {
        var port = System.getenv("ENG002G14_HTTP_PORT");
        assertNotNull(port);
        assertTrue(port.matches("[0-9]{4,5}") && Integer.parseInt(port) > 1024 && Integer.parseInt(port) <= 65535);
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(15)).header("tenant-id", String.valueOf(tenant));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json");
        var raw = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body));
        var response = HTTP.send(request.method(method, raw).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), path);
        return JSON.readTree(response.body());
    }

    static JsonNode ok(JsonNode response) {
        assertEquals(0, response.path("code").asInt(-1), () -> response.path("msg").asText());
        return response.path("data");
    }

    static void denied(JsonNode response) {
        assertNotEquals(0, response.path("code").asInt(-1));
        assertTrue(response.path("data").isNull() || response.path("data").isMissingNode());
    }

    @Test
    void realHttpMaintainsProjectResponsibilityAndSourceScope() throws Exception {
        var administrator = login(13401, 1301);
        String code = "G14-IT-" + UUID.randomUUID().toString().substring(0, 8);
        long producer = ok(administrator.post("producer/create", Map.of("projectId", 13201,
                "producerCode", code, "producerName", "Integration property", "producerType", "PROPERTY"))).asLong();
        long source = ok(administrator.post("service-point/create", Map.of("projectId", 13201,
                "producerId", producer, "pointCode", code, "pointName", "Integration tenant unit",
                "pointType", "TENANT_UNIT"))).asLong();
        assertEquals(producer, ok(administrator.get("service-point/get?id=" + source)).path("producerId").asLong());
        denied(administrator.post("service-point/create", Map.of("projectId", 13202,
                "producerId", producer, "pointCode", code, "pointName", "Wrong project", "pointType", "OTHER")));
        denied(login(13403, 1301).get("producer/get?id=" + producer));
        denied(login(13406, 1302).get("service-point/get?id=" + source));
    }

    @Test
    void installsAndClosesGrantsAndRejectsVehicleTransferWhileInstalled() throws Exception {
        var admin = login(13401, 1301);
        String code = "DEV-" + UUID.randomUUID().toString().substring(0, 8);
        long vehicle = ok(admin.post("vehicle/create", Map.of("projectId", 13201, "vehicleCode", code,
                "plateNumber", code, "wasteType", "KITCHEN"))).asLong();
        long device = ok(admin.post("device/create", Map.of("projectId", 13201, "deviceCode", code,
                "deviceName", code, "issuer", "G14-TEST", "deviceUid", code))).asLong();
        var first = Map.of("projectId", 13201, "id", device, "vehicleId", vehicle,
                "terminalId", 13001, "expectedVersion", 0);
        assertTrue(ok(admin.post("device/install", first)).asLong() > 0);
        var installed = ok(admin.get("device/page?projectId=13201&deviceId=" + device)).path("list").get(0);
        long grant = installed.path("sourceGrantId").asLong();
        assertTrue(grant > 0);
        var transfer = Map.of("projectId", 13202, "id", vehicle, "plateNumber", code,
                "wasteType", "OTHER", "expectedVersion", 1);
        denied(admin.post("vehicle/assign", transfer));
        denied(admin.post("device/install", Map.of("projectId", 13201, "id", device, "vehicleId", vehicle,
                "terminalId", 1, "expectedVersion", 1)));
        var preserved = ok(admin.get("device/page?projectId=13201&deviceId=" + device)).path("list").get(0);
        assertEquals(grant, preserved.path("sourceGrantId").asLong());
        assertTrue(preserved.path("validTo").isNull());
        long replacing = ok(admin.post("device/create", Map.of("projectId", 13201, "deviceCode", code + "-R",
                "deviceName", code + "-R", "issuer", "G14-TEST", "deviceUid", code + "-R"))).asLong();
        var replacement = new java.util.HashMap<String, Object>(Map.of("projectId", 13201, "id", replacing,
                "vehicleId", vehicle, "terminalId", 13002, "expectedVersion", 0, "replaceDeviceId", device,
                "replaceExpectedVersion", 0));
        denied(admin.post("device/install", replacement));
        assertTrue(ok(admin.get("device/page?projectId=13201&deviceId=" + device))
                .path("list").get(0).path("validTo").isNull());
        replacement.put("replaceExpectedVersion", 1);
        ok(admin.post("device/install", replacement));
        var newInstallation = ok(admin.get("device/page?projectId=13201&deviceId=" + replacing)).path("list").get(0);
        assertTrue(newInstallation.path("sourceGrantId").asLong() > grant);
        ok(admin.post("device/uninstall", Map.of("projectId", 13201, "id", replacing, "expectedVersion", 1)));
        ok(admin.post("vehicle/assign", transfer));
        var moved = ok(admin.get("vehicle/page?projectId=13202&vehicleId=" + vehicle)).path("list").get(0);
        assertEquals(2, moved.path("version").asLong());
        assertEquals("OTHER", moved.path("wasteType").asText());
        var ledger = ok(admin.get("device/history-page?projectId=13201&deviceId=" + device)).path("list").get(0);
        assertFalse(ledger.path("validTo").isNull());
        assertEquals(grant, ledger.path("sourceGrantId").asLong());
    }
}
