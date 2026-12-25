package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;
import java.util.UUID;

import static cn.iocoder.yudao.server.SanitationBillingCustomerIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G23_HTTP_TEST", matches = "enabled")
class SanitationBillingCustomerSecurityTest {
    @Test
    void grantLifecycleReplaysHistoryAndRejectsPrivilegeBypass() throws Exception {
        String admin = login(23007, TENANT);
        String request = UUID.randomUUID().toString();
        Map<String, Object> grantBody = Map.of("projectId", "23201", "producerId", "23301",
                "userId", "23013", "expectedVersion", "0", "requestId", request,
                "reason", "隔离验证专属客户授权");
        var granted = data(request(PREFIX + "/customer-grant/grant", TENANT, admin, grantBody));
        assertEquals("1", granted.path("version").asText());
        assertTrue(granted.path("validTo").isNull());
        String grantId = granted.path("grantId").asText();
        String validFrom = granted.path("validFrom").asText();
        assertMatches("^[0-9]{4}-[0-9]{2}-[0-9]{2}T.*Z$", validFrom);

        assertEquals(0L, projectMemberCount(23013, PROJECT));
        String customer = login(23013, TENANT);
        var scopes = data(request(PREFIX + "/customer/scopes", TENANT, customer, null));
        assertEquals(1, scopes.path("total").asInt());
        data(request(PREFIX + "/customer/bills?projectId=23201&producerId=23301&month=2026-11",
                TENANT, customer, null));

        var grantReplay = data(request(PREFIX + "/customer-grant/grant", TENANT, admin, grantBody));
        assertEquals(grantId, grantReplay.path("grantId").asText());
        assertEquals("1", grantReplay.path("version").asText());
        assertTrue(grantReplay.path("validTo").isNull());
        expectError(request(PREFIX + "/customer-grant/grant", TENANT, admin,
                Map.of("projectId", "23201", "producerId", "23301", "userId", "23013",
                        "expectedVersion", "0", "requestId", request, "reason", "同请求不同内容")), 409);

        String revokeRequest = UUID.randomUUID().toString();
        Map<String, Object> revokeBody = Map.of("projectId", "23201", "producerId", "23301",
                "userId", "23013", "expectedVersion", "1", "requestId", revokeRequest,
                "reason", "隔离验证撤销");
        var revoked = data(request(PREFIX + "/customer-grant/revoke", TENANT, admin, revokeBody));
        assertEquals(grantId, revoked.path("grantId").asText());
        assertEquals("1", revoked.path("version").asText());
        assertFalse(revoked.path("validTo").isNull());
        expectError(request(PREFIX + "/customer/bills?projectId=23201&producerId=23301&month=2026-11",
                TENANT, customer, null), 403);
        assertEquals(0, data(request(PREFIX + "/customer/scopes", TENANT, customer, null)).path("total").asInt());

        var regranted = data(request(PREFIX + "/customer-grant/grant", TENANT, admin,
                Map.of("projectId", "23201", "producerId", "23301", "userId", "23013",
                        "expectedVersion", "1", "requestId", UUID.randomUUID().toString(),
                        "reason", "隔离验证重新授权")));
        assertEquals("2", regranted.path("version").asText());
        assertTrue(regranted.path("validTo").isNull());

        var revokeReplay = data(request(PREFIX + "/customer-grant/revoke", TENANT, admin, revokeBody));
        assertEquals("1", revokeReplay.path("version").asText());
        assertEquals(revoked.path("validTo").asText(), revokeReplay.path("validTo").asText());
        assertEquals(1, data(request(PREFIX + "/customer/scopes", TENANT, customer, null)).path("total").asInt());
        var replayGrantAfterRegrant = data(request(PREFIX + "/customer-grant/grant", TENANT, admin, grantBody));
        assertTrue(replayGrantAfterRegrant.path("validTo").isNull());
        assertEquals("1", replayGrantAfterRegrant.path("version").asText());

        var history = data(request(PREFIX + "/customer-grant/page?projectId=23201&producerId=23301"
                + "&userId=23013&pageNo=1&pageSize=20", TENANT, admin, null));
        assertEquals(2, history.path("total").asInt());
        assertEquals("2", history.path("list").get(0).path("version").asText());
        assertTrue(history.path("list").get(0).path("validTo").isNull());
        assertEquals("1", history.path("list").get(1).path("version").asText());

        expectError(request(PREFIX + "/customer-grant/grant", TENANT, admin,
                Map.of("projectId", "23201", "producerId", "23301", "userId", "23012",
                        "expectedVersion", "0", "requestId", UUID.randomUUID().toString(),
                        "reason", "跨租户目标拒绝")), 404);

        data(request(PREFIX + "/customer-grant/revoke", TENANT, admin,
                Map.of("projectId", "23201", "producerId", "23302", "userId", "23015",
                        "expectedVersion", "1", "requestId", UUID.randomUUID().toString(),
                        "reason", "禁用账号也可合法撤销")));

        expectError(request(PREFIX + "/customer-grant/grant", TENANT, login(23008, TENANT),
                Map.of("projectId", "23201", "producerId", "23301", "userId", "23014",
                        "expectedVersion", "0", "requestId", UUID.randomUUID().toString(),
                        "reason", "非管理员拒绝")), 403);
        expectError(request(PREFIX + "/customer-grant/grant", TENANT, login(23009, TENANT),
                Map.of("projectId", "23201", "producerId", "23301", "userId", "23014",
                        "expectedVersion", "0", "requestId", UUID.randomUUID().toString(),
                        "reason", "跨项目管理员拒绝")), 403);
        expectError(request(PREFIX + "/customer-grant/page?projectId=23201&producerId=23301",
                TENANT, login(23010, TENANT), null), 403);
        expectError(request(PREFIX + "/customer-grant/page?projectId=23201&producerId=23301",
                TENANT, login(23008, TENANT), null), 403);
    }

    @Test
    void customerAndOperationalScopesAreBidirectionalAndDoNotLeak() throws Exception {
        String customer = login(23011, TENANT);
        var own = data(request(PREFIX + "/customer/bills?projectId=23201&producerId=23301&month=2026-11",
                TENANT, customer, null));
        assertTrue(own.path("list").findValuesAsText("producerId").stream().allMatch("23301"::equals));
        var otherProducer = data(request(PREFIX + "/customer/bills?projectId=23201&producerId=23302&month=2026-11",
                TENANT, customer, null));
        assertEquals(1, otherProducer.path("total").asInt());
        assertEquals("23408", otherProducer.path("list").get(0).path("id").asText());
        assertEquals("23302", otherProducer.path("list").get(0).path("producerId").asText());

        String noGrant = login(23014, TENANT);
        assertEquals(0, data(request(PREFIX + "/customer/scopes", TENANT, noGrant, null)).path("total").asInt());
        expectError(request(PREFIX + "/customer/bills?projectId=23201&producerId=23301&month=2026-11",
                TENANT, noGrant, null), 403);
        String otherTenant = login(23012, 2302);
        expectError(request(PREFIX + "/customer/bills?projectId=23201&producerId=23301&month=2026-11",
                2302, otherTenant, null), 403);
        expectError(request(PREFIX + "/customer/scopes", TENANT, login(23016, TENANT), null), 403);

        expectError(request("/sanitation/billing/bills?projectId=23201&month=2026-11", TENANT, customer, null), 403);
        expectError(request("/sanitation/billing/bill-detail?projectId=23201&month=2026-11&id=23401",
                TENANT, customer, null), 403);
        expectError(request("/sanitation/billing/basis?projectId=23201&month=2026-11&lineId=23601",
                TENANT, customer, null), 403);
        expectError(request("/sanitation/billing/export?projectId=23201&month=2026-11",
                TENANT, customer, null), 403);
        expectError(request("/sanitation/billing/bills?projectId=23202&month=2026-11",
                TENANT, login(23005, TENANT), null), 403);
    }

    @Test
    void receiptInvoiceAndCorrectionPermissionsAreSeparated() throws Exception {
        String paidOperator = login(23003, TENANT);
        String paidRequest = UUID.randomUUID().toString();
        Map<String, Object> paidBody = Map.of("projectId", "23201", "billId", "23413",
                "expectedVersion", "0", "requestId", paidRequest, "action", 1,
                "reason", "仅有收款权限的合法标记", "receiptDate", "2026-12-20", "receiptMethod", 1);
        var paid = data(request(PREFIX + "/settlement/transition", TENANT, paidOperator, paidBody));
        assertEquals("1", paid.path("version").asText());
        expectError(request(PREFIX + "/settlement/transition", TENANT, paidOperator,
                Map.of("projectId", "23201", "billId", "23413", "expectedVersion", "1",
                        "requestId", UUID.randomUUID().toString(), "action", 3,
                        "reason", "缺开票权限", "invoiceDate", "2026-12-20")), 403);
        expectError(request(PREFIX + "/settlement/transition", TENANT, paidOperator,
                Map.of("projectId", "23201", "billId", "23413", "expectedVersion", "1",
                        "requestId", UUID.randomUUID().toString(), "action", 2,
                        "reason", "缺纠错权限")), 403);
        assertEquals(1L, stateCount(TENANT, PROJECT, 23413));

        String invoiceOperator = login(23004, TENANT);
        var invoice = data(request(PREFIX + "/settlement/transition", TENANT, invoiceOperator,
                Map.of("projectId", "23201", "billId", "23420", "expectedVersion", "0",
                        "requestId", UUID.randomUUID().toString(), "action", 3,
                        "reason", "仅有开票权限的合法标记", "invoiceDate", "2026-12-20")));
        assertEquals("1", invoice.path("version").asText());
        assertEquals(0, invoice.path("paidStatus").asInt());
        expectError(request(PREFIX + "/settlement/transition", TENANT, invoiceOperator,
                Map.of("projectId", "23201", "billId", "23420", "expectedVersion", "1",
                        "requestId", UUID.randomUUID().toString(), "action", 1,
                        "reason", "缺收款权限", "receiptDate", "2026-12-20", "receiptMethod", 1)), 403);

        expectError(request(PREFIX + "/settlement/transition", TENANT, login(23002, TENANT),
                Map.of("projectId", "23201", "billId", "23401", "expectedVersion", "0",
                        "requestId", UUID.randomUUID().toString(), "action", 1,
                        "reason", "非管理员拒绝", "receiptDate", "2026-12-20", "receiptMethod", 1)), 403);
        expectError(request(PREFIX + "/settlement/transition", TENANT, login(23017, TENANT),
                Map.of("projectId", "23201", "billId", "23401", "expectedVersion", "0",
                        "requestId", UUID.randomUUID().toString(), "action", 1,
                        "reason", "无动作权限", "receiptDate", "2026-12-20", "receiptMethod", 1)), 403);
        expectError(request(PREFIX + "/settlement/transition", TENANT, login(23019, TENANT),
                Map.of("projectId", "23201", "billId", "23401", "expectedVersion", "0",
                        "requestId", UUID.randomUUID().toString(), "action", 1,
                        "reason", "无基础查询权限", "receiptDate", "2026-12-20", "receiptMethod", 1)), 403);
        expectError(request(PREFIX + "/settlement/transition", TENANT, login(23009, TENANT),
                Map.of("projectId", "23201", "billId", "23401", "expectedVersion", "0",
                        "requestId", UUID.randomUUID().toString(), "action", 1,
                        "reason", "跨项目管理员拒绝", "receiptDate", "2026-12-20", "receiptMethod", 1)), 403);
        expectError(request(PREFIX + "/settlement/transition", TENANT, login(23011, TENANT),
                Map.of("projectId", "23201", "billId", "23401", "expectedVersion", "0",
                        "requestId", UUID.randomUUID().toString(), "action", 1,
                        "reason", "客户不得写运侧状态", "receiptDate", "2026-12-20", "receiptMethod", 1)), 403);

        var reset = data(request(PREFIX + "/settlement/transition", TENANT, login(23005, TENANT),
                Map.of("projectId", "23201", "billId", "23413", "expectedVersion", "1",
                        "requestId", UUID.randomUUID().toString(), "action", 2,
                        "reason", "具备收款和纠错权限的复验")));
        assertEquals("2", reset.path("version").asText());
        assertEquals(0, reset.path("paidStatus").asInt());
    }

    private static void assertMatches(String regex, String value) {
        assertNotNull(value);
        assertTrue(value.matches(regex), value);
    }

    private static long projectMemberCount(long user, long project) throws Exception {
        try (Connection connection = database();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT COUNT(*) FROM sanitation_project_user WHERE tenant_id=2301 "
                             + "AND project_id=? AND user_id=? AND deleted=0")) {
            query.setLong(1, project);
            query.setLong(2, user);
            try (ResultSet row = query.executeQuery()) {
                assertTrue(row.next());
                return row.getLong(1);
            }
        }
    }
}
