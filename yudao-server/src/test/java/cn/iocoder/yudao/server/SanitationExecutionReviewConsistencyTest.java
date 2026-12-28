package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.server.SanitationExecutionReviewIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "ENG002G27_HTTP_TEST", matches = "enabled")
class SanitationExecutionReviewConsistencyTest {
    @Test
    void repeatableReadSnapshotDoesNotMixAConcurrentVersionCommit() throws Exception {
        long areaId = uniqueId();
        long areaVersion1 = uniqueId();
        long areaVersion2 = uniqueId();
        long vehicleId = uniqueId();
        long historyId = uniqueId();
        SourceIdentity source = newSourceIdentity();
        try (Connection fixture = fixtureDatabase()) {
            insertDynamicArea(fixture, areaId, PROJECT, "G27C" + areaId,
                    List.of(new VersionFixture(areaVersion1, 1, 1, T0.minusHours(1), null)));
            insertVehicleHistory(fixture, vehicleId, historyId, PROJECT, T0.minusHours(1), null, 1);
            insertPoint(fixture, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0,
                    "100.0200000", "20.0050000", "5", source);
            insertPoint(fixture, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0.plusMinutes(1),
                    "100.0200000", "20.0050000", "5", source);
            insertPoint(fixture, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0.plusMinutes(2),
                    "100.0050000", "20.0050000", "5", source);
            insertPoint(fixture, uniqueId(), uniqueId(), PROJECT, vehicleId, historyId, T0.plusMinutes(3),
                    "100.0050000", "20.0050000", "5", source);
        }

        ExecutorService pool = Executors.newSingleThreadExecutor();
        Connection lock = null;
        try {
            lock = rootDatabase();
            lock.setAutoCommit(false);
            try (Statement statement = lock.createStatement()) {
                statement.execute("LOCK TABLES sanitation_track_point WRITE");
            }
            Future<JsonNode> pending = pool.submit(() -> exchange(TENANT, login(27001, TENANT),
                    "/sanitation/geofence/verify/execution", vehicleBody(vehicleId, areaId, T0, T0.plusMinutes(10))));
            boolean observedWaiting = false;
            for (int attempt = 0; attempt < 100 && !pending.isDone(); attempt++) {
                try (Connection observer = rootDatabase();
                     Statement statement = observer.createStatement();
                     ResultSet rows = statement.executeQuery(
                             "SELECT COUNT(*) FROM performance_schema.metadata_locks "
                                     + "WHERE OBJECT_SCHEMA='sanitation_lab' AND OBJECT_NAME='sanitation_track_point' "
                                     + "AND LOCK_TYPE='SHARED_READ' AND LOCK_STATUS='PENDING'")) {
                    if (rows.next() && rows.getLong(1) > 0) observedWaiting = true;
                }
                if (observedWaiting) break;
                Thread.sleep(50);
            }
            assertFalse(pending.isDone(), "request must remain blocked on the track table lock");
            assertTrue(observedWaiting, "an actual pending table lock must be observable");

            try (Connection fixture = fixtureDatabase();
                 PreparedStatement statement = fixture.prepareStatement(
                         "INSERT INTO sanitation_geofence_version (id,project_id,geofence_id,version,area_name,area_status,"
                                 + "action_type,coordinate_system,vertex_count,polygon_json,source_provider,source_reference,reason,"
                                 + "effective_from,actor_user_id,request_id,request_sha256,tenant_id) "
                                 + "VALUES (?,?,?,2,'G27 并发修订',1,2,1,4,?,'FIELD_SURVEY','G27 fixture','G27 fixture',?,27001,?,?,2701)")) {
                statement.setLong(1, areaVersion2); statement.setLong(2, PROJECT); statement.setLong(3, areaId);
                statement.setString(4, polygon()); statement.setObject(5, T0.plusSeconds(30));
                statement.setString(6, UUID.randomUUID().toString()); statement.setString(7, "e".repeat(64));
                assertEquals(1, statement.executeUpdate());
            }
            lock.commit();
            try (Statement statement = lock.createStatement()) {
                statement.execute("UNLOCK TABLES");
            }

            JsonNode oldSnapshot = ok(pending.get(60, TimeUnit.SECONDS));
            assertEquals(1, oldSnapshot.path("versions").size());
            assertEquals(Long.toString(areaVersion1), oldSnapshot.path("versions").get(0).path("versionId").asText());
            assertEquals(1, oldSnapshot.path("candidates").size());

            JsonNode newSnapshot = ok(exchange(TENANT, login(27001, TENANT),
                    "/sanitation/geofence/verify/execution", vehicleBody(vehicleId, areaId, T0, T0.plusMinutes(10))));
            assertEquals(2, newSnapshot.path("versions").size());
            assertEquals(Long.toString(areaVersion2), newSnapshot.path("versions").get(1).path("versionId").asText());
            assertEquals(0, newSnapshot.path("candidates").size());
            assertTrue(newSnapshot.path("breaks").toString().contains("AREA_VERSION_CHANGED"));
        } finally {
            if (lock != null) {
                try (Statement statement = lock.createStatement()) {
                    statement.execute("UNLOCK TABLES");
                } catch (Exception ignored) {}
                try { lock.close(); } catch (Exception ignored) {}
            }
            pool.shutdownNow();
            cleanupVehicle(vehicleId);
            cleanupArea(areaId);
        }
    }

    @Test
    void successfulReviewDoesNotMutateAnySanitationBusinessTable() throws Exception {
        Map<String, String> before = factDigest();
        JsonNode response = ok(exchange(TENANT, login(27001, TENANT),
                "/sanitation/geofence/verify/execution", vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10))));
        assertEquals("VEHICLE", response.path("mode").asText());
        assertEquals(1, response.path("candidates").size());
        assertEquals(before, factDigest(), "execution review must not mutate sanitation business facts");
    }

    private static Map<String, String> factDigest() throws Exception {
        Map<String, String> result = new LinkedHashMap<>();
        try (Connection connection = rootDatabase();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(
                     "SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE() "
                             + "AND table_type='BASE TABLE' AND table_name LIKE 'sanitation_%' ORDER BY table_name")) {
            List<String> tables = new ArrayList<>();
            while (rows.next()) tables.add(rows.getString(1));
            for (String table : tables) {
                long count;
                try (Statement countStatement = connection.createStatement();
                     ResultSet countRows = countStatement.executeQuery("SELECT COUNT(*) FROM `" + table + "`")) {
                    countRows.next(); count = countRows.getLong(1);
                }
                String checksum;
                try (Statement sumStatement = connection.createStatement();
                     ResultSet sumRows = sumStatement.executeQuery("CHECKSUM TABLE `" + table + "`")) {
                    sumRows.next(); checksum = sumRows.getString(2);
                }
                result.put(table, count + ":" + checksum);
            }
        }
        return result;
    }
}
