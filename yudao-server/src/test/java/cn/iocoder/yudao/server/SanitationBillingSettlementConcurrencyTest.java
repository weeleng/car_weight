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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.server.SanitationBillingCustomerIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G23_HTTP_TEST", matches = "enabled")
class SanitationBillingSettlementConcurrencyTest {
    @Test
    void idempotencyReplaysHistoricalResultAndConflictsByContentOrActor() throws Exception {
        String actor = login(23005, TENANT);
        String requestId = UUID.randomUUID().toString();
        Map<String, Object> paidBody = Map.of("projectId", "23201", "billId", "23414",
                "expectedVersion", "0", "requestId", requestId, "action", 1,
                "reason", "幂等正式标记", "receiptDate", "2026-12-20", "receiptMethod", 2,
                "receiptRef", "WIRE-14");
        var paid = data(request(PREFIX + "/settlement/transition", TENANT, actor, paidBody));
        assertEquals("1", paid.path("version").asText());

        data(request(PREFIX + "/settlement/transition", TENANT, actor, Map.of(
                "projectId", "23201", "billId", "23414", "expectedVersion", "1",
                "requestId", UUID.randomUUID().toString(), "action", 3,
                "reason", "后续独立开票", "invoiceDate", "2026-12-21", "invoiceRef", "INV-14")));
        var replay = data(request(PREFIX + "/settlement/transition", TENANT, actor, paidBody));
        assertEquals("1", replay.path("version").asText());
        assertEquals(1, replay.path("paidStatus").asInt());
        assertEquals(0, replay.path("invoiceStatus").asInt());
        assertEquals(1L, logCount(TENANT, PROJECT, requestId));

        expectError(request(PREFIX + "/settlement/transition", TENANT, actor, Map.of(
                "projectId", "23201", "billId", "23414", "expectedVersion", "0",
                "requestId", requestId, "action", 1, "reason", "同请求异内容",
                "receiptDate", "2026-12-20", "receiptMethod", 2, "receiptRef", "WIRE-DIFFERENT")), 409);
        expectError(request(PREFIX + "/settlement/transition", TENANT, login(23006, TENANT), paidBody), 409);
        assertEquals(1L, logCount(TENANT, PROJECT, requestId));
    }

    @Test
    void concurrentRequestAndVersionWritesLeaveOnlyOneCommand() throws Exception {
        String actor = login(23005, TENANT);
        String requestId = UUID.randomUUID().toString();
        Map<String, Object> sameBody = Map.of("projectId", "23201", "billId", "23415",
                "expectedVersion", "0", "requestId", requestId, "action", 1,
                "reason", "同请求并发幂等", "receiptDate", "2026-12-20", "receiptMethod", 1);
        var barrier = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            Future<JsonNode> first = pool.submit(() -> sendTogether(sameBody, actor, barrier));
            Future<JsonNode> second = pool.submit(() -> sendTogether(sameBody, actor, barrier));
            var firstReply = first.get(35, TimeUnit.SECONDS);
            var secondReply = second.get(35, TimeUnit.SECONDS);
            assertEquals(0, firstReply.path("code").asInt());
            assertEquals(0, secondReply.path("code").asInt());
            assertEquals("1", firstReply.path("data").path("version").asText());
            assertEquals("1", secondReply.path("data").path("version").asText());
            assertEquals(1L, logCount(TENANT, PROJECT, requestId));

            var versionBarrier = new CyclicBarrier(2);
            Map<String, Object> paid = Map.of("projectId", "23201", "billId", "23416",
                    "expectedVersion", "0", "requestId", UUID.randomUUID().toString(), "action", 1,
                    "reason", "同版本付款请求", "receiptDate", "2026-12-20", "receiptMethod", 1);
            Map<String, Object> invoiced = Map.of("projectId", "23201", "billId", "23416",
                    "expectedVersion", "0", "requestId", UUID.randomUUID().toString(), "action", 3,
                    "reason", "同版本开票请求", "invoiceDate", "2026-12-20");
            Future<JsonNode> winnerOne = pool.submit(() -> sendTogether(paid, actor, versionBarrier));
            Future<JsonNode> winnerTwo = pool.submit(() -> sendTogether(invoiced, actor, versionBarrier));
            var replyOne = winnerOne.get(35, TimeUnit.SECONDS);
            var replyTwo = winnerTwo.get(35, TimeUnit.SECONDS);
            List<JsonNode> replies = List.of(replyOne, replyTwo);
            assertEquals(1, replies.stream().filter(reply -> reply.path("code").asInt() == 0).count());
            assertEquals(1, replies.stream().filter(reply -> reply.path("code").asInt() == 409).count());
            assertEquals(1L, stateCount(TENANT, PROJECT, 23416));
            assertEquals(1L, logCountBill(TENANT, PROJECT, 23416));

            var left = data(request(PREFIX + "/settlement/transition", TENANT, actor, Map.of(
                    "projectId", "23201", "billId", "23417", "expectedVersion", "0",
                    "requestId", UUID.randomUUID().toString(), "action", 1,
                    "reason", "独立账单甲", "receiptDate", "2026-12-20", "receiptMethod", 1)));
            var right = data(request(PREFIX + "/settlement/transition", TENANT, actor, Map.of(
                    "projectId", "23201", "billId", "23423", "expectedVersion", "0",
                    "requestId", UUID.randomUUID().toString(), "action", 3,
                    "reason", "独立账单乙", "invoiceDate", "2026-12-20")));
            assertEquals("1", left.path("version").asText());
            assertEquals("1", right.path("version").asText());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void lockWaitRechecksProjectMembershipAndActionPermission() throws Exception {
        String actor = login(23005, TENANT);
        String memberRequest = UUID.randomUUID().toString();
        Map<String, Object> memberBody = Map.of("projectId", "23201", "billId", "23419",
                "expectedVersion", "0", "requestId", memberRequest, "action", 1,
                "reason", "等待项目锁后撤项目授权", "receiptDate", "2026-12-20", "receiptMethod", 1);
        var memberReply = executeWhileLocked(23201,
                () -> request(PREFIX + "/settlement/transition", TENANT, actor, memberBody),
                () -> executeUpdate("UPDATE sanitation_project_user SET valid_to=UTC_TIMESTAMP(3), "
                        + "updater='g23-test' WHERE tenant_id=2301 AND project_id=23201 "
                        + "AND user_id=23005 AND valid_to IS NULL"));
        expectError(memberReply, 403);
        assertEquals(0L, stateCount(TENANT, PROJECT, 23419));
        assertEquals(0L, logCount(TENANT, PROJECT, memberRequest));
        executeUpdate("UPDATE sanitation_project_user SET valid_to=NULL, updater='g23-test' "
                + "WHERE tenant_id=2301 AND project_id=23201 AND user_id=23005 AND version=1");
        data(request(PREFIX + "/settlement/transition", TENANT, actor, memberBody));
        assertEquals(1L, stateCount(TENANT, PROJECT, 23419));

        String sysAdmin = login(23020, TENANT);
        long roleId = roleId("g23_full");
        List<Long> allMenus = roleMenus(roleId);
        long receiptMenu = menuId("sanitation:billing:receipt");
        List<Long> withoutReceipt = new ArrayList<>(allMenus);
        withoutReceipt.remove(receiptMenu);
        assertTrue(withoutReceipt.size() < allMenus.size());
        String actionRequest = UUID.randomUUID().toString();
        Map<String, Object> actionBody = Map.of("projectId", "23201", "billId", "23422",
                "expectedVersion", "0", "requestId", actionRequest, "action", 1,
                "reason", "等待项目锁后撤动作权限", "receiptDate", "2026-12-20", "receiptMethod", 1);
        var actionReply = executeWhileLocked(23201,
                () -> request(PREFIX + "/settlement/transition", TENANT, actor, actionBody),
                () -> data(request("/system/permission/assign-role-menu", TENANT, sysAdmin,
                        Map.of("roleId", roleId, "menuIds", withoutReceipt))));
        expectError(actionReply, 403);
        assertEquals(0L, stateCount(TENANT, PROJECT, 23422));
        assertEquals(0L, logCount(TENANT, PROJECT, actionRequest));
        data(request("/system/permission/assign-role-menu", TENANT, sysAdmin,
                Map.of("roleId", roleId, "menuIds", allMenus)));
        data(request(PREFIX + "/settlement/transition", TENANT, actor, actionBody));
        assertEquals(1L, stateCount(TENANT, PROJECT, 23422));
    }

    @Test
    void logFailureRollsBackFirstInsertAndExistingUpdate() throws Exception {
        String actor = login(23005, TENANT);
        String firstRequest = UUID.randomUUID().toString();
        Map<String, Object> firstBody = Map.of("projectId", "23201", "billId", "23418",
                "expectedVersion", "0", "requestId", firstRequest, "action", 1,
                "reason", "验证首写日志故障回滚", "receiptDate", "2026-12-20", "receiptMethod", 1);
        installFaultTrigger();
        try {
            expectFailure(request(PREFIX + "/settlement/transition", TENANT, actor, firstBody));
            assertEquals(0L, stateCount(TENANT, PROJECT, 23418));
            assertEquals(0L, logCount(TENANT, PROJECT, firstRequest));
        } finally {
            dropFaultTrigger();
        }
        data(request(PREFIX + "/settlement/transition", TENANT, actor, firstBody));
        assertEquals(1L, stateCount(TENANT, PROJECT, 23418));

        String secondRequest = UUID.randomUUID().toString();
        Map<String, Object> secondBody = Map.of("projectId", "23201", "billId", "23418",
                "expectedVersion", "1", "requestId", secondRequest, "action", 2,
                "reason", "验证已有状态更新日志故障回滚");
        installFaultTrigger();
        try {
            expectFailure(request(PREFIX + "/settlement/transition", TENANT, actor, secondBody));
            assertEquals(1, stateRow(TENANT, PROJECT, 23418).get(0));
            assertEquals(1, stateRow(TENANT, PROJECT, 23418).get(1));
            assertEquals(0L, logCount(TENANT, PROJECT, secondRequest));
        } finally {
            dropFaultTrigger();
        }
        var recovered = data(request(PREFIX + "/settlement/transition", TENANT, actor, secondBody));
        assertEquals("2", recovered.path("version").asText());
        assertEquals(0, recovered.path("paidStatus").asInt());
    }

    private static JsonNode sendTogether(Map<String, Object> body, String token, CyclicBarrier barrier)
            throws Exception {
        barrier.await(10, TimeUnit.SECONDS);
        return request(PREFIX + "/settlement/transition", TENANT, token, body);
    }

    private static JsonNode executeWhileLocked(long project, ThrowingSupplier<JsonNode> request,
                                               ThrowingAction whileWaiting) throws Exception {
        var pool = Executors.newSingleThreadExecutor();
        try (Connection blocker = database()) {
            blocker.setAutoCommit(false);
            try (PreparedStatement query = blocker.prepareStatement(
                    "SELECT id FROM sanitation_project WHERE tenant_id=? AND id=? FOR UPDATE")) {
                query.setLong(1, TENANT);
                query.setLong(2, project);
                try (ResultSet row = query.executeQuery()) {
                    assertTrue(row.next());
                    Future<JsonNode> response = pool.submit(request::get);
                    awaitLockWait(project);
                    whileWaiting.run();
                    blocker.rollback();
                    return response.get(35, TimeUnit.SECONDS);
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static void awaitLockWait(long project) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (System.nanoTime() < deadline) {
            try (Connection connection = database();
                 PreparedStatement query = connection.prepareStatement(
                         "SELECT COUNT(*) FROM performance_schema.data_locks "
                                 + "WHERE OBJECT_SCHEMA=DATABASE() AND OBJECT_NAME='sanitation_project' "
                                 + "AND LOCK_STATUS='WAITING'");
                 ResultSet row = query.executeQuery()) {
                assertTrue(row.next());
                if (row.getLong(1) > 0) return;
            }
            Thread.sleep(50);
        }
        fail("Transition did not wait for the project row lock");
    }

    private static void installFaultTrigger() throws Exception {
        try (Connection connection = database(); Statement statement = connection.createStatement()) {
            statement.execute("CREATE TRIGGER g23_fault_log BEFORE INSERT ON sanitation_billing_bill_settlement_log "
                    + "FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='G23 injected log failure'");
        }
    }

    private static void dropFaultTrigger() throws Exception {
        try (Connection connection = database(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TRIGGER IF EXISTS g23_fault_log");
        }
    }

    private static void expectFailure(JsonNode reply) {
        assertNotEquals(0, reply.path("code").asInt());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode());
    }

    private static long logCount(long tenant, long project, String request) throws Exception {
        try (Connection connection = database();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT COUNT(*) FROM sanitation_billing_bill_settlement_log "
                             + "WHERE tenant_id=? AND project_id=? AND request_id=?")) {
            query.setLong(1, tenant);
            query.setLong(2, project);
            query.setString(3, request);
            try (ResultSet row = query.executeQuery()) {
                assertTrue(row.next());
                return row.getLong(1);
            }
        }
    }

    private static long logCountBill(long tenant, long project, long bill) throws Exception {
        try (Connection connection = database();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT COUNT(*) FROM sanitation_billing_bill_settlement_log "
                             + "WHERE tenant_id=? AND project_id=? AND bill_id=?")) {
            query.setLong(1, tenant);
            query.setLong(2, project);
            query.setLong(3, bill);
            try (ResultSet row = query.executeQuery()) {
                assertTrue(row.next());
                return row.getLong(1);
            }
        }
    }

    private static List<Integer> stateRow(long tenant, long project, long bill) throws Exception {
        try (Connection connection = database();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT version,paid_status FROM sanitation_billing_bill_settlement "
                             + "WHERE tenant_id=? AND project_id=? AND bill_id=?")) {
            query.setLong(1, tenant);
            query.setLong(2, project);
            query.setLong(3, bill);
            try (ResultSet row = query.executeQuery()) {
                assertTrue(row.next());
                return List.of(row.getInt(1), row.getInt(2));
            }
        }
    }

    private static long roleId(String code) throws Exception {
        try (Connection connection = database();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT id FROM system_role WHERE tenant_id=2301 AND code=? AND deleted=0")) {
            query.setString(1, code);
            try (ResultSet row = query.executeQuery()) {
                assertTrue(row.next());
                return row.getLong(1);
            }
        }
    }

    private static List<Long> roleMenus(long roleId) throws Exception {
        try (Connection connection = database();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT menu_id FROM system_role_menu WHERE tenant_id=2301 AND role_id=? ORDER BY menu_id")) {
            query.setLong(1, roleId);
            List<Long> result = new ArrayList<>();
            try (ResultSet row = query.executeQuery()) {
                while (row.next()) result.add(row.getLong(1));
            }
            return result;
        }
    }

    private static long menuId(String permission) throws Exception {
        try (Connection connection = database();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT id FROM system_menu WHERE permission=? AND deleted=0 ORDER BY id LIMIT 1")) {
            query.setString(1, permission);
            try (ResultSet row = query.executeQuery()) {
                assertTrue(row.next());
                return row.getLong(1);
            }
        }
    }

    private static void executeUpdate(String sql) throws Exception {
        try (Connection connection = database(); Statement statement = connection.createStatement()) {
            assertEquals(1, statement.executeUpdate(sql));
        }
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> { T get() throws Exception; }

    @FunctionalInterface
    private interface ThrowingAction { void run() throws Exception; }
}
