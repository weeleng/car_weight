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
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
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
    void realHistoryWindowsAndTransferredVehicleRemainProjectScoped() throws Exception {
        long areaB = uniqueId();
        long areaVersionB = uniqueId();
        long vehicleId = uniqueId();
        long history1 = uniqueId();
        long history2 = uniqueId();
        long futureHistory = uniqueId();
        long historyB = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            insertDynamicArea(connection, areaB, 27102, "G27B" + areaB, List.of(
                    new VersionFixture(areaVersionB, 1, 1, T0.minusHours(1), null)));
            insertVehicleHistory(connection, vehicleId, history1, PROJECT, T0.minusMinutes(10), T0.plusMinutes(2), 1);
            insertVehicleHistory(connection, vehicleId, history2, PROJECT, T0.plusMinutes(2), T0.plusMinutes(5), 2);
            insertVehicleHistory(connection, vehicleId, futureHistory, PROJECT,
                    T0.plusHours(2), T0.plusHours(3), 3);
            insertVehicleHistory(connection, vehicleId, historyB, 27102, T0.plusMinutes(7), null, 4);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, history1, T0,
                    "100.0050000", "20.0050000", "5");
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, history2, T0.plusMinutes(2),
                    "100.0050000", "20.0050000", "5");
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, futureHistory, T0.plusMinutes(3),
                    "100.0050000", "20.0050000", "5");
            insertPoint(connection, uniqueId(), uniqueId(), 27102, vehicleId, historyB, T0.plusMinutes(7),
                    "100.0050000", "20.0050000", "5");
        }
        try {
            String admin = login(27001, TENANT);
            JsonNode projectA = ok(exchange(TENANT, admin, "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0, T0.plusMinutes(10))));
            assertEquals(List.of(Long.toString(history1), Long.toString(history2)),
                    projectA.path("histories").findValuesAsText("historyId"));
            assertFalse(projectA.toString().contains(Long.toString(historyB)));
            JsonNode unresolved = observationAt(projectA, T0.plusMinutes(3));
            assertNotNull(unresolved);
            assertEquals("UNKNOWN", unresolved.path("relation").asText());
            assertEquals("HISTORY_UNRESOLVED", unresolved.path("reasonCode").asText());
            assertTrue(unresolved.path("historyId").isNull());
            assertEquals(0, unresolved.path("sources").size());
            assertTrue(hasBreak(projectA, T0.plusMinutes(5), T0.plusMinutes(10), "NO_AUTHORIZED_HISTORY"));

            JsonNode exactBoundary = ok(exchange(TENANT, admin, "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0.plusMinutes(2), T0.plusMinutes(2).plusNanos(1_000_000))));
            assertEquals(List.of(Long.toString(history2)),
                    exactBoundary.path("histories").findValuesAsText("historyId"));
            JsonNode exactObservation = observationAt(exactBoundary, T0.plusMinutes(2));
            assertNotNull(exactObservation);
            assertEquals(Long.toString(history2), exactObservation.path("historyId").asText());

            JsonNode adjacent = ok(exchange(TENANT, admin, "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0.plusMinutes(2).minusNanos(1_000_000),
                            T0.plusMinutes(2).plusNanos(1_000_000))));
            assertEquals(List.of(Long.toString(history1), Long.toString(history2)),
                    adjacent.path("histories").findValuesAsText("historyId"));
            assertEquals(Long.toString(history2),
                    observationAt(adjacent, T0.plusMinutes(2)).path("historyId").asText());

            Map<String, Object> projectBRequest = vehicleBody(vehicleId, areaB,
                    T0.plusMinutes(7), T0.plusMinutes(10));
            projectBRequest.put("projectId", "27102");
            JsonNode projectB = ok(exchange(TENANT, login(27010, TENANT),
                    "/sanitation/geofence/verify/execution", projectBRequest));
            assertEquals(List.of(Long.toString(historyB)),
                    projectB.path("histories").findValuesAsText("historyId"));
            assertFalse(projectB.toString().contains(Long.toString(history1)));
            denied403(exchange(TENANT, login(27002, TENANT),
                    "/sanitation/geofence/verify/execution", projectBRequest));
        } finally {
            cleanupVehicle(vehicleId);
            cleanupArea(areaB);
        }
    }

    @Test
    void realVersionLifecycleSelectsHistoricalStateAndNeverBridgesVersionBreaks() throws Exception {
        long areaId = uniqueId();
        long vehicleId = uniqueId();
        long historyId = uniqueId();
        long version1 = uniqueId();
        long version2 = uniqueId();
        long version3 = uniqueId();
        long version4 = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            insertLifecycleArea(connection, areaId, PROJECT, List.of(
                    new LifecycleVersion(version1, 1, 1, 1, T0.minusMinutes(1)),
                    new LifecycleVersion(version2, 2, 1, 2, T0.plusMinutes(1)),
                    new LifecycleVersion(version3, 3, 2, 3, T0.plusMinutes(2)),
                    new LifecycleVersion(version4, 4, 1, 4, T0.plusMinutes(3))));
            insertVehicleHistory(connection, vehicleId, historyId, PROJECT, T0.minusHours(1), null, 1);
            for (LocalDateTime at : List.of(T0.minusMinutes(2), T0.plusMinutes(1).minusNanos(1_000_000),
                    T0.plusMinutes(1), T0.plusMinutes(2), T0.plusMinutes(3))) {
                insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, at,
                        "100.0050000", "20.0050000", "5");
            }
        }
        try {
            JsonNode result = ok(exchange(TENANT, login(27001, TENANT),
                    "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, areaId, T0.minusMinutes(2), T0.plusMinutes(4))));
            assertEquals(4, result.path("versions").size());
            assertEquals("DISABLED", areaVersion(result, Long.toString(version3)).path("areaStatus").asText());
            assertEquals("ENABLED", areaVersion(result, Long.toString(version4)).path("areaStatus").asText());
            assertEquals("AREA_VERSION_NOT_EFFECTIVE",
                    observationAt(result, T0.minusMinutes(2)).path("reasonCode").asText());
            assertEquals("INSIDE", observationAt(result, T0.plusMinutes(1).minusNanos(1_000_000))
                    .path("relation").asText());
            assertEquals("INSIDE", observationAt(result, T0.plusMinutes(1)).path("relation").asText());
            assertEquals("AREA_DISABLED", observationAt(result, T0.plusMinutes(2)).path("reasonCode").asText());
            assertEquals("INSIDE", observationAt(result, T0.plusMinutes(3)).path("relation").asText());
            assertEquals(0, result.path("candidates").size());
            assertTrue(result.path("breaks").toString().contains("AREA_VERSION_CHANGED"));
            assertTrue(result.path("breaks").toString().contains("AREA_DISABLED"));
        } finally {
            cleanupVehicle(vehicleId);
            cleanupArea(areaId);
        }
    }

    @Test
    void realExitShortRunAndSourceSwitchCannotCreateCrossBreakCandidates() throws Exception {
        long exitVehicle = uniqueId();
        long shortVehicle = uniqueId();
        long sourceVehicle = uniqueId();
        long exitHistory = uniqueId();
        long shortHistory = uniqueId();
        long sourceHistory = uniqueId();
        SourceIdentity exitSource = newSourceIdentity();
        SourceIdentity shortSource = newSourceIdentity();
        SourceIdentity sourceA = newSourceIdentity();
        SourceIdentity sourceB = newSourceIdentity();
        try (Connection connection = fixtureDatabase()) {
            insertVehicleHistory(connection, exitVehicle, exitHistory, PROJECT, T0.minusMinutes(10), null, 1);
            insertVehicleHistory(connection, shortVehicle, shortHistory, PROJECT, T0.minusMinutes(10), null, 1);
            insertVehicleHistory(connection, sourceVehicle, sourceHistory, PROJECT, T0.minusMinutes(10), null, 1);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, exitVehicle, exitHistory, T0,
                    "100.0050000", "20.0050000", "5", exitSource);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, exitVehicle, exitHistory, T0.plusMinutes(1),
                    "100.0050000", "20.0050000", "5", exitSource);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, exitVehicle, exitHistory, T0.plusMinutes(2),
                    "100.0200000", "20.0050000", "5", exitSource);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, exitVehicle, exitHistory, T0.plusMinutes(3),
                    "100.0200000", "20.0050000", "5", exitSource);

            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, shortVehicle, shortHistory, T0,
                    "100.0200000", "20.0050000", "5", shortSource);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, shortVehicle, shortHistory, T0.plusMinutes(1),
                    "100.0050000", "20.0050000", "5", shortSource);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, shortVehicle, shortHistory, T0.plusMinutes(2),
                    "100.0200000", "20.0050000", "5", shortSource);

            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, sourceVehicle, sourceHistory, T0,
                    "100.0200000", "20.0050000", "5", sourceA);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, sourceVehicle, sourceHistory, T0.plusMinutes(1),
                    "100.0200000", "20.0050000", "5", sourceA);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, sourceVehicle, sourceHistory, T0.plusMinutes(2),
                    "100.0050000", "20.0050000", "5", sourceB);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, sourceVehicle, sourceHistory, T0.plusMinutes(3),
                    "100.0050000", "20.0050000", "5", sourceB);
        }
        try {
            String token = login(27001, TENANT);
            JsonNode exit = ok(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                    vehicleBody(exitVehicle, AREA, T0, T0.plusMinutes(10))));
            assertEquals(1, exit.path("candidates").size());
            assertEquals("EXIT_CANDIDATE", exit.path("candidates").get(0).path("type").asText());
            assertEquals(List.of("O1", "O2"),
                    JSON.convertValue(exit.path("candidates").get(0).path("beforeSupport"), List.class));
            assertEquals(List.of("O3", "O4"),
                    JSON.convertValue(exit.path("candidates").get(0).path("afterSupport"), List.class));

            JsonNode shortRun = ok(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                    vehicleBody(shortVehicle, AREA, T0, T0.plusMinutes(10))));
            assertEquals(0, shortRun.path("candidates").size());
            assertTrue(shortRun.path("runs").findValuesAsText("relation").contains("INSIDE"));
            boolean singleInsideRun = false;
            for (JsonNode run : shortRun.path("runs")) {
                if ("INSIDE".equals(run.path("relation").asText())
                        && run.path("sampleTimes").asInt() == 1) singleInsideRun = true;
            }
            assertTrue(singleInsideRun);

            JsonNode switched = ok(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                    vehicleBody(sourceVehicle, AREA, T0, T0.plusMinutes(10))));
            assertEquals(0, switched.path("candidates").size());
            assertTrue(switched.path("breaks").toString().contains("SOURCE_CHANGED"));
        } finally {
            cleanupVehicle(exitVehicle);
            cleanupVehicle(shortVehicle);
            cleanupVehicle(sourceVehicle);
        }
    }

    @Test
    void lateTrustedRejectionsBlockCandidatesWithoutLeakingSourceIdentity() throws Exception {
        long vehicleId = uniqueId();
        long historyId = uniqueId();
        SourceIdentity source = newSourceIdentity();
        long rejectionBase = 930_000_000_000L + (uniqueId() % 1_000_000L);
        long tenantTwoEvent = rejectionBase + 7;
        try (Connection connection = fixtureDatabase()) {
            insertVehicleHistory(connection, vehicleId, historyId, PROJECT, T0, T0.plusMinutes(5), 1);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0,
                    "100.0200000", "20.0050000", "5", source);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0.plusMinutes(1),
                    "100.0200000", "20.0050000", "5", source);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0.plusMinutes(2),
                    "100.0050000", "20.0050000", "5", source);
            insertPoint(connection, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0.plusMinutes(3),
                    "100.0050000", "20.0050000", "5", source);
            LocalDateTime lateReceived = T0.plusMinutes(15);
            insertInboxForTenant(connection, rejectionBase, TENANT, PROJECT, vehicleId,
                    T0.plusSeconds(90), lateReceived, "INVALID_FIX");
            insertInboxForTenant(connection, rejectionBase + 1, TENANT, PROJECT, vehicleId,
                    T0.plusMinutes(1), lateReceived, "INVALID_FIX");
            insertInboxForTenant(connection, rejectionBase + 2, TENANT, PROJECT, vehicleId,
                    null, lateReceived, "INVALID_TIME");
            insertInboxForTenant(connection, rejectionBase + 3, TENANT, PROJECT, vehicleId,
                    T0.plusSeconds(45), lateReceived, "INVALID_PAYLOAD");
            insertInboxForTenant(connection, rejectionBase + 4, TENANT, PROJECT, vehicleId,
                    T0.plusSeconds(150), lateReceived, "SCOPE_MISMATCH");
            insertInboxForTenant(connection, rejectionBase + 5, TENANT, PROJECT, vehicleId,
                    T0.plusSeconds(180), lateReceived, "UNRESOLVED_HISTORY");
            insertInboxForTenant(connection, rejectionBase + 6, TENANT, PROJECT, vehicleId,
                    T0.plusMinutes(7), lateReceived, "INVALID_FIX");
            insertInboxForTenant(connection, rejectionBase + 8, TENANT, 27102, vehicleId,
                    T0.plusSeconds(30), lateReceived, "INVALID_FIX");
            insertInboxForTenant(connection, tenantTwoEvent, 2702, 27211, vehicleId,
                    T0.plusSeconds(30), lateReceived, "INVALID_FIX");
        }
        try {
            JsonNode result = ok(exchange(TENANT, login(27001, TENANT),
                    "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0, T0.plusMinutes(10))));
            assertEquals(0, result.path("candidates").size());
            assertEquals(4, result.path("diagnostics").size());
            assertEquals(4, result.path("summary").path("diagnosticCount").asInt());
            assertEquals(List.of(utc(T0.plusMinutes(1)), utc(T0.plusSeconds(90)),
                            utc(T0.plusSeconds(150)), utc(T0.plusSeconds(180))),
                    result.path("diagnostics").findValuesAsText("capturedAt"));
            for (JsonNode diagnostic : result.path("diagnostics")) {
                assertEquals(3, diagnostic.size());
                assertEquals("REJECTED_DIAGNOSTIC", diagnostic.path("reasonCode").asText());
            }
            JsonNode blocked = observationAt(result, T0.plusMinutes(1));
            assertEquals("UNKNOWN", blocked.path("relation").asText());
            assertEquals("REJECTED_DIAGNOSTIC", blocked.path("reasonCode").asText());
            assertEquals(1, blocked.path("sources").size());
            assertTrue(hasBreak(result, T0.plusMinutes(1), T0.plusMinutes(1), "REJECTED_DIAGNOSTIC"));
            for (long id = rejectionBase; id <= rejectionBase + 8; id++) {
                assertFalse(result.toString().contains(Long.toString(id)), "rejection identity leaked: " + id);
            }
            assertFalse(result.path("diagnostics").toString().contains("eventId"));
            assertFalse(result.path("diagnostics").toString().contains("longitude"));
        } finally {
            cleanupVehicle(vehicleId);
            cleanupInboxEvent(tenantTwoEvent);
        }
    }

    @Test
    void taskVersionScopeAndIncompleteActualWindowsFailClosed() throws Exception {
        String token = login(27001, TENANT);
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                taskBody(28002L, 1, 27502L, AREA, T0, T0.plusMinutes(10), "ACTUAL")));
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                taskBody(28001L, 2, VEHICLE, AREA, T0, T0.plusHours(2), "PLANNED")));
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                taskBody(28001L, 3, 27502L, AREA, T0, T0.plusHours(2), "PLANNED")));
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                taskBody(28001L, 3, VEHICLE, AREA, T0, T0.plusMinutes(10), "PLANNED")));
        denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                taskBody(28001L, 3, VEHICLE, AREA, T0, T0.plusHours(1), "ACTUAL")));
        Map<String, Object> wrongProject = taskBody(28001L, 3, VEHICLE, AREA,
                T0, T0.plusHours(2), "PLANNED");
        wrongProject.put("projectId", "27102");
        denied403(exchange(TENANT, login(27010, TENANT),
                "/sanitation/geofence/verify/execution", wrongProject));
    }

    @Test
    void taskOriginStaysFixedWhileTemplatesAndCurrentTaskPointsAdvance() throws Exception {
        String token = login(27001, TENANT);
        LocalDate workDate = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        LocalDateTime taskStart = workDate.atStartOfDay();
        Map<String, Object> evidence = new LinkedHashMap<>();
        long routeId = 0;
        long scheduleId = 0;
        long planId = 0;
        long taskId = 0;
        boolean writesGranted = false;
        Throwable failure = null;
        try {
            setCollectionRuntimeWrites(true);
            writesGranted = true;
            Map<String, Object> routeCommand = collectionRouteCommand(
                    "G27 RV05 route " + UUID.randomUUID(),
                    List.of(routePoint("27301", "27401", 1), routePoint("27302", "27402", 2)),
                    null, 0);
            JsonNode route1 = ok(exchange(TENANT, token,
                    "/sanitation/collection/route/create", routeCommand));
            routeId = route1.path("id").asLong();
            evidence.put("routeCreate", rv05CommandEvidence(routeCommand, route1));
            Map<String, Object> scheduleCommand = collectionScheduleCommand(
                    "G27 RV05 schedule " + UUID.randomUUID(), routeId, route1.path("versionId").asText(),
                    workDate.minusDays(1).toString(), workDate.plusDays(1).toString(), "00:00", "02:00",
                    null, 0);
            JsonNode schedule1 = ok(exchange(TENANT, token,
                    "/sanitation/collection/schedule/create", scheduleCommand));
            scheduleId = schedule1.path("id").asLong();
            evidence.put("scheduleCreate", rv05CommandEvidence(scheduleCommand, schedule1));
            Map<String, Object> generationRequest = collectionGenerationCommand(
                    workDate.toString(), "G27 RV05 generated " + UUID.randomUUID(),
                    scheduleId, schedule1.path("versionId").asText(), route1.path("versionId").asText());
            JsonNode generated = ok(exchange(TENANT, token,
                    "/sanitation/collection/generation/generate", generationRequest));
            planId = generated.path("id").asLong();
            evidence.put("generation", rv05CommandEvidence(generationRequest, generated));
            JsonNode generationPage = ok(exchange(TENANT, token,
                    "/sanitation/collection/generation/page?projectId=27101&pageNo=1&pageSize=20&planId="
                            + planId, null));
            assertEquals(1, generationPage.path("total").asInt());
            taskId = generationPage.path("list").get(0).path("taskId").asLong();
            JsonNode taskDetail = ok(exchange(TENANT, token,
                    "/sanitation/collection/task/get?id=" + taskId + "&pageNo=1&pageSize=20", null));
            int originalVersion = taskDetail.path("task").path("version").asInt();
            assertEquals(1, originalVersion);
            assertEquals(Long.toString(VEHICLE), taskDetail.path("task").path("vehicleId").asText());

            setCollectionRuntimeWrites(false);
            writesGranted = false;
            JsonNode factsV1 = JSON.valueToTree(rv05PersistedFacts(planId, taskId, routeId, scheduleId));
            assertRv05PointSequence(factsV1.path("route").path("points"),
                    "27301", "27401", 1, "27302", "27402", 2);
            assertRv05PointSequence(factsV1.path("task").path("points"),
                    "27301", "27401", 1, "27302", "27402", 2);
            assertEquals(1, factsV1.path("route").path("currentVersion").asInt());
            assertEquals(route1.path("versionId").asText(),
                    factsV1.path("route").path("versionId").asText());
            assertEquals(routeCommand.get("name"), factsV1.path("route").path("name").asText());
            assertEquals(1, factsV1.path("schedule").path("currentVersion").asInt());
            assertEquals(schedule1.path("versionId").asText(),
                    factsV1.path("schedule").path("versionId").asText());
            assertEquals(1, factsV1.path("task").path("version").asInt());
            assertEquals(route1.path("versionId").asText(),
                    factsV1.path("generation").path("routeVersionId").asText());
            assertEquals(schedule1.path("versionId").asText(),
                    factsV1.path("generation").path("scheduleVersionId").asText());

            Map<String, Object> beforeReviewRequest = taskBody(taskId, originalVersion, VEHICLE, AREA,
                    taskStart, taskStart.plusMinutes(10), "EXPLICIT");
            JsonNode beforeReviewReply = exchange(TENANT, token,
                    "/sanitation/geofence/verify/execution", beforeReviewRequest);
            JsonNode beforeReview = ok(beforeReviewReply);
            JsonNode beforeOrigin = beforeReview.path("task").path("origin");
            assertRv05Origin(beforeOrigin, routeId, route1.path("versionId").asText(),
                    routeCommand.get("name").toString(), scheduleId, schedule1.path("versionId").asText(),
                    scheduleCommand.get("name").toString(), planId, taskId);
            assertEquals(1, beforeReview.path("task").path("taskVersion").asInt());
            assertRv05PointSequence(beforeReview.path("task").path("currentPoints"),
                    "27301", "27401", 1, "27302", "27402", 2);
            evidence.put("beforeReview", rv05ReviewEvidence(beforeReviewRequest,
                    beforeReviewReply, factsV1));

            setCollectionRuntimeWrites(true);
            writesGranted = true;
            Map<String, Object> routeUpdateCommand = collectionRouteCommand(
                    "G27 RV05 route v2",
                    List.of(routePoint("27302", "27402", 1), routePoint("27301", "27401", 2)),
                    routeId, 1);
            JsonNode route2 = ok(exchange(TENANT, token,
                    "/sanitation/collection/route/update", routeUpdateCommand));
            assertEquals(2, route2.path("version").asInt());
            evidence.put("routeUpdate", rv05CommandEvidence(routeUpdateCommand, route2));
            Map<String, Object> scheduleUpdate = collectionScheduleCommand(
                    "G27 RV05 schedule v2", routeId, route2.path("versionId").asText(),
                    workDate.minusDays(1).toString(), workDate.plusDays(1).toString(), "01:00", "03:00",
                    scheduleId, 1);
            JsonNode schedule2 = ok(exchange(TENANT, token,
                    "/sanitation/collection/schedule/update", scheduleUpdate));
            assertEquals(2, schedule2.path("version").asInt());
            evidence.put("scheduleUpdate", rv05CommandEvidence(scheduleUpdate, schedule2));

            Map<String, Object> taskUpdate = new LinkedHashMap<>();
            taskUpdate.put("projectId", "27101");
            taskUpdate.put("requestId", UUID.randomUUID().toString());
            taskUpdate.put("id", Long.toString(taskId));
            taskUpdate.put("expectedVersion", originalVersion);
            taskUpdate.put("planId", taskDetail.path("task").path("planId").asText());
            taskUpdate.put("vehicleId", Long.toString(VEHICLE));
            taskUpdate.put("name", "G27 RV05 adjusted current task");
            taskUpdate.put("workDate", workDate.toString());
            taskUpdate.put("type", "REGULAR");
            taskUpdate.put("plannedStart", workDate + "T08:00:00+08:00");
            taskUpdate.put("plannedEnd", workDate + "T10:00:00+08:00");
            taskUpdate.put("reason", "only current task points change");
            taskUpdate.put("points", List.of(routePoint("27302", "27402", 1)));
            JsonNode updated = ok(exchange(TENANT, token,
                    "/sanitation/collection/task/update", taskUpdate));
            int adjustedVersion = updated.path("version").asInt();
            assertEquals(2, adjustedVersion);
            evidence.put("taskUpdate", rv05CommandEvidence(taskUpdate, updated));

            setCollectionRuntimeWrites(false);
            writesGranted = false;
            JsonNode factsV2 = JSON.valueToTree(rv05PersistedFacts(planId, taskId, routeId, scheduleId));
            JsonNode currentRoute = factsV2.path("route");
            assertEquals(2, currentRoute.path("currentVersion").asInt());
            assertEquals(route2.path("versionId").asText(), currentRoute.path("versionId").asText());
            assertEquals("G27 RV05 route v2", currentRoute.path("name").asText());
            assertRv05PointSequence(currentRoute.path("points"),
                    "27302", "27402", 1, "27301", "27401", 2);
            JsonNode currentSchedule = factsV2.path("schedule");
            assertEquals(2, currentSchedule.path("currentVersion").asInt());
            assertEquals(schedule2.path("versionId").asText(),
                    currentSchedule.path("versionId").asText());
            assertEquals(route2.path("versionId").asText(),
                    currentSchedule.path("routeVersionId").asText());
            assertEquals("G27 RV05 schedule v2", currentSchedule.path("name").asText());
            JsonNode currentTask = factsV2.path("task");
            assertEquals(2, currentTask.path("version").asInt());
            assertEquals("G27 RV05 adjusted current task", currentTask.path("name").asText());
            assertRv05PointSequence(currentTask.path("points"),
                    "27302", "27402", 1);
            JsonNode fixedGeneration = factsV2.path("generation");
            assertEquals(Long.toString(planId), fixedGeneration.path("planId").asText());
            assertEquals(Long.toString(taskId), fixedGeneration.path("taskId").asText());
            assertEquals(Long.toString(routeId), fixedGeneration.path("routeId").asText());
            assertEquals(route1.path("versionId").asText(),
                    fixedGeneration.path("routeVersionId").asText());
            assertEquals(Long.toString(scheduleId), fixedGeneration.path("scheduleId").asText());
            assertEquals(schedule1.path("versionId").asText(),
                    fixedGeneration.path("scheduleVersionId").asText());

            Map<String, Object> adjustedReviewRequest = taskBody(taskId, adjustedVersion, VEHICLE, AREA,
                    taskStart, taskStart.plusMinutes(10), "EXPLICIT");
            JsonNode adjustedReviewReply = exchange(TENANT, token,
                    "/sanitation/geofence/verify/execution",
                    adjustedReviewRequest);
            JsonNode adjustedReview = ok(adjustedReviewReply);
            JsonNode adjustedOrigin = adjustedReview.path("task").path("origin");
            assertEquals(beforeOrigin, adjustedOrigin,
                    "original generation, route V1 points, and schedule V1 must remain identical");
            assertRv05Origin(adjustedOrigin, routeId, route1.path("versionId").asText(),
                    routeCommand.get("name").toString(), scheduleId, schedule1.path("versionId").asText(),
                    scheduleCommand.get("name").toString(), planId, taskId);
            assertEquals(2, adjustedReview.path("task").path("taskVersion").asInt());
            assertRv05PointSequence(adjustedReview.path("task").path("currentPoints"),
                    "27302", "27402", 1);
            assertEquals(Long.toString(planId), adjustedReview.path("task").path("planId").asText());
            evidence.put("afterReview", rv05ReviewEvidence(adjustedReviewRequest,
                    adjustedReviewReply, factsV2));
            evidence.put("assertions", Map.of(
                    "beforeFixedSourceExact", true,
                    "afterFixedSourceEqualsBefore", true,
                    "templateV2Persisted", true,
                    "taskV2CurrentPointsSeparated", true));

            denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                    taskBody(taskId, adjustedVersion, VEHICLE, AREA,
                            taskStart, taskStart.plusMinutes(10), "ACTUAL")));
            setCollectionRuntimeWrites(true);
            writesGranted = true;
            Map<String, Object> cancel = new LinkedHashMap<>();
            cancel.put("projectId", "27101");
            cancel.put("requestId", UUID.randomUUID().toString());
            cancel.put("id", Long.toString(taskId));
            cancel.put("expectedVersion", adjustedVersion);
            cancel.put("reason", "incomplete actual fixture stays invalid");
            JsonNode cancelled = ok(exchange(TENANT, token,
                    "/sanitation/collection/task/cancel", cancel));
            int cancelledVersion = cancelled.path("version").asInt();
            setCollectionRuntimeWrites(false);
            writesGranted = false;
            denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                    taskBody(taskId, cancelledVersion, VEHICLE, AREA,
                            taskStart, taskStart.plusMinutes(10), "ACTUAL")));
        } catch (Throwable caught) {
            failure = caught;
            evidence.put("firstFailure", Map.of(
                    "class", caught.getClass().getName(),
                    "message", caught.getMessage() == null ? "" : caught.getMessage()));
        } finally {
            if (writesGranted) setCollectionRuntimeWrites(false);
            cleanupGeneratedSource(planId, taskId, routeId, scheduleId);
        }
        JsonNode cleanup = JSON.valueToTree(rv05FixtureCounts(planId, taskId, routeId, scheduleId));
        boolean writesRevoked = collectionRuntimeWritesRevoked();
        evidence.put("fixtureCleanup", cleanup);
        evidence.put("collectionRuntimeWritesRevoked", writesRevoked);
        writeRv05Evidence(evidence);
        assertTrue(cleanup.path("allZero").asBoolean(), cleanup.toString());
        assertTrue(writesRevoked, "temporary collection write grants must be revoked");
        if (failure instanceof Error error) throw error;
        if (failure != null) throw (Exception) failure;
    }

    @Test
    void readOnlyExecutionReviewRequestsNeverMutateSanitationFactsOrSchema() throws Exception {
        long vehicleId = uniqueId();
        long historyId = uniqueId();
        try (Connection connection = fixtureDatabase()) {
            insertVehicleHistory(connection, vehicleId, historyId, PROJECT, T0.minusMinutes(1), null, 1);
            long idBase = uniqueId();
            long eventBase = uniqueId();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(pointInsertSql())) {
                for (int i = 0; i < 5001; i++) {
                    bindPoint(statement, idBase + i, eventBase + i, PROJECT, vehicleId, historyId,
                            T0.plusNanos(i * 1_000_000L), "100.0200000", "20.0050000", "5");
                    statement.addBatch();
                    if ((i + 1) % 500 == 0) statement.executeBatch();
                }
                statement.executeBatch();
            }
            connection.commit();
        }
        try {
            String token = login(27001, TENANT);
            Map<String, String> before = sanitationFactSnapshot();
            assertEquals(57, before.size());
            ok(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                    vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10))));
            denied403(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                    vehicleBody(99999999L, AREA, T0, T0.plusMinutes(10))));
            Map<String, Object> invalid = vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10));
            invalid.put("tenantId", "2701");
            denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution", invalid));
            denied400(exchange(TENANT, token, "/sanitation/geofence/verify/execution",
                    vehicleBody(vehicleId, AREA, T0, T0.plusHours(5))));
            Map<String, String> after = sanitationFactSnapshot();
            assertEquals(before, after, "read-only requests must not change sanitation facts or schema");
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

    private static void denied403(JsonNode reply) {
        assertEquals(403, reply.path("code").asInt(-1), reply.toString());
        assertTrue(reply.path("data").isNull(), reply.toString());
    }

    private static JsonNode observationAt(JsonNode response, LocalDateTime capturedAt) {
        String wanted = utc(capturedAt);
        for (JsonNode observation : response.path("observations")) {
            if (wanted.equals(observation.path("capturedAt").asText())) return observation;
        }
        return null;
    }

    private static JsonNode areaVersion(JsonNode response, String versionId) {
        for (JsonNode version : response.path("versions")) {
            if (versionId.equals(version.path("versionId").asText())) return version;
        }
        return null;
    }

    private static boolean hasBreak(JsonNode response, LocalDateTime from,
                                    LocalDateTime to, String reason) {
        for (JsonNode item : response.path("breaks")) {
            if (utc(from).equals(item.path("from").asText())
                    && utc(to).equals(item.path("to").asText())
                    && item.path("reasonCodes").toString().contains(reason)) return true;
        }
        return false;
    }

    private static void insertLifecycleArea(Connection connection, long area, long project,
                                            List<LifecycleVersion> versions) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO sanitation_geofence (id,project_id,geofence_code,area_type,tenant_id) VALUES (?,?,?,1,2701)")) {
            statement.setLong(1, area);
            statement.setLong(2, project);
            statement.setString(3, "G27L" + area);
            statement.executeUpdate();
        }
        for (LifecycleVersion version : versions) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO sanitation_geofence_version (id,project_id,geofence_id,version,area_name,area_status,"
                            + "action_type,coordinate_system,vertex_count,polygon_json,source_provider,source_reference,"
                            + "reason,effective_from,actor_user_id,request_id,request_sha256,tenant_id) "
                            + "VALUES (?,?,?,?,?,?,?,1,4,?,'FIELD_SURVEY','G27 lifecycle','G27 lifecycle',?,27001,?,?,2701)")) {
                statement.setLong(1, version.id());
                statement.setLong(2, project);
                statement.setLong(3, area);
                statement.setInt(4, version.version());
                statement.setString(5, "G27 lifecycle " + version.version());
                statement.setInt(6, version.areaStatus());
                statement.setInt(7, version.actionType());
                statement.setString(8, polygon());
                statement.setObject(9, version.from());
                statement.setString(10, UUID.randomUUID().toString());
                statement.setString(11, "c".repeat(64));
                statement.executeUpdate();
            }
        }
    }

    private static void insertInboxForTenant(Connection connection, long eventId, long tenant,
                                             long project, long vehicle, LocalDateTime captured,
                                             LocalDateTime received, String reason) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO sanitation_track_inbox (source_event_id,project_id,vehicle_id,source_kind,"
                        + "source_sha256,received_at,captured_at,outcome,reason_code,tenant_id) "
                        + "VALUES (?,?,?,0,UNHEX(SHA2(?,256)),?,?,2,?,?)")) {
            statement.setLong(1, eventId);
            statement.setLong(2, project);
            statement.setLong(3, vehicle);
            statement.setString(4, "g27-inbox-" + eventId);
            statement.setObject(5, received);
            if (captured == null) statement.setNull(6, java.sql.Types.TIMESTAMP);
            else statement.setObject(6, captured);
            statement.setString(7, reason);
            statement.setLong(8, tenant);
            statement.executeUpdate();
        }
    }

    private static void cleanupInboxEvent(long eventId) {
        try (Connection connection = fixtureDatabase();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM sanitation_track_inbox WHERE tenant_id=2702 AND source_event_id=?")) {
            statement.setLong(1, eventId);
            statement.executeUpdate();
        } catch (Exception ignored) {}
    }

    private static final List<String> COLLECTION_WRITE_TABLES = List.of(
            "sanitation_collection_route",
            "sanitation_collection_route_version",
            "sanitation_collection_route_point",
            "sanitation_collection_schedule",
            "sanitation_collection_schedule_version",
            "sanitation_collection_plan",
            "sanitation_collection_task",
            "sanitation_collection_task_point",
            "sanitation_collection_task_log",
            "sanitation_collection_generation",
            "sanitation_collection_task_weighing");

    private static void setCollectionRuntimeWrites(boolean enabled) throws Exception {
        try (Connection connection = rootDatabase(); Statement statement = connection.createStatement()) {
            String action = enabled ? "GRANT" : "REVOKE";
            String suffix = enabled ? " TO 'lab_web_run'@'%'" : " FROM 'lab_web_run'@'%'";
            for (String table : COLLECTION_WRITE_TABLES) {
                statement.executeUpdate(action + " INSERT, UPDATE, DELETE ON sanitation_lab."
                        + table + suffix);
            }
            statement.executeUpdate(action + " UPDATE ON sanitation_lab.sanitation_project" + suffix);
            statement.executeUpdate(action + " UPDATE ON sanitation_lab.sanitation_vehicle" + suffix);
            statement.execute("FLUSH PRIVILEGES");
        }
    }

    private static Map<String, Object> rv05CommandEvidence(Map<String, Object> request, JsonNode response) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("request", request);
        evidence.put("response", response);
        return evidence;
    }

    private static Map<String, Object> rv05ReviewEvidence(Map<String, Object> request,
                                                           JsonNode response, JsonNode persistedFacts) {
        Map<String, Object> evidence = rv05CommandEvidence(request, response);
        evidence.put("persistedFacts", persistedFacts);
        return evidence;
    }

    private static void assertRv05Point(JsonNode point, String producerId,
                                        String servicePointId, int sequenceNo) {
        assertTrue(point.isObject(), point.toString());
        assertTrue(point.path("producerId").isTextual(), point.toString());
        assertTrue(point.path("servicePointId").isTextual(), point.toString());
        assertTrue(point.path("sequenceNo").isIntegralNumber(), point.toString());
        assertFalse(point.path("sequenceNo").isFloatingPointNumber(), point.toString());
        assertEquals(producerId, point.path("producerId").asText());
        assertEquals(servicePointId, point.path("servicePointId").asText());
        assertEquals(sequenceNo, point.path("sequenceNo").intValue());
    }

    private static void assertRv05PointSequence(JsonNode points, Object... expected) {
        assertTrue(points.isArray(), points.toString());
        assertEquals(expected.length / 3, points.size(), points.toString());
        for (int index = 0; index < expected.length / 3; index++) {
            assertRv05Point(points.get(index), expected[index * 3].toString(),
                    expected[index * 3 + 1].toString(), (Integer) expected[index * 3 + 2]);
        }
    }

    private static void assertRv05Origin(JsonNode origin, long routeId, String routeVersionId,
                                         String routeName, long scheduleId, String scheduleVersionId,
                                         String scheduleName, long planId, long taskId) {
        assertEquals("AVAILABLE", origin.path("state").asText(), origin.toString());
        JsonNode generation = origin.path("generation");
        assertTrue(generation.path("generationId").isTextual(), generation.toString());
        assertFalse(generation.path("generationId").asText().isBlank());
        assertEquals(Long.toString(planId), generation.path("planId").asText());
        assertEquals(Long.toString(taskId), generation.path("taskId").asText());

        JsonNode route = origin.path("route");
        assertEquals(Long.toString(routeId), route.path("routeId").asText());
        assertEquals(routeVersionId, route.path("routeVersionId").asText());
        assertEquals(1, route.path("version").asInt());
        assertEquals(routeName, route.path("name").asText());
        assertRv05PointSequence(route.path("points"),
                "27301", "27401", 1, "27302", "27402", 2);

        JsonNode schedule = origin.path("schedule");
        assertEquals(Long.toString(scheduleId), schedule.path("scheduleId").asText());
        assertEquals(scheduleVersionId, schedule.path("scheduleVersionId").asText());
        assertEquals(1, schedule.path("version").asInt());
        assertEquals(scheduleName, schedule.path("name").asText());
    }

    private static Map<String, Object> rv05PersistedFacts(long planId, long taskId,
                                                          long routeId, long scheduleId) throws Exception {
        Map<String, Object> facts = new LinkedHashMap<>();
        try (Connection connection = fixtureDatabase()) {
            Map<String, Object> route = new LinkedHashMap<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT r.current_version,v.id,v.route_name FROM sanitation_collection_route r "
                            + "JOIN sanitation_collection_route_version v ON v.tenant_id=r.tenant_id "
                            + "AND v.project_id=r.project_id AND v.route_id=r.id AND v.version=r.current_version "
                            + "WHERE r.tenant_id=2701 AND r.project_id=27101 AND r.id=?")) {
                statement.setLong(1, routeId);
                try (ResultSet row = statement.executeQuery()) {
                    assertTrue(row.next(), "current route version missing");
                    route.put("currentVersion", row.getInt(1));
                    route.put("versionId", Long.toString(row.getLong(2)));
                    route.put("name", row.getString(3));
                }
            }
            List<Map<String, Object>> routePoints = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT producer_id,service_point_id,sequence_no FROM sanitation_collection_route_point "
                            + "WHERE tenant_id=2701 AND project_id=27101 AND route_id=? AND route_version_id=? "
                            + "ORDER BY sequence_no,id")) {
                statement.setLong(1, routeId);
                statement.setLong(2, Long.parseLong(route.get("versionId").toString()));
                try (ResultSet row = statement.executeQuery()) {
                    while (row.next()) routePoints.add(rv05PointRow(row));
                }
            }
            route.put("points", routePoints);
            facts.put("route", route);

            Map<String, Object> schedule = new LinkedHashMap<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT s.current_version,v.id,v.schedule_name,v.route_id,v.route_version_id "
                            + "FROM sanitation_collection_schedule s JOIN sanitation_collection_schedule_version v "
                            + "ON v.tenant_id=s.tenant_id AND v.project_id=s.project_id "
                            + "AND v.schedule_id=s.id AND v.version=s.current_version "
                            + "WHERE s.tenant_id=2701 AND s.project_id=27101 AND s.id=?")) {
                statement.setLong(1, scheduleId);
                try (ResultSet row = statement.executeQuery()) {
                    assertTrue(row.next(), "current schedule version missing");
                    schedule.put("currentVersion", row.getInt(1));
                    schedule.put("versionId", Long.toString(row.getLong(2)));
                    schedule.put("name", row.getString(3));
                    schedule.put("routeId", Long.toString(row.getLong(4)));
                    schedule.put("routeVersionId", Long.toString(row.getLong(5)));
                }
            }
            facts.put("schedule", schedule);

            Map<String, Object> task = new LinkedHashMap<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT version,task_name,plan_id,vehicle_id FROM sanitation_collection_task "
                            + "WHERE tenant_id=2701 AND project_id=27101 AND id=?")) {
                statement.setLong(1, taskId);
                try (ResultSet row = statement.executeQuery()) {
                    assertTrue(row.next(), "generated task missing");
                    task.put("version", row.getInt(1));
                    task.put("name", row.getString(2));
                    task.put("planId", Long.toString(row.getLong(3)));
                    task.put("vehicleId", Long.toString(row.getLong(4)));
                }
            }
            List<Map<String, Object>> taskPoints = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT producer_id,service_point_id,sequence_no FROM sanitation_collection_task_point "
                            + "WHERE tenant_id=2701 AND project_id=27101 AND task_id=? AND active=1 "
                            + "ORDER BY sequence_no,id")) {
                statement.setLong(1, taskId);
                try (ResultSet row = statement.executeQuery()) {
                    while (row.next()) taskPoints.add(rv05PointRow(row));
                }
            }
            task.put("points", taskPoints);
            facts.put("task", task);

            Map<String, Object> generation = new LinkedHashMap<>();
            int generationRows = 0;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT id,plan_id,task_id,schedule_id,schedule_version_id,route_id,route_version_id "
                            + "FROM sanitation_collection_generation WHERE tenant_id=2701 AND project_id=27101 "
                            + "AND task_id=? ORDER BY id")) {
                statement.setLong(1, taskId);
                try (ResultSet row = statement.executeQuery()) {
                    while (row.next()) {
                        generationRows++;
                        generation.put("generationId", Long.toString(row.getLong(1)));
                        generation.put("planId", Long.toString(row.getLong(2)));
                        generation.put("taskId", Long.toString(row.getLong(3)));
                        generation.put("scheduleId", Long.toString(row.getLong(4)));
                        generation.put("scheduleVersionId", Long.toString(row.getLong(5)));
                        generation.put("routeId", Long.toString(row.getLong(6)));
                        generation.put("routeVersionId", Long.toString(row.getLong(7)));
                    }
                }
            }
            assertEquals(1, generationRows, "generated task must have exactly one fixed source row");
            assertEquals(Long.toString(planId), generation.get("planId"));
            facts.put("generation", generation);
        }
        return facts;
    }

    private static Map<String, Object> rv05PointRow(ResultSet row) throws Exception {
        Map<String, Object> point = new LinkedHashMap<>();
        point.put("producerId", Long.toString(row.getLong(1)));
        long servicePointId = row.getLong(2);
        point.put("servicePointId", row.wasNull() ? null : Long.toString(servicePointId));
        point.put("sequenceNo", row.getInt(3));
        return point;
    }

    private static Map<String, Object> rv05FixtureCounts(long planId, long taskId,
                                                          long routeId, long scheduleId) throws Exception {
        Map<String, Object> counts = new LinkedHashMap<>();
        try (Connection connection = fixtureDatabase()) {
            counts.put("route", rv05Count(connection, "sanitation_collection_route", "id", routeId));
            counts.put("routeVersion", rv05Count(connection, "sanitation_collection_route_version", "route_id", routeId));
            counts.put("routePoint", rv05Count(connection, "sanitation_collection_route_point", "route_id", routeId));
            counts.put("schedule", rv05Count(connection, "sanitation_collection_schedule", "id", scheduleId));
            counts.put("scheduleVersion", rv05Count(connection, "sanitation_collection_schedule_version", "schedule_id", scheduleId));
            counts.put("plan", rv05Count(connection, "sanitation_collection_plan", "id", planId));
            counts.put("task", rv05Count(connection, "sanitation_collection_task", "id", taskId));
            counts.put("taskPoint", rv05Count(connection, "sanitation_collection_task_point", "task_id", taskId));
            counts.put("generation", rv05Count(connection, "sanitation_collection_generation", "task_id", taskId));
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM sanitation_collection_task_log WHERE tenant_id=2701 "
                            + "AND project_id=27101 AND target_id IN (?,?)")) {
                statement.setLong(1, planId);
                statement.setLong(2, taskId);
                try (ResultSet row = statement.executeQuery()) {
                    assertTrue(row.next());
                    counts.put("taskLog", row.getLong(1));
                }
            }
        }
        boolean allZero = counts.values().stream().allMatch(value -> ((Number) value).longValue() == 0);
        counts.put("allZero", allZero);
        return counts;
    }

    private static long rv05Count(Connection connection, String table, String column, long id) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM " + table + " WHERE " + column + "=?")) {
            statement.setLong(1, id);
            try (ResultSet row = statement.executeQuery()) {
                assertTrue(row.next());
                return row.getLong(1);
            }
        }
    }

    private static boolean collectionRuntimeWritesRevoked() throws Exception {
        List<String> protectedTables = new ArrayList<>(COLLECTION_WRITE_TABLES);
        protectedTables.add("sanitation_project");
        protectedTables.add("sanitation_vehicle");
        try (Connection connection = rootDatabase();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SHOW GRANTS FOR 'lab_web_run'@'%'")) {
            while (rows.next()) {
                String grant = rows.getString(1);
                if (!grant.contains("UPDATE")) continue;
                for (String table : protectedTables) {
                    if (grant.contains("`" + table + "`") || grant.contains(table)) return false;
                }
            }
        }
        return true;
    }

    private static void writeRv05Evidence(Map<String, Object> evidence) throws Exception {
        String configured = System.getenv("ENG002G27_RV05_EVIDENCE_PATH");
        if (configured == null || configured.isBlank()) return;
        Path target = Path.of(configured).toAbsolutePath();
        if (target.getParent() != null) Files.createDirectories(target.getParent());
        JSON.writerWithDefaultPrettyPrinter().writeValue(target.toFile(), evidence);
    }

    private static Map<String, Object> routePoint(String producerId, String servicePointId, int sequenceNo) {
        Map<String, Object> point = new LinkedHashMap<>();
        point.put("producerId", producerId);
        if (servicePointId != null) point.put("servicePointId", servicePointId);
        point.put("sequenceNo", sequenceNo);
        return point;
    }

    private static Map<String, Object> collectionRouteCommand(String name,
                                                               List<Map<String, Object>> points,
                                                               Long id, int expectedVersion) {
        Map<String, Object> command = new LinkedHashMap<>();
        command.put("projectId", "27101");
        command.put("requestId", UUID.randomUUID().toString());
        if (id != null) {
            command.put("id", Long.toString(id));
            command.put("expectedVersion", expectedVersion);
        }
        command.put("name", name);
        command.put("wasteType", "KITCHEN");
        command.put("reason", "G27 RV05 fixture");
        command.put("points", points);
        return command;
    }

    private static Map<String, Object> collectionScheduleCommand(String name, long routeId,
                                                                  String routeVersionId,
                                                                  String validFrom, String validTo,
                                                                  String startTime, String endTime,
                                                                  Long scheduleId, int expectedVersion) {
        Map<String, Object> command = new LinkedHashMap<>();
        command.put("projectId", "27101");
        command.put("requestId", UUID.randomUUID().toString());
        if (scheduleId != null) {
            command.put("id", Long.toString(scheduleId));
            command.put("expectedVersion", expectedVersion);
        }
        command.put("name", name);
        command.put("routeId", Long.toString(routeId));
        command.put("routeVersionId", routeVersionId);
        command.put("vehicleId", Long.toString(VEHICLE));
        command.put("weekMask", 127);
        command.put("validFrom", validFrom);
        command.put("validTo", validTo);
        command.put("startTime", startTime);
        command.put("endTime", endTime);
        command.put("endDayOffset", 0);
        command.put("reason", "G27 RV05 fixture");
        return command;
    }

    private static Map<String, Object> collectionGenerationCommand(String workDate, String planName,
                                                                   long scheduleId,
                                                                   String scheduleVersionId,
                                                                   String routeVersionId) {
        Map<String, Object> command = new LinkedHashMap<>();
        command.put("projectId", "27101");
        command.put("requestId", UUID.randomUUID().toString());
        command.put("workDate", workDate);
        command.put("planName", planName);
        command.put("reason", "G27 RV05 fixture");
        command.put("selections", List.of(Map.of(
                "scheduleId", Long.toString(scheduleId),
                "scheduleVersionId", scheduleVersionId,
                "routeVersionId", routeVersionId)));
        return command;
    }

    private static void cleanupGeneratedSource(long planId, long taskId, long routeId, long scheduleId) {
        try (Connection connection = fixtureDatabase(); Statement statement = connection.createStatement()) {
            for (String sql : List.of(
                    "DELETE FROM sanitation_collection_generation WHERE tenant_id=2701 AND project_id=27101"
                            + " AND (plan_id=" + planId + " OR task_id=" + taskId
                            + " OR route_id=" + routeId + " OR schedule_id=" + scheduleId + ")",
                    "DELETE FROM sanitation_collection_task_weighing WHERE tenant_id=2701 AND task_id=" + taskId,
                    "DELETE FROM sanitation_collection_task_log WHERE tenant_id=2701 AND project_id=27101"
                            + " AND target_id IN (" + planId + "," + taskId + ")",
                    "DELETE FROM sanitation_collection_task_point WHERE tenant_id=2701 AND task_id=" + taskId,
                    "DELETE FROM sanitation_collection_task WHERE tenant_id=2701 AND id=" + taskId,
                    "DELETE FROM sanitation_collection_plan WHERE tenant_id=2701 AND id=" + planId,
                    "DELETE FROM sanitation_collection_schedule_version WHERE tenant_id=2701 AND schedule_id=" + scheduleId,
                    "DELETE FROM sanitation_collection_schedule WHERE tenant_id=2701 AND id=" + scheduleId,
                    "DELETE FROM sanitation_collection_route_point WHERE tenant_id=2701 AND route_id=" + routeId,
                    "DELETE FROM sanitation_collection_route_version WHERE tenant_id=2701 AND route_id=" + routeId,
                    "DELETE FROM sanitation_collection_route WHERE tenant_id=2701 AND id=" + routeId)) {
                statement.executeUpdate(sql);
            }
        } catch (Exception ignored) {}
    }

    private static Map<String, String> sanitationFactSnapshot() throws Exception {
        Map<String, String> result = new TreeMap<>();
        try (Connection connection = fixtureDatabase(); Statement statement = connection.createStatement()) {
            List<String> tables = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery(
                    "SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE() "
                            + "AND table_type='BASE TABLE' AND table_name LIKE 'sanitation_%' ORDER BY table_name")) {
                while (rows.next()) tables.add(rows.getString(1));
            }
            for (String table : tables) {
                long count;
                try (ResultSet row = statement.executeQuery("SELECT COUNT(*) FROM `" + table + "`")) {
                    row.next();
                    count = row.getLong(1);
                }
                String checksum;
                try (ResultSet row = statement.executeQuery("CHECKSUM TABLE `" + table + "`")) {
                    row.next();
                    checksum = row.getString(2);
                }
                String create;
                try (ResultSet row = statement.executeQuery("SHOW CREATE TABLE `" + table + "`")) {
                    row.next();
                    create = row.getString(2);
                }
                result.put(table, count + "|" + checksum + "|" + create);
            }
        }
        return result;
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
    record LifecycleVersion(long id, int version, int areaStatus, int actionType,
                            LocalDateTime from) {}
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
