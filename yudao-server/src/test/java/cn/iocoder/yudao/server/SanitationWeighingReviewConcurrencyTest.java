package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.server.SanitationWeighingReviewIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G15_HTTP_TEST", matches = "enabled")
class SanitationWeighingReviewConcurrencyTest {
    @Test
    void independentlyLoggedInRequestsSerializeAndReplayOnlyOneVersion() throws Exception {
        var left = login(13401, 1301);
        var right = login(13401, 1301);
        assertNotEquals(left.token(), right.token());
        var first = accept("race", 0, "CONFIRMED", "12.345", child("race", 0, "12.345", "UNRESOLVED"));
        var second = accept("race", 0, "CONFIRMED", "12.345", child("race", 0, "12.345", "UNRESOLVED"));
        assertEquals(List.of(0, 423), race(left, right, first, second));
        var same = accept("race-same", 0, "CONFIRMED", "12.345", child("race-same", 0, "12.345", "UNRESOLVED"));
        assertEquals(List.of(0, 0), race(left, right, same, same));
        for (String key : List.of("race", "race-same")) {
            var history = ok(left.get("/history?weighingId=" + id(key)));
            assertEquals("1", history.path("total").asText());
            assertEquals(1, history.path("list").get(0).path("details").size());
        }
    }

    @Test
    void childInsertFaultRollsBackHeaderAndReviewVersion() throws Exception {
        var admin = login(13401, 1301);
        var input = accept("rollback", 0, "CONFIRMED", "12.345", child("rollback", 0, "12.345", "UNRESOLVED"));
        denied(admin.submit(input));
        assertEquals("0", ok(admin.get("/history?weighingId=" + id("rollback"))).path("total").asText());
        assertEquals(0, ok(admin.record("rollback")).path("record").path("revision").asInt());
    }

    @Test
    void projectLockSerializesReviewAndRevocationAndProtectsReplay() throws Exception {
        var admin = login(13401, 1301);
        var member = login(13403, 1301);
        var first = accept("revoke-first", 0, "CONFIRMED", "12.345",
                child("revoke-first", 0, "12.345", "UNRESOLVED"));
        var second = accept("review-first", 0, "CONFIRMED", "12.345",
                child("review-first", 0, "12.345", "UNRESOLVED"));
        var pool = Executors.newFixedThreadPool(2);
        try (var blocker = probe(); var observer = probe()) {
            long blockerId = scalar(blocker, "SELECT CONNECTION_ID()");
            long version = scalar(observer, """
                    SELECT MAX(version) FROM sanitation_project_user
                    WHERE tenant_id=1301 AND project_id=13202 AND user_id=13403 AND valid_to IS NULL
                    """);
            assertTrue(version > 0);
            assertReviewRows(observer, "revoke-first", 0);
            assertReviewRows(observer, "review-first", 0);

            blocker.setAutoCommit(false);
            assertTrue(scalar(blocker, """
                    SELECT id FROM sanitation_project_user
                    WHERE tenant_id=1301 AND project_id=13202 AND user_id=13403 AND valid_to IS NULL FOR UPDATE
                    """) > 0);
            var revokeFirst = pool.submit(() -> membership(admin, "revoke", version));
            long revokeConnection = waitForLock(observer, "sanitation_project_user", blockerId);
            var reviewWaiting = pool.submit(() -> member.submit(first));
            waitForLock(observer, "sanitation_project", revokeConnection);
            blocker.rollback();
            assertTrue(ok(revokeFirst.get(15, TimeUnit.SECONDS)).asBoolean());
            denied(reviewWaiting.get(15, TimeUnit.SECONDS));
            assertReviewRows(observer, "revoke-first", 0);
            assertTrue(ok(membership(admin, "grant", version)).asBoolean());

            assertEquals(Long.parseLong(id("review-first")), scalar(blocker,
                    "SELECT id FROM sanitation_weighing_record WHERE tenant_id=1301 AND project_id=13202"
                            + " AND id=" + id("review-first") + " FOR UPDATE"));
            var reviewFirst = pool.submit(() -> member.submit(second));
            long reviewConnection = waitForLock(observer, "sanitation_weighing_record", blockerId);
            var revokeWaiting = pool.submit(() -> membership(admin, "revoke", version + 1));
            waitForLock(observer, "sanitation_project", reviewConnection);
            blocker.rollback();
            assertEquals(1, ok(reviewFirst.get(15, TimeUnit.SECONDS)).path("revision").asInt());
            assertTrue(ok(revokeWaiting.get(15, TimeUnit.SECONDS)).asBoolean());
            denied(member.submit(second));
            denied(member.submit(submit("review-first", 1, "EXCLUDED")));
            assertReviewRows(observer, "review-first", 1);
            assertTrue(ok(membership(admin, "grant", version + 1)).asBoolean());
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(20, TimeUnit.SECONDS));
        }
    }

    private static com.fasterxml.jackson.databind.JsonNode membership(Session admin, String operation, long version)
            throws Exception {
        return http("POST", "/admin-api/sanitation/project-user/" + operation, admin.tenant(), admin.token(),
                Map.of("projectId", 13202L, "userId", 13403L, "expectedVersion", version, "accessRole", 0));
    }

    private static Connection probe() throws Exception {
        String port = System.getenv("ENG002G15_PROBE_PORT");
        String uuid = System.getenv("ENG002G15_PROBE_UUID");
        String password = System.getenv("ENG002G15_PROBE_PASSWORD");
        assertNotNull(port);
        assertNotNull(uuid);
        assertNotNull(password);
        assertTrue(port.matches("[1-9][0-9]{3,4}") && Integer.parseInt(port) > 1024
                && Integer.parseInt(port) <= 65535 && !port.equals("3306"));
        var connection = DriverManager.getConnection("jdbc:mysql://127.0.0.1:" + port
                + "/sanitation_lab?sslMode=REQUIRED&connectTimeout=3000&socketTimeout=5000", "lab_g15_probe", password);
        try {
            try (var statement = connection.createStatement();
                 var row = statement.executeQuery("""
                         SELECT @@server_uuid, @@report_host, DATABASE(), CURRENT_USER(), @@session.time_zone
                         """)) {
                assertTrue(row.next());
                assertEquals(uuid, row.getString(1));
                assertEquals("eng002g15-isolated", row.getString(2));
                assertEquals("sanitation_lab", row.getString(3));
                assertEquals("lab_g15_probe@%", row.getString(4));
                assertEquals("+00:00", row.getString(5));
            }
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            return connection;
        } catch (Exception | AssertionError failure) {
            connection.close();
            throw failure;
        }
    }

    private static long scalar(Connection connection, String sql) throws Exception {
        try (var statement = connection.createStatement(); var row = statement.executeQuery(sql)) {
            assertTrue(row.next());
            return row.getLong(1);
        }
    }

    private static void assertReviewRows(Connection observer, String fixture, long count) throws Exception {
        String where = " WHERE tenant_id=1301 AND project_id=13202 AND weighing_id=" + id(fixture);
        assertEquals(count, scalar(observer, "SELECT COUNT(*) FROM sanitation_weighing_review" + where));
        assertEquals(count, scalar(observer, "SELECT COUNT(*) FROM sanitation_weighing_review_detail" + where));
    }

    private static long waitForLock(Connection observer, String table, long blockerId) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        try (var statement = observer.prepareStatement("""
                SELECT requester.PROCESSLIST_ID, isolation_level.VARIABLE_VALUE, autocommit.VARIABLE_VALUE
                FROM performance_schema.data_lock_waits wait
                JOIN performance_schema.data_locks locked
                  ON locked.ENGINE_LOCK_ID=wait.REQUESTING_ENGINE_LOCK_ID
                JOIN performance_schema.threads requester ON requester.THREAD_ID=wait.REQUESTING_THREAD_ID
                JOIN performance_schema.threads blocker ON blocker.THREAD_ID=wait.BLOCKING_THREAD_ID
                JOIN performance_schema.variables_by_thread isolation_level
                  ON isolation_level.THREAD_ID=requester.THREAD_ID
                  AND isolation_level.VARIABLE_NAME='transaction_isolation'
                JOIN performance_schema.variables_by_thread autocommit
                  ON autocommit.THREAD_ID=requester.THREAD_ID AND autocommit.VARIABLE_NAME='autocommit'
                WHERE blocker.PROCESSLIST_ID=? AND locked.OBJECT_SCHEMA='sanitation_lab'
                  AND locked.OBJECT_NAME=? AND locked.LOCK_TYPE='RECORD'
                """)) {
            statement.setLong(1, blockerId);
            statement.setString(2, table);
            do {
                try (var row = statement.executeQuery()) {
                    if (row.next()) {
                        long requesterId = row.getLong(1);
                        assertNotEquals(blockerId, requesterId);
                        assertEquals("READ-COMMITTED", row.getString(2));
                        assertEquals("OFF", row.getString(3));
                        System.out.printf("Observed %s record wait: connection %d blocked by %d, READ COMMITTED%n",
                                table, requesterId, blockerId);
                        return requesterId;
                    }
                }
                Thread.sleep(25);
            } while (System.nanoTime() < deadline);
        }
        return fail("No observed record-lock wait on " + table);
    }

    private static List<Integer> race(Session left, Session right, Map<String, Object> a, Map<String, Object> b) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CyclicBarrier(2);
        try {
            var x = pool.submit(() -> { start.await(5, TimeUnit.SECONDS); return left.submit(a).path("code").asInt(-1); });
            var y = pool.submit(() -> { start.await(5, TimeUnit.SECONDS); return right.submit(b).path("code").asInt(-1); });
            return List.of(x.get(20, TimeUnit.SECONDS), y.get(20, TimeUnit.SECONDS)).stream().sorted().toList();
        } finally {
            pool.shutdownNow();
        }
    }
}
