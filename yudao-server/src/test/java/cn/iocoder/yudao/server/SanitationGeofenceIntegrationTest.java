package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "ENG002G26_HTTP_TEST", matches = "enabled")
class SanitationGeofenceIntegrationTest {
    static final long TENANT = 2601L;
    static final long PROJECT = 26101L;
    static final long VEHICLE = 26501L;
    static final long PRODUCER = 26301L;
    static final long SERVICE_POINT = 26401L;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void createReviseDisableEnableQueryAndRealVerificationAreAppendOnly() throws Exception {
        String token = login(26001, TENANT);
        String code = uniqueCode();
        String requestId = UUID.randomUUID().toString();
        JsonNode made = ok(exchange(TENANT, token, "/sanitation/geofence/create", createBody(code, requestId)));
        long id = made.path("geofenceId").asLong();
        long versionId1 = made.path("versionId").asLong();
        assertEquals(1, made.path("version").asInt());
        assertEquals("ENABLED", made.path("areaStatus").asText());

        JsonNode page = ok(exchange(TENANT, token, "/sanitation/geofence/page?projectId=26101&pageNo=1&pageSize=20&name=" + code, null));
        assertEquals(1, page.path("total").asInt());
        assertEquals("G26-" + code, page.path("list").get(0).path("latestVersion").path("areaName").asText());
        assertEquals(5, page.path("list").get(0).path("latestVersion").path("polygon").size());
        assertTrue(page.path("list").get(0).path("latestVersion").path("polygon").get(0).get(0).isTextual());

        JsonNode get = ok(exchange(TENANT, token, "/sanitation/geofence/get?projectId=26101&geofenceId=" + id, null));
        assertEquals(code, get.path("code").asText());
        assertEquals("SERVICE_AREA", get.path("areaType").asText());

        var reviseRequest = UUID.randomUUID().toString();
        JsonNode revised = ok(exchange(TENANT, token, "/sanitation/geofence/revise",
                reviseBody(id, 1, reviseRequest, "G26 服务区修订", "100.012")));
        assertEquals(2, revised.path("version").asInt());
        long versionId2 = revised.path("versionId").asLong();
        JsonNode disabled = ok(exchange(TENANT, token, "/sanitation/geofence/disable",
                statusBody(id, 2, UUID.randomUUID().toString(), "G26 停用", "G26 停用")));
        assertEquals(3, disabled.path("version").asInt());
        assertEquals("DISABLED", disabled.path("areaStatus").asText());
        JsonNode enabled = ok(exchange(TENANT, token, "/sanitation/geofence/enable",
                statusBody(id, 3, UUID.randomUUID().toString(), "G26 启用", "G26 启用")));
        assertEquals(4, enabled.path("version").asInt());
        assertEquals("ENABLED", enabled.path("areaStatus").asText());
        setSyntheticPointNow();

        JsonNode history = ok(exchange(TENANT, token,
                "/sanitation/geofence/history?projectId=26101&geofenceId=" + id + "&pageNo=1&pageSize=10", null));
        assertEquals(4, history.path("total").asInt());
        assertEquals(List.of(4, 3, 2, 1), history.path("list").findValuesAsText("version").stream().map(Integer::parseInt).toList());
        assertEquals("REVISE", history.path("list").get(2).path("actionType").asText());
        assertEquals(4, queryLong("SELECT COUNT(*) FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id));
        assertEquals(versionId1, queryLong("SELECT id FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id + " AND version=1"));
        assertEquals(versionId2, queryLong("SELECT id FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id + " AND version=2"));

        JsonNode latest = ok(exchange(TENANT, token, "/sanitation/geofence/verify/latest",
                verifyLatest(id, 4, VEHICLE)));
        assertEquals("LATEST", latest.path("mode").asText());
        assertEquals("NOMINAL_POINT_RELATION", latest.path("interpretation").asText());
        assertEquals("INSIDE", latest.path("items").get(0).path("result").asText());
        assertEquals("FRESH", latest.path("items").get(0).path("source").path("positionState").asText());
        JsonNode location = ok(exchange(TENANT, token, "/sanitation/geofence/verify/location",
                verifyLocation(id, 4, "PRODUCER", PRODUCER, null)));
        assertEquals("INSIDE", location.path("items").get(0).path("result").asText());
        assertEquals("LOCATION", location.path("mode").asText());
        JsonNode point = ok(exchange(TENANT, token, "/sanitation/geofence/verify/location",
                verifyLocation(id, 4, "SERVICE_POINT", PRODUCER, SERVICE_POINT)));
        assertEquals("INSIDE", point.path("items").get(0).path("result").asText());

        Instant effective = Instant.parse(enabled.path("effectiveFrom").asText());
        JsonNode historyVerify = ok(exchange(TENANT, token, "/sanitation/geofence/verify/history",
                verifyHistory(id, 4, effective.minusSeconds(120).toString(), effective.toString(), null, 100)));
        assertEquals("HISTORY", historyVerify.path("mode").asText());
        assertTrue(historyVerify.path("items").isArray());
        assertEquals(historyVerify.path("items").size(), historyVerify.path("summary").path("total").asInt());
    }

    @Test
    void latestCapturedAtMustMatchTheSelectedVersionInterval() throws Exception {
        String token = login(26001, TENANT);
        JsonNode area = createArea(TENANT, token, uniqueCode());
        long id = area.path("geofenceId").asLong();
        JsonNode revised = ok(exchange(TENANT, token, "/sanitation/geofence/revise",
                reviseBody(id, 1, UUID.randomUUID().toString(), "G26 修订边界核验", "100.010")));
        Instant version2From = Instant.parse(revised.path("effectiveFrom").asText());

        setSyntheticPointAt(version2From.minusMillis(1));
        JsonNode oldPointV2 = ok(exchange(TENANT, token, "/sanitation/geofence/verify/latest",
                verifyLatest(id, 2, VEHICLE)));
        assertEquals("UNKNOWN", oldPointV2.path("items").get(0).path("result").asText());
        assertEquals("AREA_VERSION_NOT_EFFECTIVE", oldPointV2.path("items").get(0).path("reasonCode").asText());
        assertEquals("FRESH", oldPointV2.path("items").get(0).path("source")
                .path("positionState").asText());
        JsonNode previousVersion = ok(exchange(TENANT, token, "/sanitation/geofence/verify/latest",
                verifyLatest(id, 1, VEHICLE)));
        assertEquals("UNKNOWN", previousVersion.path("items").get(0).path("result").asText());
        assertEquals("AREA_VERSION_NOT_EFFECTIVE", previousVersion.path("items").get(0)
                .path("reasonCode").asText());

        setSyntheticPointNow();
        JsonNode currentPoint = ok(exchange(TENANT, token, "/sanitation/geofence/verify/latest",
                verifyLatest(id, 2, VEHICLE)));
        assertEquals("INSIDE", currentPoint.path("items").get(0).path("result").asText());
    }

    @Test
    void cgcsObjectVerificationRejectsUnsupportedAndMismatchedCrs() throws Exception {
        String token = login(26001, TENANT);
        String code = uniqueCode();
        long areaId = ok(exchange(TENANT, token, "/sanitation/geofence/create",
                createBodyForProject(PROJECT, code, UUID.randomUUID().toString(), "CGCS2000")))
                .path("geofenceId").asLong();

        long cgcsProducer = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            insertProducer(connection, cgcsProducer, PROJECT, "CGCS");
            insertProducerLocation(connection, uniqueId(), PROJECT, cgcsProducer, 2,
                    "100.0050000", "20.0050000");
        }
        JsonNode sameCrs = ok(exchange(TENANT, token, "/sanitation/geofence/verify/location",
                verifyLocation(areaId, 1, "PRODUCER", cgcsProducer, null)));
        assertEquals("INSIDE", sameCrs.path("items").get(0).path("result").asText());
        assertEquals("DECLARED_ACCURACY", sameCrs.path("items").get(0).path("quality").asText());
        assertEquals("CGCS2000", sameCrs.path("items").get(0).path("source")
                .path("coordinateSystem").asText());

        JsonNode mismatch = ok(exchange(TENANT, token, "/sanitation/geofence/verify/location",
                verifyLocation(areaId, 1, "PRODUCER", PRODUCER, null)));
        assertEquals("UNKNOWN", mismatch.path("items").get(0).path("result").asText());
        assertEquals("CRS_MISMATCH", mismatch.path("items").get(0).path("reasonCode").asText());

        long unsupportedProducer = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            insertProducer(connection, unsupportedProducer, PROJECT, "GCJ");
            insertProducerLocation(connection, uniqueId(), PROJECT, unsupportedProducer, 3,
                    "100.0050000", "20.0050000");
        }
        JsonNode unsupported = ok(exchange(TENANT, token, "/sanitation/geofence/verify/location",
                verifyLocation(areaId, 1, "PRODUCER", unsupportedProducer, null)));
        assertEquals("UNKNOWN", unsupported.path("items").get(0).path("result").asText());
        assertEquals("UNSUPPORTED_CRS", unsupported.path("items").get(0).path("reasonCode").asText());
    }

    @Test
    void historyMatchesVersionBoundariesAndVerificationPreservesBusinessFacts() throws Exception {
        String token = login(26001, TENANT);
        JsonNode created = createArea(TENANT, token, uniqueCode());
        long areaId = created.path("geofenceId").asLong();
        Instant version1From = Instant.parse(created.path("effectiveFrom").asText());
        JsonNode revised = ok(exchange(TENANT, token, "/sanitation/geofence/revise",
                reviseBody(areaId, 1, UUID.randomUUID().toString(), "G26 边界修订", "100.010")));
        Instant version2From = Instant.parse(revised.path("effectiveFrom").asText());
        assertTrue(version2From.isAfter(version1From));

        long vehicleId = uniqueId();
        long historyId = uniqueId();
        long eventBeforeV1 = uniqueId();
        long eventAtV1 = uniqueId();
        long eventBeforeV2 = uniqueId();
        long eventAtV2 = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            insertVehicleHistory(connection, historyId, vehicleId, PROJECT,
                    version1From.minus(1, ChronoUnit.HOURS), null);
            insertPoint(connection, uniqueId(), eventBeforeV1, PROJECT, vehicleId, historyId,
                    version1From.minusMillis(1), "100.0050000", "20.0050000");
            insertPoint(connection, uniqueId(), eventAtV1, PROJECT, vehicleId, historyId,
                    version1From, "100.0050000", "20.0050000");
            insertPoint(connection, uniqueId(), eventBeforeV2, PROJECT, vehicleId, historyId,
                    version2From.minusMillis(1), "100.0050000", "20.0050000");
            insertPoint(connection, uniqueId(), eventAtV2, PROJECT, vehicleId, historyId,
                    version2From, "100.0050000", "20.0050000");
        }
        Instant to = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String from = version1From.minusMillis(1).toString();
        Map<String, String> before = factState();

        JsonNode version1 = ok(exchange(TENANT, token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(PROJECT, vehicleId, areaId, 1, from, to.toString(), null, 100)));
        Map<String, JsonNode> version1Items = itemsByEvent(version1);
        assertEquals(4, version1Items.size());
        assertHistoryResult(version1Items.get(Long.toString(eventBeforeV1)),
                "UNKNOWN", "AREA_VERSION_NOT_EFFECTIVE");
        assertHistoryResult(version1Items.get(Long.toString(eventAtV1)), "INSIDE", null);
        assertHistoryResult(version1Items.get(Long.toString(eventBeforeV2)), "INSIDE", null);
        assertHistoryResult(version1Items.get(Long.toString(eventAtV2)),
                "UNKNOWN", "AREA_VERSION_NOT_EFFECTIVE");

        JsonNode version2 = ok(exchange(TENANT, token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(PROJECT, vehicleId, areaId, 2, from, to.toString(), null, 100)));
        Map<String, JsonNode> version2Items = itemsByEvent(version2);
        assertEquals(4, version2Items.size());
        assertHistoryResult(version2Items.get(Long.toString(eventBeforeV1)),
                "UNKNOWN", "AREA_VERSION_NOT_EFFECTIVE");
        assertHistoryResult(version2Items.get(Long.toString(eventAtV1)),
                "UNKNOWN", "AREA_VERSION_NOT_EFFECTIVE");
        assertHistoryResult(version2Items.get(Long.toString(eventBeforeV2)),
                "UNKNOWN", "AREA_VERSION_NOT_EFFECTIVE");
        assertHistoryResult(version2Items.get(Long.toString(eventAtV2)), "INSIDE", null);

        JsonNode latest = ok(exchange(TENANT, token, "/sanitation/geofence/verify/latest",
                verifyLatestForProject(PROJECT, areaId, 2, vehicleId)));
        assertEquals("NO_VALID_POSITION", latest.path("items").get(0).path("reasonCode").asText());
        JsonNode location = ok(exchange(TENANT, token, "/sanitation/geofence/verify/location",
                verifyLocation(areaId, 2, "PRODUCER", PRODUCER, null)));
        assertEquals("INSIDE", location.path("items").get(0).path("result").asText());

        assertEquals(before, factState(), "G26 verification must not mutate any sanitation business table");
    }

    @Test
    void transferredVehicleHistoryRemainsBoundToItsProject() throws Exception {
        long project1UserId = insertIsolatedProjectUser(PROJECT);
        String project1Token = loginUsername("g26iso" + project1UserId,
                requiredEnv("ENG002G26_USER_26001"), TENANT);
        String project2Token = login(26011, TENANT);
        long area1 = ok(exchange(TENANT, project1Token, "/sanitation/geofence/create",
                createBodyForProject(PROJECT, uniqueCode(), UUID.randomUUID().toString(), "WGS84")))
                .path("geofenceId").asLong();
        long area2 = ok(exchange(TENANT, project2Token, "/sanitation/geofence/create",
                createBodyForProject(26102, uniqueCode(), UUID.randomUUID().toString(), "WGS84")))
                .path("geofenceId").asLong();

        Instant transfer = Instant.now().minusSeconds(60).truncatedTo(ChronoUnit.MILLIS);
        long vehicleId = uniqueId();
        long history1 = uniqueId();
        long history2 = uniqueId();
        long event1 = uniqueId();
        long event2 = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            insertVehicleHistory(connection, history1, vehicleId, PROJECT,
                    transfer.minus(1, ChronoUnit.HOURS), transfer);
            insertVehicleHistory(connection, history2, vehicleId, 26102, transfer, null);
            insertPoint(connection, uniqueId(), event1, PROJECT, vehicleId, history1,
                    transfer.minusSeconds(1), "100.0050000", "20.0050000");
            insertPoint(connection, uniqueId(), event2, 26102, vehicleId, history2,
                    transfer.plusSeconds(1), "100.0050000", "20.0050000");
        }

        JsonNode beforeTransfer = ok(exchange(TENANT, project1Token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(PROJECT, vehicleId, area1, 1,
                        transfer.minusSeconds(2).toString(), transfer.toString(), null, 100)));
        assertEquals(List.of(Long.toString(event1)), eventIds(beforeTransfer));
        JsonNode afterTransfer = ok(exchange(TENANT, project2Token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(26102, vehicleId, area2, 1,
                        transfer.toString(), transfer.plusSeconds(2).toString(), null, 100)));
        assertEquals(List.of(Long.toString(event2)), eventIds(afterTransfer));

        denied(exchange(TENANT, project1Token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(26102, vehicleId, area2, 1,
                        transfer.toString(), transfer.plusSeconds(2).toString(), null, 100)));
        denied(exchange(TENANT, project2Token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(PROJECT, vehicleId, area1, 1,
                        transfer.minusSeconds(2).toString(), transfer.toString(), null, 100)));
        denied(exchange(TENANT, project1Token, "/sanitation/geofence/verify/latest",
                verifyLatestForProject(PROJECT, area1, 1, vehicleId)));
        JsonNode current = ok(exchange(TENANT, project2Token, "/sanitation/geofence/verify/latest",
                verifyLatestForProject(26102, area2, 1, vehicleId)));
        assertEquals("NO_VALID_POSITION", current.path("items").get(0).path("reasonCode").asText());
    }

    @Test
    void historyPaginationIsStableAndLatePointAppearsOnRequery() throws Exception {
        String token = login(26001, TENANT);
        long areaId = createArea(TENANT, token, uniqueCode()).path("geofenceId").asLong();
        Instant base = Instant.now().minusSeconds(120).truncatedTo(ChronoUnit.MILLIS);

        long pagedVehicle = uniqueId();
        long pagedHistory = uniqueId();
        long event1 = uniqueId();
        long event2 = event1 + 1;
        long event3 = event1 + 2;
        Instant sameCapture = base.plusSeconds(30);
        try (Connection connection = fixtureDatabase()) {
            insertVehicleHistory(connection, pagedHistory, pagedVehicle, PROJECT,
                    base.minusSeconds(30), null);
            for (long event : List.of(event1, event2, event3)) {
                insertPoint(connection, uniqueId(), event, PROJECT, pagedVehicle, pagedHistory,
                        sameCapture, "100.0050000", "20.0050000");
            }
        }
        JsonNode firstPage = ok(exchange(TENANT, token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(PROJECT, pagedVehicle, areaId, 1,
                        base.plusSeconds(29).toString(), base.plusSeconds(31).toString(), null, 2)));
        assertEquals(List.of(Long.toString(event1), Long.toString(event2)), eventIds(firstPage));
        String cursor = firstPage.path("nextCursor").asText();
        assertFalse(cursor.isBlank());
        JsonNode secondPage = ok(exchange(TENANT, token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(PROJECT, pagedVehicle, areaId, 1,
                        base.plusSeconds(29).toString(), base.plusSeconds(31).toString(), cursor, 2)));
        assertEquals(List.of(Long.toString(event3)), eventIds(secondPage));
        assertTrue(secondPage.path("nextCursor").isNull());
        JsonNode repeatedSecondPage = ok(exchange(TENANT, token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(PROJECT, pagedVehicle, areaId, 1,
                        base.plusSeconds(29).toString(), base.plusSeconds(31).toString(), cursor, 2)));
        assertEquals(eventIds(secondPage), eventIds(repeatedSecondPage));

        long lateVehicle = uniqueId();
        long lateHistory = uniqueId();
        long lateEvent1 = uniqueId();
        long lateEvent2 = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            insertVehicleHistory(connection, lateHistory, lateVehicle, PROJECT,
                    base.minusSeconds(30), null);
            insertPoint(connection, uniqueId(), lateEvent1, PROJECT, lateVehicle, lateHistory,
                    base.plusSeconds(10), "100.0050000", "20.0050000");
        }
        JsonNode beforeLate = ok(exchange(TENANT, token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(PROJECT, lateVehicle, areaId, 1,
                        base.toString(), base.plusSeconds(50).toString(), null, 100)));
        assertEquals(List.of(Long.toString(lateEvent1)), eventIds(beforeLate));
        try (Connection connection = fixtureDatabase()) {
            insertPoint(connection, uniqueId(), lateEvent2, PROJECT, lateVehicle, lateHistory,
                    base.plusSeconds(20), "100.0050000", "20.0050000");
        }
        JsonNode afterLate = ok(exchange(TENANT, token, "/sanitation/geofence/verify/history",
                verifyHistoryForVehicle(PROJECT, lateVehicle, areaId, 1,
                        base.toString(), base.plusSeconds(50).toString(), null, 100)));
        assertEquals(List.of(Long.toString(lateEvent1), Long.toString(lateEvent2)), eventIds(afterLate));
    }

    @Test
    void replayConflictAndMalformedRequestsNeverAddRows() throws Exception {
        String token = login(26001, TENANT);
        String code = uniqueCode();
        String requestId = UUID.randomUUID().toString();
        Map<String, Object> body = createBody(code, requestId);
        JsonNode first = ok(exchange(TENANT, token, "/sanitation/geofence/create", body));
        long id = first.path("geofenceId").asLong();
        long before = queryLong("SELECT COUNT(*) FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id);
        JsonNode replay = ok(exchange(TENANT, token, "/sanitation/geofence/create", body));
        assertEquals(first.path("versionId").asText(), replay.path("versionId").asText());
        assertEquals(before, queryLong("SELECT COUNT(*) FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id));
        Map<String, Object> wrongAction = reviseBody(id, 1, requestId, "wrong action", "100.011");
        denied(exchange(TENANT, token, "/sanitation/geofence/revise", wrongAction));
        assertEquals(before, queryLong("SELECT COUNT(*) FROM sanitation_geofence_version WHERE tenant_id=2601 AND project_id=26101 AND geofence_id=" + id));

        Map<String, Object> malformed = new LinkedHashMap<>(createBody(uniqueCode(), UUID.randomUUID().toString()));
        malformed.put("unknown", 1);
        denied(exchange(TENANT, token, "/sanitation/geofence/create", malformed));
        assertNotEquals(0, exchange(TENANT, token, "/sanitation/geofence/create", malformed).path("code").asInt());
        denied(exchange(TENANT, token, "/sanitation/geofence/get?projectId=26101&geofenceId=99999999", null));
    }

    static JsonNode createArea(long tenant, String token, String code) throws Exception {
        return ok(exchange(tenant, token, "/sanitation/geofence/create", createBody(code, UUID.randomUUID().toString())));
    }

    static String uniqueCode() { return "G26IT" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(); }

    static Map<String, Object> createBody(String code, String requestId) {
        return createBodyForProject(PROJECT, code, requestId, "WGS84");
    }

    static Map<String, Object> createBodyForProject(long project, String code, String requestId,
                                                     String coordinateSystem) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", Long.toString(project)); body.put("code", code); body.put("areaType", "SERVICE_AREA");
        body.put("expectedVersion", 0); body.put("requestId", requestId); body.put("reason", "G26 创建");
        Map<String, Object> shape = shape(); shape.put("name", "G26-" + code);
        shape.put("coordinateSystem", coordinateSystem);
        body.put("shape", shape); return body;
    }

    static Map<String, Object> reviseBody(long id, int expected, String requestId, String name, String east) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", "26101"); body.put("geofenceId", Long.toString(id));
        body.put("expectedVersion", expected); body.put("requestId", requestId); body.put("reason", "G26 修改");
        Map<String, Object> shape = shape(); shape.put("name", name);
        shape.put("vertices", vertices(east)); body.put("shape", shape); return body;
    }

    static Map<String, Object> statusBody(long id, int expected, String requestId, String action, String reason) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", "26101"); body.put("geofenceId", Long.toString(id));
        body.put("expectedVersion", expected); body.put("requestId", requestId); body.put("reason", reason);
        return body;
    }

    static Map<String, Object> verifyLatest(long id, int version, long vehicle) {
        return verifyLatestForProject(PROJECT, id, version, vehicle);
    }

    static Map<String, Object> verifyLatestForProject(long project, long id, int version, long vehicle) {
        return Map.of("projectId", Long.toString(project), "geofenceId", Long.toString(id), "version", version,
                "vehicleId", Long.toString(vehicle));
    }

    static Map<String, Object> verifyLocation(long id, int version, String type, long producer, Long point) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", "26101"); body.put("geofenceId", Long.toString(id)); body.put("version", version);
        body.put("type", type); body.put("producerId", Long.toString(producer)); body.put("servicePointId", point == null ? null : Long.toString(point));
        return body;
    }

    static Map<String, Object> verifyHistory(long id, int version, String from, String to, String cursor, int limit) {
        return verifyHistoryForVehicle(PROJECT, VEHICLE, id, version, from, to, cursor, limit);
    }

    static Map<String, Object> verifyHistoryForVehicle(long project, long vehicle, long id, int version,
                                                       String from, String to, String cursor, int limit) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", Long.toString(project)); body.put("geofenceId", Long.toString(id)); body.put("version", version);
        body.put("vehicleId", Long.toString(vehicle)); body.put("from", from); body.put("to", to);
        if (cursor != null) body.put("cursor", cursor); body.put("limit", limit); return body;
    }

    static Map<String, Object> shape() {
        Map<String, Object> shape = new LinkedHashMap<>();
        shape.put("name", "G26 服务区"); shape.put("coordinateSystem", "WGS84"); shape.put("vertices", vertices("100.010"));
        shape.put("sourceProvider", "FIELD_SURVEY"); shape.put("sourceReference", "G26 项目资料"); return shape;
    }

    static List<List<String>> vertices(String east) {
        return List.of(List.of("100.0000000", "20.0000000"), List.of(east, "20.0000000"),
                List.of(east, "20.0100000"), List.of("100.0000000", "20.0100000"));
    }

    static String login(long user, long tenant) throws Exception {
        return loginUsername("g26u" + user, requiredEnv("ENG002G26_USER_" + user), tenant);
    }

    static String loginUsername(String username, String password, long tenant) throws Exception {
        JsonNode reply = exchange(tenant, null, "/system/auth/login", Map.of("username", username,
                "password", password));
        return ok(reply).path("accessToken").asText();
    }

    static JsonNode exchange(long tenant, String token, String path, Object body) throws Exception {
        int port = Integer.parseInt(requiredEnv("ENG002G26_HTTP_PORT"));
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/admin-api" + path))
                .timeout(Duration.ofSeconds(45)).header("tenant-id", Long.toString(tenant));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        else builder.GET();
        var response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), path + " -> " + response.body());
        return JSON.readTree(response.body());
    }

    static JsonNode ok(JsonNode reply) {
        assertEquals(0, reply.path("code").asInt(-1), reply::toString);
        return reply.path("data");
    }

    static void denied(JsonNode reply) {
        assertNotEquals(0, reply.path("code").asInt(-1), reply::toString);
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode(), reply::toString);
    }

    static long queryLong(String sql) throws Exception {
        try (Connection connection = database(); PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            return result.getLong(1);
        }
    }

    static Connection database() throws Exception {
        return DriverManager.getConnection(requiredEnv("ENG002G26_DB_URL"),
                requiredEnv("ENG002G26_DB_USER"), requiredEnv("ENG002G26_DB_PASSWORD"));
    }

    static Connection fixtureDatabase() throws Exception {
        return DriverManager.getConnection(requiredEnv("ENG002G26_FIXTURE_DB_URL"),
                requiredEnv("ENG002G26_FIXTURE_DB_USER"), requiredEnv("ENG002G26_FIXTURE_DB_PASSWORD"));
    }

    static void setSyntheticPointNow() throws Exception {
        try (Connection connection = fixtureDatabase();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE sanitation_track_point SET captured_at=UTC_TIMESTAMP(3), received_at=UTC_TIMESTAMP(3) "
                             + "WHERE tenant_id=2601 AND project_id=26101 AND id=27201")) {
            assertEquals(1, statement.executeUpdate());
        }
    }

    static void setSyntheticPointBeforeVersion() throws Exception {
        try (Connection connection = fixtureDatabase();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE sanitation_track_point SET captured_at=UTC_TIMESTAMP(3)-INTERVAL 5 SECOND, "
                             + "received_at=UTC_TIMESTAMP(3) WHERE tenant_id=2601 AND project_id=26101 AND id=27201")) {
            assertEquals(1, statement.executeUpdate());
        }
    }

    static void setSyntheticPointAt(Instant capturedAt) throws Exception {
        try (Connection connection = fixtureDatabase();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE sanitation_track_point SET captured_at=?, received_at=? "
                             + "WHERE tenant_id=2601 AND project_id=26101 AND id=27201")) {
            LocalDateTime utc = LocalDateTime.ofInstant(capturedAt, ZoneOffset.UTC);
            statement.setObject(1, utc);
            statement.setObject(2, utc);
            assertEquals(1, statement.executeUpdate());
        }
    }

    private static long uniqueId() {
        return ThreadLocalRandom.current().nextLong(500_000_000_000L, 900_000_000_000L);
    }

    private static void insertVehicleHistory(Connection connection, long historyId, long vehicleId,
                                             long projectId, Instant validFrom, Instant validTo) throws Exception {
        if (queryLong(connection,
                "SELECT COUNT(*) FROM sanitation_vehicle WHERE tenant_id=2601 AND id=" + vehicleId) == 0) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO sanitation_vehicle (id,tenant_id,vehicle_code,status) VALUES (?,2601,?,0)")) {
                statement.setLong(1, vehicleId);
                statement.setString(2, "G26FIX" + vehicleId);
                assertEquals(1, statement.executeUpdate());
            }
        }
        long version = queryLong(connection,
                "SELECT COALESCE(MAX(version),0)+1 FROM sanitation_vehicle_history "
                        + "WHERE tenant_id=2601 AND vehicle_id=" + vehicleId);
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO sanitation_vehicle_history (id,tenant_id,vehicle_id,project_id,plate_number,waste_type,"
                        + "version,valid_from,valid_to) VALUES (?,2601,?,?,?,?,?,?,?)")) {
            statement.setLong(1, historyId);
            statement.setLong(2, vehicleId);
            statement.setLong(3, projectId);
            statement.setString(4, "G26-" + vehicleId);
            statement.setString(5, "KITCHEN");
            statement.setLong(6, version);
            statement.setObject(7, utcDateTime(validFrom));
            if (validTo == null) statement.setNull(8, Types.TIMESTAMP);
            else statement.setObject(8, utcDateTime(validTo));
            assertEquals(1, statement.executeUpdate());
        }
    }

    private static long insertIsolatedProjectUser(long projectId) throws Exception {
        long userId = uniqueId();
        long userRoleId = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO system_users (id,username,password,nickname,dept_id,status,tenant_id) "
                            + "SELECT ?,?,password,?,36821,0,2601 FROM system_users WHERE id=26001")) {
                statement.setLong(1, userId);
                statement.setString(2, "g26iso" + userId);
                statement.setString(3, "G26 隔离项目用户" + userId);
                assertEquals(1, statement.executeUpdate());
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO system_user_role (id,user_id,role_id,tenant_id) VALUES (?,?,36601,2601)")) {
                statement.setLong(1, userRoleId);
                statement.setLong(2, userId);
                assertEquals(1, statement.executeUpdate());
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO sanitation_project_user (tenant_id,project_id,user_id,access_role,version,valid_from) "
                            + "VALUES (2601,?,?,1,1,'2025-01-01 00:00:00.000')")) {
                statement.setLong(1, projectId);
                statement.setLong(2, userId);
                assertEquals(1, statement.executeUpdate());
            }
        }
        return userId;
    }

    private static void insertPoint(Connection connection, long id, long sourceEventId, long projectId,
                                    long vehicleId, long historyId, Instant capturedAt,
                                    String longitude, String latitude) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO sanitation_track_point (id,source_event_id,source_sha256,project_id,vehicle_id,"
                        + "vehicle_history_id,device_id,installation_id,terminal_id,source_grant_id,"
                        + "plate_number_snapshot,waste_type_snapshot,source_kind,captured_at,received_at,"
                        + "longitude,latitude,coordinate_system,speed_kmh,heading_deg,accuracy_m,tenant_id) "
                        + "VALUES (?,?,UNHEX(SHA2(?,256)),?,?,?,?,?,?,?,?,?,0,?,?,?,?,0,NULL,NULL,5.000,2601)")) {
            statement.setLong(1, id);
            statement.setLong(2, sourceEventId);
            statement.setString(3, "g26-fix-" + sourceEventId);
            statement.setLong(4, projectId);
            statement.setLong(5, vehicleId);
            statement.setLong(6, historyId);
            statement.setLong(7, uniqueId());
            statement.setLong(8, uniqueId());
            statement.setLong(9, uniqueId());
            statement.setLong(10, uniqueId());
            statement.setString(11, "G26-" + vehicleId);
            statement.setString(12, "KITCHEN");
            statement.setObject(13, utcDateTime(capturedAt));
            statement.setObject(14, utcDateTime(capturedAt));
            statement.setBigDecimal(15, new BigDecimal(longitude));
            statement.setBigDecimal(16, new BigDecimal(latitude));
            assertEquals(1, statement.executeUpdate());
        }
    }

    private static void insertProducer(Connection connection, long producerId, long projectId,
                                       String suffix) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO sanitation_producer (id,tenant_id,project_id,producer_code,producer_name,"
                        + "producer_type,status) VALUES (?,2601,?,?,?,'ENTERPRISE',0)")) {
            statement.setLong(1, producerId);
            statement.setLong(2, projectId);
            statement.setString(3, "G26" + suffix + producerId);
            statement.setString(4, "G26 " + suffix + " 主体");
            assertEquals(1, statement.executeUpdate());
        }
    }

    private static void insertProducerLocation(Connection connection, long id, long projectId, long producerId,
                                               int coordinateSystem, String longitude,
                                               String latitude) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO sanitation_producer_location_version (id,tenant_id,project_id,producer_id,version,"
                        + "position_status,longitude,latitude,coordinate_system,source_kind,source_provider,"
                        + "source_reference,accuracy_m,object_name_snapshot,address_snapshot,actor_user_id,"
                        + "acted_at,reason,request_id,request_sha256) "
                        + "VALUES (?,2601,?,?,1,1,?,?,?,1,'FIELD_SURVEY','G26 fixture',5.00,?,NULL,26001,?,"
                        + "'G26 fixture',?,'cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc')")) {
            statement.setLong(1, id);
            statement.setLong(2, projectId);
            statement.setLong(3, producerId);
            statement.setBigDecimal(4, new BigDecimal(longitude));
            statement.setBigDecimal(5, new BigDecimal(latitude));
            statement.setInt(6, coordinateSystem);
            statement.setString(7, "G26 主体" + producerId);
            statement.setObject(8, utcDateTime(Instant.now()));
            statement.setString(9, UUID.randomUUID().toString());
            assertEquals(1, statement.executeUpdate());
        }
    }

    private static long queryLong(Connection connection, String sql) throws Exception {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            assertTrue(result.next());
            return result.getLong(1);
        }
    }

    private static LocalDateTime utcDateTime(Instant value) {
        return LocalDateTime.ofInstant(value, ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS);
    }

    private static Map<String, JsonNode> itemsByEvent(JsonNode response) {
        Map<String, JsonNode> items = new LinkedHashMap<>();
        for (JsonNode item : response.path("items")) {
            items.put(item.path("source").path("eventId").asText(), item);
        }
        return items;
    }

    private static void assertHistoryResult(JsonNode item, String result, String reasonCode) {
        assertNotNull(item);
        assertEquals(result, item.path("result").asText());
        if (reasonCode == null) assertTrue(item.path("reasonCode").isNull(), item.toString());
        else assertEquals(reasonCode, item.path("reasonCode").asText());
    }

    private static List<String> eventIds(JsonNode response) {
        List<String> ids = new ArrayList<>();
        for (JsonNode item : response.path("items")) {
            ids.add(item.path("source").path("eventId").asText());
        }
        return ids;
    }

    private static Map<String, String> factState() throws Exception {
        List<String> tables = new ArrayList<>();
        try (Connection connection = fixtureDatabase();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(
                     "SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE() "
                             + "AND table_type='BASE TABLE' AND table_name LIKE 'sanitation_%' ORDER BY table_name")) {
            while (rows.next()) tables.add(rows.getString(1));
        }
        Map<String, String> state = new LinkedHashMap<>();
        try (Connection connection = fixtureDatabase()) {
            for (String table : tables) {
                long count = queryLong(connection, "SELECT COUNT(*) FROM `" + table + "`");
                try (Statement statement = connection.createStatement();
                     ResultSet checksum = statement.executeQuery("CHECKSUM TABLE `" + table + "`")) {
                    assertTrue(checksum.next());
                    state.put(table, count + ":" + checksum.getString(2));
                }
            }
        }
        return state;
    }

    static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Missing isolated env " + name);
        return value;
    }
}
