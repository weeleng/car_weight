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
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G23_HTTP_TEST", matches = "enabled")
class SanitationBillingCustomerIntegrationTest {
    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    static final ObjectMapper JSON = new ObjectMapper();
    static final String PREFIX = "/sanitation/billing";
    static final long TENANT = 2301;
    static final long PROJECT = 23201;
    static final long PRODUCER = 23301;

    @Test
    void customerListsConfirmedOnlyWithConsistentSignedTotalsAndMinimalDetail() throws Exception {
        String token = login(23011, TENANT);
        var scopes = data(request(PREFIX + "/customer/scopes?pageNo=1&pageSize=100", TENANT, token, null));
        assertTrue(scopes.path("total").asInt() >= 3);
        assertTrue(scopes.path("list").findValuesAsText("projectId").contains("23201"));
        assertTrue(scopes.path("list").findValuesAsText("producerId").contains("23301"));
        assertTrue(scopes.path("list").findValuesAsText("producerId").contains("23302"));

        var page = data(request(PREFIX + "/customer/bills?projectId=23201&producerId=23301&month=2026-11"
                + "&pageNo=1&pageSize=100", TENANT, token, null));
        assertEquals(5, page.path("total").asInt());
        assertEquals("120.75", page.path("confirmedOriginal").asText());
        assertEquals("5.00", page.path("confirmedAdjustment").asText());
        assertEquals("125.75", page.path("confirmedReceivable").asText());
        assertEquals(List.of("23405", "23404", "23403", "23402", "23401"),
                page.path("list").findValuesAsText("id"));
        var rows = index(page.path("list"));
        assertFalse(rows.get("23405").path("applicable").asBoolean());
        assertTrue(rows.get("23405").path("paidStatus").isNull());
        assertTrue(rows.get("23405").path("invoiceStatus").isNull());
        assertFalse(rows.get("23404").path("applicable").asBoolean());
        assertEquals("-10.00", rows.get("23404").path("amount").asText());
        assertTrue(rows.get("23401").path("applicable").asBoolean());
        assertEquals(0, rows.get("23401").path("paidStatus").asInt());
        assertEquals(0, rows.get("23401").path("invoiceStatus").asInt());
        assertEquals("100.25", rows.get("23401").path("amount").asText());
        assertEquals("G23 主责任主体", rows.get("23401").path("producerNameSnapshot").asText());
        assertFalse(rows.containsKey("23406"));
        assertFalse(rows.containsKey("23407"));

        var detail = data(request(PREFIX + "/customer/bill-detail?projectId=23201&producerId=23301"
                + "&billId=23401&pageNo=1&pageSize=20", TENANT, token, null));
        assertEquals("100.25", detail.path("customerBill").path("amount").asText());
        assertEquals(1, detail.path("lines").path("total").asInt());
        var line = detail.path("lines").path("list").get(0);
        assertEquals("10.000", line.path("weightKg").asText());
        assertEquals("10.025000", line.path("unitPrice").asText());
        assertEquals("100.25", line.path("amount").asText());
        assertTrue(line.path("ruleId").isMissingNode());
        assertTrue(line.path("ruleSnapshot").isMissingNode());
        assertTrue(line.path("sourceSnapshot").isMissingNode());

        expectError(request(PREFIX + "/customer/bill-detail?projectId=23201&producerId=23301"
                + "&billId=23406&pageNo=1&pageSize=20", TENANT, token, null), 404);
    }

    @Test
    void statusBatchIsAtomicBoundedAndNeverBackfillsState() throws Exception {
        String token = login(23005, TENANT);
        var result = data(request(PREFIX + "/settlement/status/batch", TENANT, token,
                Map.of("projectId", "23201", "billIds", List.of("23401", "23404", "23406"))));
        var rows = index(result);
        assertTrue(rows.get("23401").path("applicable").asBoolean());
        assertEquals("0", rows.get("23401").path("version").asText());
        assertEquals(0, rows.get("23401").path("paidStatus").asInt());
        assertEquals(0, rows.get("23401").path("invoiceStatus").asInt());
        assertFalse(rows.get("23404").path("applicable").asBoolean());
        assertTrue(rows.get("23404").path("version").isNull());
        assertFalse(rows.get("23406").path("applicable").asBoolean());

        expectError(request(PREFIX + "/settlement/status/batch", TENANT, token,
                Map.of("projectId", "23201", "billIds", List.of())), 400);
        expectError(request(PREFIX + "/settlement/status/batch", TENANT, token,
                Map.of("projectId", "23201", "billIds", List.of("23401", "23401"))), 400);
        expectError(request(PREFIX + "/settlement/status/batch", TENANT, token,
                Map.of("projectId", "23201", "billIds", List.of("23401", "23410"))), 404);
        assertEquals(0L, stateCount(TENANT, PROJECT, 23401));
        assertEquals(0L, stateCount(TENANT, PROJECT, 23406));
    }

    @Test
    void paymentInvoiceCorrectionLifecycleIsIndependentAndAudited() throws Exception {
        String token = login(23005, TENANT);
        String paidRequest = UUID.randomUUID().toString();
        var paid = data(request(PREFIX + "/settlement/transition", TENANT, token, Map.of(
                "projectId", "23201", "billId", "23412", "expectedVersion", "0",
                "requestId", paidRequest, "action", 1, "reason", "人工核实全额到账",
                "receiptDate", "2026-12-20", "receiptMethod", 1, "receiptRef", "R-INT-1")));
        assertEquals("1", paid.path("version").asText());
        assertEquals(1, paid.path("paidStatus").asInt());
        assertEquals(0, paid.path("invoiceStatus").asInt());
        assertEquals("2026-12-20", paid.path("receiptDate").asText());

        var invoiced = data(request(PREFIX + "/settlement/transition", TENANT, token, Map.of(
                "projectId", "23201", "billId", "23412", "expectedVersion", "1",
                "requestId", UUID.randomUUID().toString(), "action", 3, "reason", "外部财税渠道已开票",
                "invoiceDate", "2026-12-21", "invoiceRef", "INV-INT-1")));
        assertEquals("2", invoiced.path("version").asText());
        assertEquals(1, invoiced.path("paidStatus").asInt());
        assertEquals(1, invoiced.path("invoiceStatus").asInt());

        var resetPaid = data(request(PREFIX + "/settlement/transition", TENANT, token, Map.of(
                "projectId", "23201", "billId", "23412", "expectedVersion", "2",
                "requestId", UUID.randomUUID().toString(), "action", 2, "reason", "原收款标记录入错误")));
        assertEquals("3", resetPaid.path("version").asText());
        assertEquals(0, resetPaid.path("paidStatus").asInt());
        assertEquals(1, resetPaid.path("invoiceStatus").asInt());
        assertTrue(resetPaid.path("receiptDate").isNull());
        assertTrue(resetPaid.path("receiptMethod").isNull());

        var resetInvoice = data(request(PREFIX + "/settlement/transition", TENANT, token, Map.of(
                "projectId", "23201", "billId", "23412", "expectedVersion", "3",
                "requestId", UUID.randomUUID().toString(), "action", 4, "reason", "原开票标记录入错误")));
        assertEquals("4", resetInvoice.path("version").asText());
        assertEquals(0, resetInvoice.path("invoiceStatus").asInt());
        assertTrue(resetInvoice.path("invoiceDate").isNull());

        var logs = data(request(PREFIX + "/settlement/logs?projectId=23201&billId=23412&pageNo=1&pageSize=20",
                TENANT, token, null));
        assertEquals(4, logs.path("total").asInt());
        assertEquals(4, logs.path("list").get(0).path("action").asInt());
        assertEquals(1, logs.path("list").get(3).path("action").asInt());
        assertEquals("88.88", logs.path("list").get(3).path("billAmount").asText());
        assertEquals("23005", logs.path("list").get(3).path("actorUserId").asText());
        assertEquals("0", logs.path("list").get(3).path("fromVersion").asText());
        assertEquals("1", logs.path("list").get(3).path("toVersion").asText());
        assertEquals("人工核实全额到账", logs.path("list").get(3).path("reason").asText());
        assertEquals("0", logs.path("list").get(3).path("before").path("version").asText());

        String future = LocalDate.now(ZoneId.of("Asia/Shanghai")).plusDays(1).toString();
        expectError(request(PREFIX + "/settlement/transition", TENANT, token, Map.of(
                "projectId", "23201", "billId", "23412", "expectedVersion", "4",
                "requestId", UUID.randomUUID().toString(), "action", 1, "reason", "未来日期拒绝",
                "receiptDate", future, "receiptMethod", 1)), 400);
        expectError(request(PREFIX + "/settlement/transition", TENANT, token, Map.of(
                "projectId", "23201", "billId", "23412", "expectedVersion", "4",
                "requestId", UUID.randomUUID().toString(), "action", 1, "reason", "伪造金额拒绝",
                "receiptDate", "2026-12-20", "receiptMethod", 1, "amount", "0.01")), 400);
        expectError(request(PREFIX + "/settlement/transition", TENANT, token, Map.of(
                "projectId", "23201", "billId", "23406", "expectedVersion", "0",
                "requestId", UUID.randomUUID().toString(), "action", 1, "reason", "草稿拒绝",
                "receiptDate", "2026-12-20", "receiptMethod", 1)), 409);
        expectError(request(PREFIX + "/settlement/transition", TENANT, token, Map.of(
                "projectId", "23201", "billId", "23405", "expectedVersion", "0",
                "requestId", UUID.randomUUID().toString(), "action", 1, "reason", "零额拒绝",
                "receiptDate", "2026-12-20", "receiptMethod", 1)), 409);
    }

    static Map<String, JsonNode> index(JsonNode array) {
        Map<String, JsonNode> result = new java.util.LinkedHashMap<>();
        array.forEach(node -> result.put(node.path("billId").asText(node.path("id").asText()), node));
        return result;
    }

    static String login(long user, long tenant) throws Exception {
        var payload = Map.of("username", username(user),
                "password", requiredEnv("ENG002G23_USER_" + user));
        return data(request("/system/auth/login", tenant, null, payload)).path("accessToken").asText();
    }

    static String username(long user) {
        return "eng23u" + user;
    }

    static JsonNode request(String path, long tenant, String token, Object body) throws Exception {
        int port = Integer.parseInt(requiredEnv("ENG002G23_HTTP_PORT"));
        assertTrue(port > 1024 && port != 3306);
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/admin-api" + path))
                .timeout(Duration.ofSeconds(30)).header("tenant-id", Long.toString(tenant));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        var response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return JSON.readTree(response.body());
    }

    static JsonNode data(JsonNode reply) {
        assertEquals(0, reply.path("code").asInt(-1), () -> reply.path("msg").asText());
        return reply.path("data");
    }

    static void expectError(JsonNode reply, int code) {
        assertEquals(code, reply.path("code").asInt(-1), () -> reply.toString());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode());
    }

    static Connection database() throws Exception {
        return DriverManager.getConnection(requiredEnv("ENG002G23_DB_URL"),
                requiredEnv("ENG002G23_DB_USER"),
                requiredEnv("ENG002G23_DB_PASSWORD"));
    }

    static long stateCount(long tenant, long project, long bill) throws Exception {
        try (Connection connection = database();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT COUNT(*) FROM sanitation_billing_bill_settlement "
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

    static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Missing isolated env " + name);
        return value;
    }
}
