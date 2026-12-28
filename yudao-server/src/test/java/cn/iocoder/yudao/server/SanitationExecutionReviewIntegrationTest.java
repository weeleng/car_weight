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
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "ENG002G27_HTTP_TEST", matches = "enabled")
class SanitationExecutionReviewIntegrationTest {
    static final long TENANT = 2701L;
    static final long PROJECT = 27101L;
    static final long VEHICLE = 27501L;
    static final long AREA = 29701L;
    static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 1, 0, 0);
    private static final DateTimeFormatter UTC_MILLIS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void vehicleAndTaskReviewAreNominalAndKeepTaskOriginSeparate() throws Exception {
        String token = login(27001, TENANT);
        JsonNode vehicle = ok(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10))));
        assertEquals("VEHICLE", vehicle.path("mode").asText());
        assertEquals("EXPLICIT", vehicle.path("timeBasis").asText());
        assertEquals("G27-NOMINAL-CONTINUITY-V1", vehicle.path("ruleVersion").asText());
        assertEquals("NOMINAL_OBSERVATIONS_ONLY", vehicle.path("interpretation").asText());
        assertTrue(vehicle.path("completeForSnapshot").asBoolean());
        assertEquals("27601", vehicle.path("histories").get(0).path("historyId").asText());
        assertEquals(1, vehicle.path("versions").get(0).path("version").asInt());
        assertEquals(4, vehicle.path("observations").size());
        assertEquals(1, vehicle.path("candidates").size());
        assertEquals("ENTER_CANDIDATE", vehicle.path("candidates").get(0).path("type").asText());
        assertEquals("O1", vehicle.path("candidates").get(0).path("beforeSupport").get(0).asText());
        assertEquals("O4", vehicle.path("candidates").get(0).path("afterSupport").get(1).asText());
        assertEquals(4, vehicle.path("summary").path("pointCount").asInt());
        assertEquals(4, vehicle.path("summary").path("observationCount").asInt());
        assertTrue(vehicle.path("task").isNull());
        assertTrue(vehicle.path("observations").get(0).path("sources").get(0).path("deviceId").isMissingNode());

        JsonNode task = ok(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                taskBody(28001L, 3, VEHICLE, AREA, T0, T0.plusHours(2), "PLANNED")));
        assertEquals("TASK", task.path("mode").asText());
        assertEquals("28001", task.path("task").path("taskId").asText());
        assertEquals("3", task.path("task").path("taskVersion").asText());
        assertEquals("AVAILABLE", task.path("task").path("origin").path("state").asText());
        assertEquals("29301", task.path("task").path("origin").path("generation").path("generationId").asText());
        assertEquals("29001", task.path("task").path("origin").path("route").path("routeId").asText());
        assertEquals(2, task.path("task").path("origin").path("route").path("points").size());
        assertEquals(1, task.path("task").path("currentPoints").size());
        assertTrue(task.path("task").path("remark").isMissingNode());
        assertEquals(1, task.path("candidates").size());

        JsonNode actual = ok(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                taskBody(28001L, 3, VEHICLE, AREA, T0.plusMinutes(10), T0.plusHours(1), "ACTUAL")));
        assertEquals(0, actual.path("summary").path("pointCount").asInt());
        assertEquals("AVAILABLE", actual.path("task").path("origin").path("state").asText());

        JsonNode manual = ok(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                taskBody(28002L, 1, 27502L, AREA, T0, T0.plusMinutes(10), "EXPLICIT")));
        assertEquals("NO_GENERATION_SOURCE", manual.path("task").path("origin").path("state").asText());
        assertTrue(manual.path("task").path("origin").path("route").isNull());

        JsonNode oldVersion = ok(exchange(TENANT, token,
                "/sanitation/geofence/version?projectId=27101&geofenceId=29701&version=1", null));
        assertEquals("G27 主服务区", oldVersion.path("areaName").asText());
    }

    @Test
    void strictJsonAndWindowBoundsRejectWithNullData() throws Exception {
        String token = login(27001, TENANT);
        Map<String, Object> valid = vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10));
        Map<String, Object> unknown = new LinkedHashMap<>(valid); unknown.put("tenantId", "2701");
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution", unknown));
        Map<String, Object> numeric = new LinkedHashMap<>(valid); numeric.put("projectId", 27101);
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution", numeric));
        Map<String, Object> vehicleTask = new LinkedHashMap<>(valid); vehicleTask.put("taskId", "28001");
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution", vehicleTask));
        Map<String, Object> wrongBasis = new LinkedHashMap<>(valid); wrongBasis.put("timeBasis", "PLANNED");
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution", wrongBasis));
        Map<String, Object> future = vehicleBody(VEHICLE, AREA, LocalDateTime.of(2099, 1, 1, 0, 0),
                LocalDateTime.of(2099, 1, 1, 0, 10));
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution", future));
        Map<String, Object> over24h = vehicleBody(VEHICLE, AREA, T0, T0.plusHours(24).plusSeconds(1));
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution", over24h));
        String validRaw = JSON.writeValueAsString(valid);
        denied400(exchangeRaw(TENANT, token, "/sanitation/geofence/verify/execution",
                validRaw.replace("\"mode\":\"VEHICLE\"", "\"mode\":\"VEHICLE\",\"mode\":\"TASK\"")));
        denied400(exchangeRaw(TENANT, token, "/sanitation/geofence/verify/execution", validRaw + " {}"));
        Map<String, Object> nullId = new LinkedHashMap<>(valid); nullId.put("projectId", null);
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution", nullId));

        Map<String, Object> exactly24h = vehicleBody(VEHICLE, AREA, T0, T0.plusHours(24));
        assertEquals(0, exchange(TENANT, token, "/sanitation/geofence/verify/execution", exactly24h)
                .path("code").asInt(-1));
    }

    @Test
    void realTrackAndRejectedLimitsAreRejectedWithoutPartialData() throws Exception {
        long vehicleId = uniqueId();
        long historyId = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            insertVehicleHistory(connection, vehicleId, historyId, PROJECT, T0.minusHours(1), null, 1);
            long idBase = uniqueId();
            long eventBase = uniqueId();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    pointInsertSql())) {
                for (int i = 0; i < 5001; i++) {
                    bindPoint(statement, idBase + i, eventBase + i, PROJECT, vehicleId, historyId,
                            T0.plusSeconds(i), "100.0200000", "20.0050000", "5");
                    statement.addBatch();
                    if ((i + 1) % 500 == 0) statement.executeBatch();
                }
                statement.executeBatch();
            }
            connection.commit();
        }
        try {
            denied400(exchange(TENANT, login(27001, TENANT), "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0, T0.plusHours(5))));
            try (Connection connection = fixtureDatabase(); PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM sanitation_track_point WHERE tenant_id=2701 AND project_id=27101 AND vehicle_id=? LIMIT 1")) {
                statement.setLong(1, vehicleId);
                assertEquals(1, statement.executeUpdate());
            }
            JsonNode accepted = ok(exchange(TENANT, login(27001, TENANT), "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0, T0.plusHours(5))));
            assertEquals(5000, accepted.path("summary").path("pointCount").asInt());
            assertEquals(5000, accepted.path("summary").path("outsideCount").asInt());

            try (Connection connection = fixtureDatabase()) {
                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM sanitation_track_point WHERE tenant_id=2701 AND project_id=27101 AND vehicle_id=?")) {
                    statement.setLong(1, vehicleId);
                    statement.executeUpdate();
                }
                long inboxEventBase = uniqueId();
                connection.setAutoCommit(false);
                try (PreparedStatement statement = connection.prepareStatement(inboxInsertSql())) {
                    for (int i = 0; i < 5001; i++) {
                        bindInbox(statement, inboxEventBase + i, PROJECT, vehicleId, T0.plusSeconds(i + 1),
                                T0.plusSeconds(i + 2), "INVALID_FIX");
                        statement.addBatch();
                        if ((i + 1) % 500 == 0) statement.executeBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
            }
            denied400(exchange(TENANT, login(27001, TENANT), "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0, T0.plusHours(5))));
            try (Connection connection = fixtureDatabase(); PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM sanitation_track_inbox WHERE tenant_id=2701 AND project_id=27101 AND vehicle_id=? LIMIT 1")) {
                statement.setLong(1, vehicleId);
                assertEquals(1, statement.executeUpdate());
            }
            JsonNode rejected = ok(exchange(TENANT, login(27001, TENANT), "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0, T0.plusHours(5))));
            assertEquals(5000, rejected.path("diagnostics").size());
            assertEquals(5000, rejected.path("summary").path("diagnosticCount").asInt());
            assertEquals(0, rejected.path("summary").path("enterCandidateCount").asInt());
            assertEquals(0, rejected.path("summary").path("exitCandidateCount").asInt());
        } finally {
            cleanupVehicle(vehicleId);
        }
    }

    @Test
    void realLatePointAndRejectedDiagnosticChangeARequery() throws Exception {
        long vehicleId = uniqueId();
        long historyId = uniqueId();
        SourceIdentity source = newSourceIdentity();
        try (Connection connection = fixtureDatabase()) {
            insertVehicleHistory(connection, vehicleId, historyId, PROJECT, T0.minusHours(1), null, 1);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0,
                    "100.0200000", "20.0050000", "5", source);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0.plusMinutes(1),
                    "100.0200000", "20.0050000", "5", source);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0.plusMinutes(2),
                    "100.0050000", "20.0050000", "5", source);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0.plusMinutes(3),
                    "100.0050000", "20.0050000", "5", source);
        }
        try {
            JsonNode first = ok(exchange(TENANT, login(27001, TENANT), "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0, T0.plusMinutes(10))));
            assertEquals(1, first.path("candidates").size());
            try (Connection connection = fixtureDatabase()) {
                insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0.plusMinutes(4),
                        "100.0050000", "20.0050000", "5", source);
            }
            JsonNode second = ok(exchange(TENANT, login(27001, TENANT), "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0, T0.plusMinutes(10))));
            assertEquals(5, second.path("summary").path("observationCount").asInt());
            try (Connection connection = fixtureDatabase()) {
                insertInbox(connection, uniqueId(), PROJECT, vehicleId, T0.plusSeconds(90), T0.plusSeconds(91),
                        "INVALID_FIX");
            }
            JsonNode third = ok(exchange(TENANT, login(27001, TENANT), "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0, T0.plusMinutes(10))));
            assertEquals(1, third.path("diagnostics").size());
            assertEquals(0, third.path("candidates").size());
            assertTrue(third.path("summary").path("diagnosticCount").asInt() == 1);
        } finally {
            cleanupVehicle(vehicleId);
        }
    }

    @Test
    void realVersionAndHistoryBoundariesUseTheSelectedTime() throws Exception {
        long areaId = uniqueId();
        long areaVersion1 = uniqueId();
        long areaVersion2 = uniqueId();
        long vehicleId = uniqueId();
        long history1 = uniqueId();
        long history2 = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            insertDynamicArea(connection, areaId, PROJECT, "G27D" + areaId, List.of(
                    new VersionFixture(areaVersion1, 1, 1, T0.minusHours(1), T0.plusMinutes(2)),
                    new VersionFixture(areaVersion2, 2, 1, T0.plusMinutes(2), null)));
            insertDynamicVehicleHistory(connection, vehicleId, history1, PROJECT, T0.minusHours(1), T0.plusMinutes(2), 1);
            insertVehicleHistory(connection, vehicleId, history2, PROJECT, T0.plusMinutes(2), null, 2);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, history1, T0,
                    "100.0200000", "20.0050000", "5");
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, history1, T0.plusMinutes(1),
                    "100.0200000", "20.0050000", "5");
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, history2, T0.plusMinutes(2),
                    "100.0050000", "20.0050000", "5");
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, history2, T0.plusMinutes(3),
                    "100.0050000", "20.0050000", "5");
        }
        try {
            JsonNode result = ok(exchange(TENANT, login(27001, TENANT), "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, areaId, T0, T0.plusMinutes(10))));
            assertEquals(2, result.path("versions").size());
            assertEquals(2, result.path("histories").size());
            assertEquals(0, result.path("candidates").size());
            assertTrue(result.path("breaks").toString().contains("AREA_VERSION_CHANGED"));
            assertTrue(result.path("breaks").toString().contains("HISTORY_CHANGED"));
            assertTrue(result.path("observations").get(2).path("versionId").asText().equals(Long.toString(areaVersion2)));
        } finally {
            cleanupVehicle(vehicleId);
            cleanupArea(areaId);
        }
    }

    static Map<String, Object> vehicleBody(long vehicle, long area, LocalDateTime from, LocalDateTime to) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mode", "VEHICLE"); body.put("projectId", "27101"); body.put("vehicleId", Long.toString(vehicle));
        body.put("geofenceId", Long.toString(area)); body.put("from", utc(from)); body.put("to", utc(to));
        body.put("timeBasis", "EXPLICIT"); return body;
    }

    static Map<String, Object> taskBody(long task, int version, long vehicle, long area,
                                                LocalDateTime from, LocalDateTime to, String basis) {
        Map<String, Object> body = vehicleBody(vehicle, area, from, to);
        body.put("mode", "TASK"); body.put("taskId", Long.toString(task)); body.put("taskVersion", version);
        body.put("timeBasis", basis); return body;
    }

    static String utc(LocalDateTime value) { return UTC_MILLIS.format(value); }

    static String login(long user, long tenant) throws Exception {
        return loginUsername("g27u" + user, requiredEnv("ENG002G27_USER_" + user), tenant);
    }

    static String loginUsername(String username, String password, long tenant) throws Exception {
        JsonNode reply = exchange(tenant, null, "/system/auth/login", Map.of("username", username, "password", password));
        return ok(reply).path("accessToken").asText();
    }

    static JsonNode exchange(long tenant, String token, String path, Object body) throws Exception {
        return exchangeRaw(tenant, token, path, body == null ? null : JSON.writeValueAsString(body));
    }

    static JsonNode exchangeRaw(long tenant, String token, String path, String body) throws Exception {
        int port = Integer.parseInt(requiredEnv("ENG002G27_HTTP_PORT"));
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/admin-api" + path))
                .timeout(Duration.ofSeconds(60)).header("tenant-id", Long.toString(tenant));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        else builder.GET();
        HttpResponse<String> response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), path + " -> " + response.body());
        return JSON.readTree(response.body());
    }

    static JsonNode ok(JsonNode reply) {
        assertEquals(0, reply.path("code").asInt(-1), reply::toString);
        return reply.path("data");
    }

    static void denied400(JsonNode reply) {
        assertEquals(400, reply.path("code").asInt(), reply::toString);
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode(), reply::toString);
    }

    static long uniqueId() {
        return ThreadLocalRandom.current().nextLong(500_000_000_000L, 900_000_000_000L);
    }

    static Connection database() throws Exception {
        return DriverManager.getConnection(requiredEnv("ENG002G27_DB_URL"),
                requiredEnv("ENG002G27_DB_USER"), requiredEnv("ENG002G27_DB_PASSWORD"));
    }

    static Connection fixtureDatabase() throws Exception {
        return DriverManager.getConnection(requiredEnv("ENG002G27_FIXTURE_DB_URL"),
                requiredEnv("ENG002G27_FIXTURE_DB_USER"), requiredEnv("ENG002G27_FIXTURE_DB_PASSWORD"));
    }

    static Connection rootDatabase() throws Exception {
        return DriverManager.getConnection(requiredEnv("ENG002G27_ROOT_DB_URL"),
                requiredEnv("ENG002G27_ROOT_DB_USER"), requiredEnv("ENG002G27_ROOT_DB_PASSWORD"));
    }

    static void insertVehicleHistory(Connection connection, long vehicle, long history, long project,
                                     LocalDateTime from, LocalDateTime to, int version) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT IGNORE INTO sanitation_vehicle (id,tenant_id,vehicle_code,status) VALUES (?,2701,?,0)")) {
            statement.setLong(1, vehicle); statement.setString(2, "G27D" + vehicle); statement.executeUpdate();
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO sanitation_vehicle_history (id,tenant_id,vehicle_id,project_id,plate_number,waste_type,version,valid_from,valid_to) "
                        + "VALUES (?,2701,?,?,?,'KITCHEN',?,?,?)")) {
            statement.setLong(1, history); statement.setLong(2, vehicle); statement.setLong(3, project);
            statement.setString(4, "G27-" + vehicle); statement.setInt(5, version);
            statement.setObject(6, from); if (to == null) statement.setNull(7, java.sql.Types.TIMESTAMP); else statement.setObject(7, to);
            statement.executeUpdate();
        }
    }

    static void insertDynamicVehicleHistory(Connection connection, long vehicle, long history, long project,
                                            LocalDateTime from, LocalDateTime to, int version) throws Exception {
        insertVehicleHistory(connection, vehicle, history, project, from, to, version);
    }

    static void insertPoint(Connection connection, long id, long eventId, long project, long vehicle,
                            long history, LocalDateTime at, String longitude, String latitude, String accuracy) throws Exception {
        insertPoint(connection, id, eventId, project, vehicle, history, at, longitude, latitude, accuracy,
                newSourceIdentity());
    }

    static void insertPoint(Connection connection, long id, long eventId, long project, long vehicle,
                            long history, LocalDateTime at, String longitude, String latitude, String accuracy,
                            SourceIdentity source) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(pointInsertSql())) {
            bindPoint(statement, id, eventId, project, vehicle, history, at, longitude, latitude, accuracy, source);
            statement.executeUpdate();
        }
    }

    static String pointInsertSql() {
        return "INSERT INTO sanitation_track_point (id,source_event_id,source_sha256,project_id,vehicle_id,"
                + "vehicle_history_id,device_id,installation_id,terminal_id,source_grant_id,plate_number_snapshot,"
                + "waste_type_snapshot,source_kind,captured_at,received_at,longitude,latitude,coordinate_system,"
                + "speed_kmh,heading_deg,accuracy_m,tenant_id) VALUES (?,?,UNHEX(SHA2(?,256)),?,?,?,?,?,?,?,?,"
                + "'KITCHEN',0,?,?,?,?,0,NULL,NULL,?,2701)";
    }

    static void bindPoint(PreparedStatement statement, long id, long eventId, long project, long vehicle,
                          long history, LocalDateTime at, String longitude, String latitude, String accuracy) throws Exception {
        bindPoint(statement, id, eventId, project, vehicle, history, at, longitude, latitude, accuracy,
                newSourceIdentity());
    }

    static void bindPoint(PreparedStatement statement, long id, long eventId, long project, long vehicle,
                          long history, LocalDateTime at, String longitude, String latitude, String accuracy,
                          SourceIdentity source) throws Exception {
        statement.setLong(1, id); statement.setLong(2, eventId); statement.setString(3, "g27-" + eventId);
        statement.setLong(4, project); statement.setLong(5, vehicle); statement.setLong(6, history);
        statement.setLong(7, source.device()); statement.setLong(8, source.installation());
        statement.setLong(9, source.terminal()); statement.setLong(10, source.grant());
        statement.setString(11, "G27-" + vehicle);
        statement.setObject(12, at); statement.setObject(13, at.plusSeconds(1));
        statement.setBigDecimal(14, new BigDecimal(longitude)); statement.setBigDecimal(15, new BigDecimal(latitude));
        statement.setBigDecimal(16, new BigDecimal(accuracy));
    }

    static SourceIdentity newSourceIdentity() {
        return new SourceIdentity(uniqueId(), uniqueId(), uniqueId(), uniqueId());
    }

    static void insertInbox(Connection connection, long eventId, long project, long vehicle,
                            LocalDateTime captured, LocalDateTime received, String reason) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(inboxInsertSql())) {
            bindInbox(statement, eventId, project, vehicle, captured, received, reason); statement.executeUpdate();
        }
    }

    static String inboxInsertSql() {
        return "INSERT INTO sanitation_track_inbox (source_event_id,project_id,vehicle_id,source_kind,"
                + "source_sha256,received_at,captured_at,outcome,reason_code,tenant_id) "
                + "VALUES (?,?,?,0,UNHEX(SHA2(?,256)),?,?,2,?,2701)";
    }

    static void bindInbox(PreparedStatement statement, long eventId, long project, long vehicle,
                          LocalDateTime captured, LocalDateTime received, String reason) throws Exception {
        statement.setLong(1, eventId); statement.setLong(2, project); statement.setLong(3, vehicle);
        statement.setString(4, "inbox-" + eventId); statement.setObject(5, received); statement.setObject(6, captured);
        statement.setString(7, reason);
    }

    static void cleanupVehicle(long vehicle) {
        try (Connection connection = fixtureDatabase()) {
            for (String sql : List.of(
                    "DELETE FROM sanitation_track_point WHERE tenant_id=2701 AND vehicle_id=?",
                    "DELETE FROM sanitation_track_inbox WHERE tenant_id=2701 AND vehicle_id=?",
                    "DELETE FROM sanitation_vehicle_latest_position WHERE tenant_id=2701 AND vehicle_id=?",
                    "DELETE FROM sanitation_vehicle_history WHERE tenant_id=2701 AND vehicle_id=?",
                    "DELETE FROM sanitation_vehicle WHERE tenant_id=2701 AND id=?")) {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setLong(1, vehicle); statement.executeUpdate();
                }
            }
        } catch (Exception ignored) {}
    }

    static void insertDynamicArea(Connection connection, long area, long project, String code,
                                  List<VersionFixture> versions) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO sanitation_geofence (id,project_id,geofence_code,area_type,tenant_id) VALUES (?,?,?,1,2701)")) {
            statement.setLong(1, area); statement.setLong(2, project); statement.setString(3, code); statement.executeUpdate();
        }
        for (VersionFixture version : versions) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO sanitation_geofence_version (id,project_id,geofence_id,version,area_name,area_status,"
                            + "action_type,coordinate_system,vertex_count,polygon_json,source_provider,source_reference,reason,"
                            + "effective_from,actor_user_id,request_id,request_sha256,tenant_id) VALUES (?,?,?,?,?,1,?,1,4,?,"
                            + "'FIELD_SURVEY','G27 fixture','G27 fixture',?,27001,?,?,2701)")) {
                statement.setLong(1, version.id()); statement.setLong(2, project); statement.setLong(3, area);
                statement.setInt(4, version.version()); statement.setString(5, "G27 dynamic " + area);
                statement.setInt(6, version.version() == 1 ? 1 : 2); statement.setString(7, polygon());
                statement.setObject(8, version.from());
                statement.setString(9, UUID.randomUUID().toString()); statement.setString(10, "d".repeat(64));
                statement.executeUpdate();
            }
        }
    }

    static String polygon() {
        return "[[\"100.0000000\",\"20.0000000\"],[\"100.0100000\",\"20.0000000\"],[\"100.0100000\",\"20.0100000\"],[\"100.0000000\",\"20.0100000\"],[\"100.0000000\",\"20.0000000\"]]";
    }

    record VersionFixture(long id, int version, int status, LocalDateTime from, LocalDateTime to) {}
    record SourceIdentity(long device, long installation, long terminal, long grant) {}

    static void cleanupArea(long area) {
        try (Connection connection = fixtureDatabase()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM sanitation_geofence_version WHERE tenant_id=2701 AND geofence_id=?")) {
                statement.setLong(1, area); statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM sanitation_geofence WHERE tenant_id=2701 AND id=?")) {
                statement.setLong(1, area); statement.executeUpdate();
            }
        } catch (Exception ignored) {}
    }

    static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Missing isolated env " + name);
        return value;
    }
}
