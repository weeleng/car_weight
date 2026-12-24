package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G21_HTTP_TEST", matches = "enabled")
class SanitationAnalysisIntegrationTest {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String ROUTE = "/sanitation/analysis";
    private static final String PROJECT = "13201";
    private static final String MONTH = "2026-11";
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    @Test
    void weighingMatchesG16AndPreservesUnknownZeroBoundaryAndParentChildSemantics() throws Exception {
        String token = login(13401, 1301);
        JsonNode result = data(monthly(token, 1301, PROJECT, MONTH, "WEIGHING"));
        assertEquals(PROJECT, result.path("projectId").asText());
        assertEquals(MONTH, result.path("month").asText());
        assertEquals("2026-10-31T16:00:00Z", result.path("from").asText());
        assertEquals("2026-11-30T16:00:00Z", result.path("to").asText());
        assertEquals("2026-11-30T16:00:00Z", result.path("cutoff").asText());
        assertEquals("Asia/Shanghai", result.path("timezone").asText());
        assertEquals(List.of("WEIGHING"), JSON.convertValue(result.path("sections"), List.class));
        assertTrue(result.path("weighing").isObject());
        assertTrue(result.path("task").isMissingNode());
        assertTrue(result.path("delivery").isMissingNode());
        assertTrue(result.path("billing").isMissingNode());

        JsonNode weighing = result.path("weighing");
        JsonNode overview = weighing.path("overview");
        assertTextual(overview, "recordCount", "effectiveCount", "effectiveKg", "assignedKg",
                "unassignedKg", "unallocatableKg", "conservationErrorCount", "conservationDifferenceKg",
                "effectiveWeightKnownCount", "effectiveWeightUnknownCount");
        assertEquals("7", overview.path("recordCount").asText());
        assertEquals("4", overview.path("effectiveCount").asText());
        assertDecimal(overview.path("effectiveKg"), "155.000");
        assertDecimal(overview.path("assignedKg"), "115.000");
        assertDecimal(overview.path("unassignedKg"), "0");
        assertDecimal(overview.path("unallocatableKg"), "40.000");
        assertEquals("0", overview.path("conservationErrorCount").asText());
        assertDecimal(overview.path("conservationDifferenceKg"), "0");
        assertEquals("4", overview.path("effectiveWeightKnownCount").asText());
        assertEquals("0", overview.path("effectiveWeightUnknownCount").asText());
        assertEquals("TRUSTED_OCCURRED_AT[from,cutoff)", weighing.path("timeBasis").asText());
        assertTrue(weighing.path("qualityTimeBasis").asText().contains("not additive"));

        var trend = mapByKey(weighing.path("trend"), "period");
        assertEquals("2", trend.get("2026-11-01").path("recordCount").asText());
        assertDecimal(trend.get("2026-11-01").path("effectiveKg"), "65.000");
        assertDecimal(trend.get("2026-11-02").path("effectiveKg"), "50.000");
        assertDecimal(trend.get("2026-11-03").path("effectiveKg"), "40.000");
        assertTrue(trend.get("2026-11-10").path("effectiveKg").isNull());

        String from = "2026-10-31T16:00:00Z";
        String to = "2026-11-30T16:00:00Z";
        JsonNode g16Overview = data(request("/sanitation/statistics/overview?projectId=" + PROJECT
                + "&from=" + enc(from) + "&to=" + enc(to), 1301, token, null)).path("summary");
        for (String field : List.of("recordCount", "effectiveCount", "effectiveKg", "assignedKg",
                "unassignedKg", "unallocatableKg", "conservationErrorCount", "conservationDifferenceKg")) {
            assertSameDecimalOrText(overview.path(field), g16Overview.path(field), field);
        }
        JsonNode g16Trend = data(request("/sanitation/statistics/trend?granularity=DAY&projectId=" + PROJECT
                + "&from=" + enc(from) + "&to=" + enc(to), 1301, token, null)).path("list");
        var g16ByPeriod = mapByKey(g16Trend, "period");
        assertEquals(g16ByPeriod.keySet(), trend.keySet());
        for (var entry : trend.entrySet()) {
            var reference = g16ByPeriod.get(entry.getKey());
            assertSameDecimalOrText(entry.getValue().path("recordCount"), reference.path("recordCount"), "recordCount");
            assertSameDecimalOrText(entry.getValue().path("effectiveKg"), reference.path("effectiveKg"), "effectiveKg");
        }
        JsonNode g16Quality = data(request("/sanitation/statistics/quality?projectId=" + PROJECT
                + "&from=" + enc(from) + "&to=" + enc(to), 1301, token, null)).path("summary");
        JsonNode quality = weighing.path("quality");
        for (String field : List.of("untrustedTimeCount", "unknownWasteCount", "pendingCount",
                "confirmedCount", "correctedCount", "excludedCount", "needsEvidenceCount", "unallocatableCount")) {
            assertEquals(g16Quality.path(field).asText(), quality.path(field).asText(), field);
        }
        assertEquals("1", quality.path("untrustedTimeCount").asText());
        assertEquals("2", quality.path("pendingCount").asText());
        assertEquals("1", quality.path("correctedCount").asText());

        JsonNode allUnknown = data(monthly(token, 1301, "13202", "2026-10", "WEIGHING")).path("weighing").path("overview");
        assertEquals("1", allUnknown.path("recordCount").asText());
        assertEquals("0", allUnknown.path("effectiveCount").asText());
        assertTrue(allUnknown.path("effectiveKg").isNull());
        assertEquals("0", allUnknown.path("effectiveWeightKnownCount").asText());

        JsonNode realZero = data(monthly(token, 1301, "13202", "2026-11", "WEIGHING")).path("weighing").path("overview");
        assertEquals("1", realZero.path("recordCount").asText());
        assertEquals("1", realZero.path("effectiveCount").asText());
        assertDecimal(realZero.path("effectiveKg"), "0.000");
        assertEquals("1", realZero.path("effectiveWeightKnownCount").asText());
        assertEquals("0", realZero.path("effectiveWeightUnknownCount").asText());

        JsonNode partial = data(monthly(token, 1301, "13202", "2026-09", "WEIGHING")).path("weighing").path("overview");
        assertEquals("2", partial.path("effectiveCount").asText());
        assertDecimal(partial.path("effectiveKg"), "10.000");
        assertEquals("1", partial.path("effectiveWeightKnownCount").asText());
        assertEquals("1", partial.path("effectiveWeightUnknownCount").asText());
        assertEquals("1", partial.path("conservationErrorCount").asText());

        JsonNode empty = data(monthly(token, 1301, PROJECT, "2026-09", "WEIGHING")).path("weighing");
        assertEquals("0", empty.path("overview").path("recordCount").asText());
        assertDecimal(empty.path("overview").path("effectiveKg"), "0");
        assertEquals(30, empty.path("trend").size());
        for (JsonNode day : empty.path("trend")) {
            assertEquals("0", day.path("recordCount").asText());
            assertDecimal(day.path("effectiveKg"), "0");
        }
        assertTrue(empty.path("waste").isEmpty());

        JsonNode current = data(monthly(token, 1301, PROJECT, "2026-12", "WEIGHING"));
        YearMonth currentMonth = YearMonth.now(BUSINESS_ZONE);
        int expectedDays = currentMonth.equals(YearMonth.of(2026, 12)) ? currentMonth.atEndOfMonth().getDayOfMonth()
                : 31;
        if (currentMonth.equals(YearMonth.of(2026, 12))) {
            expectedDays = java.time.LocalDate.now(BUSINESS_ZONE).getDayOfMonth();
        }
        assertEquals(expectedDays, current.path("weighing").path("trend").size());
        String lastPeriod = current.path("weighing").path("trend").get(expectedDays - 1).path("period").asText();
        if (currentMonth.equals(YearMonth.of(2026, 12))) {
            assertEquals(java.time.LocalDate.now(BUSINESS_ZONE).toString(), lastPeriod);
        }
    }

    @Test
    void taskDeliveryBillingUseSeparateCohortsAndMatchG19BillingTotals() throws Exception {
        String token = login(13401, 1301);
        JsonNode result = data(monthly(token, 1301, PROJECT, MONTH, "TASK,DELIVERY,BILLING"));

        JsonNode task = result.path("task");
        assertEquals("WORK_DATE_FULL_MONTH", task.path("timeBasis").asText());
        assertEquals("1", task.path("overview").path("waitingCount").asText());
        assertEquals("1", task.path("overview").path("runningCount").asText());
        assertEquals("1", task.path("overview").path("completedCount").asText());
        assertEquals("1", task.path("overview").path("cancelledCount").asText());
        assertEquals("4", task.path("overview").path("totalCount").asText());
        assertEquals("33.33", task.path("overview").path("completionRate").asText());
        assertEquals("1", task.path("points").path("pendingCount").asText());
        assertEquals("2", task.path("points").path("collectedCount").asText());
        assertEquals("1", task.path("points").path("noWasteCount").asText());
        assertEquals("1", task.path("points").path("closedCount").asText());
        assertEquals("1", task.path("points").path("incompleteCount").asText());
        assertEquals("6", task.path("points").path("eligibleCount").asText());
        assertEquals("50.00", task.path("points").path("resultRate").asText());

        JsonNode delivery = result.path("delivery");
        assertEquals("WORK_DATE_FULL_MONTH", delivery.path("batchTimeBasis").asText());
        assertEquals("ACCEPTED_BUSINESS_TIME[from,cutoff)", delivery.path("deliveryTimeBasis").asText());
        assertEquals("1", delivery.path("batches").path("draftCount").asText());
        assertEquals("1", delivery.path("batches").path("transitCount").asText());
        assertEquals("6", delivery.path("batches").path("deliveredCount").asText());
        assertEquals("1", delivery.path("batches").path("cancelledCount").asText());
        assertEquals("9", delivery.path("batches").path("totalCount").asText());
        JsonNode accepted = delivery.path("accepted");
        assertEquals("5", accepted.path("acceptedCount").asText());
        assertEquals("4", accepted.path("receivedNetKnownCount").asText());
        assertEquals("1", accepted.path("receivedNetUnknownCount").asText());
        assertDecimal(accepted.path("receivedNetKnownKg"), "260.000");
        assertEquals("1", accepted.path("reconciledCount").asText());
        assertEquals("2", accepted.path("pendingReconciliationCount").asText());
        assertEquals("2", accepted.path("uncomputableCount").asText());
        assertDecimal(accepted.path("reconciledEffectiveKg"), "82.500");
        assertDecimal(accepted.path("reconciledReceivedKg"), "80.000");
        assertDecimal(accepted.path("reconciledDifferenceKg"), "-2.500");
        assertEquals("4", delivery.path("facilityGroupCount").asText());
        assertEquals("3", delivery.path("distinctFacilityIdCount").asText());
        assertEquals(4, delivery.path("facilities").size());
        assertTrue(delivery.path("facilities").findValuesAsText("facilityName").contains("=SUM(1,1)"));

        JsonNode billing = result.path("billing");
        assertEquals("SERVICE_MONTH_FULL_MONTH", billing.path("timeBasis").asText());
        assertEquals("170.75", billing.path("confirmedBaseAmount").asText());
        assertEquals("-5.25", billing.path("confirmedAdjustmentAmount").asText());
        assertEquals("165.50", billing.path("confirmedReceivableAmount").asText());
        var types = mapByKey(billing.path("types"), "runType");
        assertEquals("2", types.get("0").path("confirmedCount").asText());
        assertEquals("150.25", types.get("0").path("confirmedAmount").asText());
        assertEquals("1", types.get("0").path("draftCount").asText());
        assertEquals("0", types.get("0").path("voidCount").asText());
        assertEquals("1", types.get("1").path("confirmedCount").asText());
        assertEquals("20.50", types.get("1").path("confirmedAmount").asText());
        assertEquals("1", types.get("1").path("voidCount").asText());
        assertEquals("2", types.get("2").path("confirmedCount").asText());
        assertEquals("-5.25", types.get("2").path("confirmedAmount").asText());
        assertEquals("1", types.get("2").path("voidCount").asText());

        JsonNode g19 = data(request("/sanitation/billing/bills?projectId=" + PROJECT + "&month=" + MONTH
                + "&pageNo=1&pageSize=20", 1301, token, null));
        assertEquals(g19.path("confirmedOriginal").asText(), billing.path("confirmedBaseAmount").asText());
        assertEquals(g19.path("confirmedAdjustment").asText(), billing.path("confirmedAdjustmentAmount").asText());
        assertEquals(g19.path("confirmedReceivable").asText(), billing.path("confirmedReceivableAmount").asText());

        JsonNode decemberTask = data(monthly(token, 1301, PROJECT, "2026-12", "TASK")).path("task");
        assertEquals("1", decemberTask.path("overview").path("totalCount").asText());
        assertEquals("1", decemberTask.path("overview").path("waitingCount").asText());
        assertEquals("0.00", decemberTask.path("overview").path("completionRate").asText());
        assertEquals("1", decemberTask.path("points").path("eligibleCount").asText());

        JsonNode decemberDelivery = data(monthly(token, 1301, PROJECT, "2026-12", "DELIVERY")).path("delivery");
        assertEquals("0", decemberDelivery.path("batches").path("totalCount").asText());
        assertEquals("1", decemberDelivery.path("accepted").path("acceptedCount").asText());
        assertDecimal(decemberDelivery.path("accepted").path("receivedNetKnownKg"), "25.000");

        JsonNode decemberBilling = data(monthly(token, 1301, PROJECT, "2026-12", "BILLING")).path("billing");
        assertEquals("88.88", decemberBilling.path("confirmedReceivableAmount").asText());
        JsonNode emptyBilling = data(monthly(token, 1301, PROJECT, "2026-09", "BILLING")).path("billing");
        assertEquals("0.00", emptyBilling.path("confirmedReceivableAmount").asText());
        assertEquals(3, emptyBilling.path("types").size());
        assertTrue(emptyBilling.path("types").findValuesAsText("confirmedCount").stream().allMatch("0"::equals));

        assertBadRequest(request(ROUTE + "/monthly?projectId=" + PROJECT + "&month=2027-01&sections=WEIGHING",
                1301, token, null));
        assertBadRequest(request(ROUTE + "/monthly?projectId=" + PROJECT + "&month=" + MONTH
                + "&sections=WEIGHING,WEIGHING", 1301, token, null));
        assertBadRequest(request(ROUTE + "/monthly?projectId=" + PROJECT + "&month=" + MONTH
                + "&sections=WEIGHING,UNKNOWN", 1301, token, null));
        assertBadRequest(request(ROUTE + "/monthly?projectId=" + PROJECT + "&month=" + MONTH
                + "&sections=", 1301, token, null));
    }

    @Test
    void exportMatchesApiPreservesNegativeAmountAndBlocksFormulaInjection(@TempDir Path work) throws Exception {
        String token = login(13401, 1301);
        String sections = "WEIGHING,TASK,DELIVERY,BILLING";
        var response = bytes(ROUTE + "/export?projectId=" + PROJECT + "&month=" + MONTH + "&sections=" + sections,
                1301, token);
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("spreadsheetml.sheet"));
        assertTrue(response.headers().firstValue("Content-Disposition").orElse("").startsWith("attachment;"));
        assertTrue(response.body().length > 0);
        assertEquals("PK", new String(response.body(), 0, 2, StandardCharsets.US_ASCII));

        var rows = readSheet(response.body(), work.resolve("full.xlsx"));
        assertFalse(rows.isEmpty());
        assertEquals(List.of("项目", "年月", "查询时间(UTC)", "板块", "指标", "维度", "值", "单位", "时间口径"),
                rows.get(0).values());
        assertTrue(rows.size() - 1 <= 1000);
        assertTrue(rows.stream().noneMatch(SheetRow::formula));
        assertTrue(rows.stream().skip(1).allMatch(row -> "13201".equals(row.values().get(0))));
        assertTrue(rows.stream().skip(1).allMatch(row -> MONTH.equals(row.values().get(1))));
        assertTrue(rows.stream().skip(1).map(row -> row.values().get(3)).distinct()
                .toList().containsAll(List.of("WEIGHING", "TASK", "DELIVERY", "BILLING")));

        var receivable = findRow(rows, "billing.confirmedReceivableAmount", "PROJECT");
        assertEquals("165.50", receivable.values().get(6));
        assertTrue(receivable.types().get(6).isText());
        var negativeAdjustment = findRow(rows, "billing.type.confirmedAmount", "2:ADJUSTMENT");
        assertEquals("-5.25", negativeAdjustment.values().get(6));
        assertTrue(negativeAdjustment.types().get(6).isText());
        var facility = rows.stream().skip(1).filter(row -> "delivery.facility.group".equals(row.values().get(4))
                && row.values().get(5).startsWith("4102|")).findFirst().orElseThrow();
        assertTrue(facility.values().get(5).startsWith("4102|'="), facility.values().get(5));
        assertTrue(facility.values().get(6).startsWith("{"), facility.values().get(6));
        assertTrue(rows.stream().skip(1).noneMatch(row -> {
            String value = row.values().get(6);
            return value != null && value.startsWith("=");
        }));

        var subset = bytes(ROUTE + "/export?projectId=" + PROJECT + "&month=" + MONTH + "&sections=WEIGHING",
                1301, token);
        assertEquals(200, subset.statusCode());
        var subsetRows = readSheet(subset.body(), work.resolve("weighing.xlsx"));
        assertTrue(subsetRows.stream().skip(1).allMatch(row -> "WEIGHING".equals(row.values().get(3))));
        assertTrue(subsetRows.stream().skip(1).anyMatch(row -> "weighing.overview.effectiveKg".equals(row.values().get(4))));
    }

    static String login(long user, long tenant) throws Exception {
        String password = System.getenv("ENG002G21_USER_" + user);
        assertNotNull(password, "Missing fixture password for user " + user);
        JsonNode reply = request("/system/auth/login", tenant, null,
                Map.of("username", "eng13lab" + user, "password", password));
        return data(reply).path("accessToken").asText();
    }

    static JsonNode request(String path, long tenant, String token, Object body) throws Exception {
        int port = Integer.parseInt(System.getenv("ENG002G21_HTTP_PORT"));
        assertTrue(port > 1024 && port <= 65535 && port != 3306);
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/admin-api" + path))
                .timeout(Duration.ofSeconds(30)).header("tenant-id", Long.toString(tenant));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        var response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), response.body());
        return JSON.readTree(response.body());
    }

    static HttpResponse<byte[]> bytes(String path, long tenant, String token) throws Exception {
        int port = Integer.parseInt(System.getenv("ENG002G21_HTTP_PORT"));
        assertTrue(port > 1024 && port <= 65535 && port != 3306);
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/admin-api" + path))
                .timeout(Duration.ofSeconds(30)).header("tenant-id", Long.toString(tenant));
        if (token != null) request.header("Authorization", "Bearer " + token);
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    static JsonNode data(JsonNode reply) {
        assertEquals(0, reply.path("code").asInt(-1), () -> reply.path("msg").asText());
        return reply.path("data");
    }

    static void denied(JsonNode reply) {
        assertNotEquals(0, reply.path("code").asInt());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode());
    }

    static void assertBadRequest(JsonNode reply) {
        assertEquals(400, reply.path("code").asInt());
        assertTrue(reply.path("data").isNull() || reply.path("data").isMissingNode());
    }

    static JsonNode monthly(String token, long tenant, String project, String month, String sections) throws Exception {
        return request(ROUTE + "/monthly?projectId=" + project + "&month=" + month
                + "&sections=" + enc(sections), tenant, token, null);
    }

    static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static void assertTextual(JsonNode node, String... fields) {
        for (String field : fields) {
            assertTrue(node.path(field).isTextual() || node.path(field).isNull(), field + " must be textual or null");
        }
    }

    static void assertDecimal(JsonNode value, String expected) {
        assertTrue(value.isTextual(), "Expected exact textual decimal");
        assertEquals(0, new BigDecimal(value.asText()).compareTo(new BigDecimal(expected)),
                () -> value.asText() + " != " + expected);
    }

    private static void assertSameDecimalOrText(JsonNode actual, JsonNode expected, String field) {
        if (actual.isNull() || expected.isNull()) {
            assertTrue(actual.isNull() && expected.isNull(), field);
            return;
        }
        assertEquals(0, new BigDecimal(actual.asText()).compareTo(new BigDecimal(expected.asText())), field);
    }

    private static Map<String, JsonNode> mapByKey(JsonNode array, String key) {
        Map<String, JsonNode> result = new LinkedHashMap<>();
        for (JsonNode row : array) result.put(row.path(key).asText(), row);
        return result;
    }

    private record CellType(String name) {
        boolean isText() {
            return "s".equals(name) || "inlineStr".equals(name) || "str".equals(name);
        }
    }

    private record SheetRow(List<String> values, List<CellType> types, boolean formula) {}

    private static SheetRow findRow(List<SheetRow> rows, String metric, String dimension) {
        return rows.stream().skip(1).filter(row -> metric.equals(row.values().get(4))
                && dimension.equals(row.values().get(5))).findFirst().orElseThrow();
    }

    private static List<SheetRow> readSheet(byte[] content, Path path) throws Exception {
        Files.write(path, content);
        DocumentBuilderFactory xml = DocumentBuilderFactory.newInstance();
        xml.setNamespaceAware(true);
        List<String> shared = new ArrayList<>();
        try (var zip = new ZipFile(path.toFile())) {
            var sharedEntry = zip.getEntry("xl/sharedStrings.xml");
            if (sharedEntry != null) {
                Document document = xml.newDocumentBuilder().parse(zip.getInputStream(sharedEntry));
                NodeList items = document.getElementsByTagNameNS("*", "si");
                for (int i = 0; i < items.getLength(); i++) shared.add(text((Element) items.item(i)));
            }
            var sheet = zip.getEntry("xl/worksheets/sheet1.xml");
            assertNotNull(sheet, "Missing XLSX worksheet");
            Document document = xml.newDocumentBuilder().parse(zip.getInputStream(sheet));
            NodeList rowNodes = document.getElementsByTagNameNS("*", "row");
            List<SheetRow> rows = new ArrayList<>();
            for (int r = 0; r < rowNodes.getLength(); r++) {
                Element rowElement = (Element) rowNodes.item(r);
                String[] values = new String[9];
                CellType[] types = new CellType[9];
                boolean formula = false;
                NodeList cells = rowElement.getElementsByTagNameNS("*", "c");
                for (int c = 0; c < cells.getLength(); c++) {
                    Element cell = (Element) cells.item(c);
                    int column = column(cell.getAttribute("r"));
                    if (column < 0 || column >= 9) continue;
                    String type = cell.getAttribute("t");
                    types[column] = new CellType(type);
                    if (cell.getElementsByTagNameNS("*", "f").getLength() > 0) formula = true;
                    if ("s".equals(type)) {
                        NodeList valuesNode = cell.getElementsByTagNameNS("*", "v");
                        if (valuesNode.getLength() > 0) values[column] = shared.get(Integer.parseInt(valuesNode.item(0).getTextContent()));
                    } else if ("inlineStr".equals(type)) {
                        values[column] = text(cell);
                    } else {
                        NodeList valuesNode = cell.getElementsByTagNameNS("*", "v");
                        if (valuesNode.getLength() > 0) values[column] = valuesNode.item(0).getTextContent();
                    }
                }
                rows.add(new SheetRow(java.util.Arrays.asList(values), java.util.Arrays.asList(types), formula));
            }
            return rows;
        }
    }

    private static String text(Element element) {
        StringBuilder result = new StringBuilder();
        NodeList texts = element.getElementsByTagNameNS("*", "t");
        for (int i = 0; i < texts.getLength(); i++) result.append(texts.item(i).getTextContent());
        return result.toString();
    }

    private static int column(String reference) {
        int value = 0;
        for (int i = 0; i < reference.length(); i++) {
            char c = reference.charAt(i);
            if (c < 'A' || c > 'Z') break;
            value = value * 26 + (c - 'A' + 1);
        }
        return value - 1;
    }
}
