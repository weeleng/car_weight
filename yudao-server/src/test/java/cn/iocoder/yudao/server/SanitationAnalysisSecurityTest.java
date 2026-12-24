package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.server.SanitationAnalysisIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G21_HTTP_TEST", matches = "enabled")
class SanitationAnalysisSecurityTest {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String ROUTE = "/sanitation/analysis";
    private static final String PROJECT = "13201";
    private static final String MONTH = "2026-11";

    @Test
    void tenantProjectAndSectionPermissionsAreEnforcedBeforeAnyData() throws Exception {
        String full = login(13401, 1301);
        String limited = login(13402, 1301);
        String delivery = login(13403, 1301);
        String billing = login(13404, 1301);
        String noAnalysisQuery = login(13405, 1301);
        String exportOnly = login(13407, 1301);

        data(monthly(limited, 1301, PROJECT, MONTH, "WEIGHING,TASK"));
        denied(monthly(limited, 1301, PROJECT, MONTH, "BILLING"));
        denied(monthly(limited, 1301, PROJECT, MONTH, "WEIGHING,TASK,BILLING"));
        denied(monthly(limited, 1301, "13202", MONTH, "WEIGHING"));

        JsonNode deliveryReply = monthly(delivery, 1301, PROJECT, MONTH, "DELIVERY");
        data(deliveryReply);
        assertTrue(deliveryReply.path("data").path("delivery").isObject());
        denied(monthly(delivery, 1301, PROJECT, MONTH, "TASK"));

        JsonNode billingReply = monthly(billing, 1301, PROJECT, MONTH, "BILLING");
        data(billingReply);
        assertTrue(billingReply.path("data").path("billing").isObject());

        denied(monthly(noAnalysisQuery, 1301, PROJECT, MONTH, "WEIGHING"));
        denied(monthly(exportOnly, 1301, PROJECT, MONTH, "WEIGHING"));
        denied(monthly(login(13407, 1301), 1301, PROJECT, MONTH, "WEIGHING"));

        String otherTenant = login(13420, 1302);
        JsonNode ownTenant = data(monthly(otherTenant, 1302, "13203", MONTH, "WEIGHING"));
        assertDecimal(ownTenant.path("weighing").path("overview").path("effectiveKg"), "777.000");
        denied(monthly(otherTenant, 1302, PROJECT, MONTH, "WEIGHING"));
        denied(monthly(full, 1301, "13203", MONTH, "WEIGHING"));
    }

    @Test
    void exportRequiresDualAndSourcePermissionsWithoutPartialBytes() throws Exception {
        String mixedSourceExport = login(13406, 1301);
        assertWorkbook(export(mixedSourceExport, 1301, PROJECT, MONTH, "TASK"));
        assertWorkbook(export(mixedSourceExport, 1301, PROJECT, MONTH, "WEIGHING"));
        assertWorkbook(export(mixedSourceExport, 1301, PROJECT, MONTH, "BILLING"));
        assertDeniedExport(export(mixedSourceExport, 1301, PROJECT, MONTH, "DELIVERY"));
        assertDeniedExport(export(mixedSourceExport, 1301, PROJECT, MONTH, "TASK,DELIVERY"));

        String noStatisticsExport = login(13408, 1301);
        assertDeniedExport(export(noStatisticsExport, 1301, PROJECT, MONTH, "WEIGHING"));
        assertWorkbook(export(noStatisticsExport, 1301, PROJECT, MONTH, "TASK"));

        String noAnalysisExport = login(13402, 1301);
        assertDeniedExport(export(noAnalysisExport, 1301, PROJECT, MONTH, "TASK"));
        String noAnalysisQuery = login(13407, 1301);
        assertDeniedExport(export(noAnalysisQuery, 1301, PROJECT, MONTH, "TASK"));
        String billingOnly = login(13404, 1301);
        assertDeniedExport(export(billingOnly, 1301, PROJECT, MONTH, "BILLING"));
    }

    @Test
    void revocationBlocksNewRequestsAndIsRestoredCleanly() throws Exception {
        String operator = login(13401, 1301);
        String target = login(13410, 1301);
        data(monthly(target, 1301, PROJECT, MONTH, "WEIGHING"));

        long membershipVersion = activeMembershipVersion(operator, 13410);
        boolean membershipRevoked = false;
        try {
            data(request("/sanitation/project-user/revoke", 1301, operator,
                    Map.of("projectId", 13201L, "userId", 13410L, "expectedVersion", membershipVersion)));
            membershipRevoked = true;
            denied(monthly(target, 1301, PROJECT, MONTH, "WEIGHING"));
            assertDeniedExport(export(target, 1301, PROJECT, MONTH, "WEIGHING"));
        } finally {
            if (membershipRevoked) {
                data(request("/sanitation/project-user/grant", 1301, operator,
                        Map.of("projectId", 13201L, "userId", 13410L, "expectedVersion", membershipVersion,
                                "accessRole", 0)));
            }
        }
        data(monthly(target, 1301, PROJECT, MONTH, "WEIGHING"));

        Set<Long> originalMenus = roleMenus(operator, 36510);
        assertTrue(originalMenus.contains(341201L));
        Set<Long> revoked = new LinkedHashSet<>(originalMenus);
        revoked.remove(341201L);
        boolean roleRevoked = false;
        try {
            data(request("/system/permission/assign-role-menu", 1301, operator,
                    Map.of("roleId", 36510L, "menuIds", revoked)));
            roleRevoked = true;
            denied(monthly(target, 1301, PROJECT, MONTH, "WEIGHING"));
            assertDeniedExport(export(target, 1301, PROJECT, MONTH, "WEIGHING"));
        } finally {
            if (roleRevoked) {
                data(request("/system/permission/assign-role-menu", 1301, operator,
                        Map.of("roleId", 36510L, "menuIds", originalMenus)));
            }
        }
        data(monthly(target, 1301, PROJECT, MONTH, "WEIGHING"));
    }

    private static long activeMembershipVersion(String operator, long userId) throws Exception {
        JsonNode page = data(request("/sanitation/project-user/page?projectId=13201&userId=" + userId
                + "&pageNo=1&pageSize=100", 1301, operator, null));
        for (JsonNode row : page.path("list")) {
            if (row.path("validTo").isNull() || row.path("validTo").isMissingNode()) {
                return row.path("version").asLong();
            }
        }
        throw new AssertionError("Missing active fixture membership");
    }

    private static Set<Long> roleMenus(String operator, long roleId) throws Exception {
        JsonNode reply = data(request("/system/permission/list-role-menus?roleId=" + roleId,
                1301, operator, null));
        Set<Long> result = new LinkedHashSet<>();
        for (JsonNode id : reply) result.add(id.asLong());
        return result;
    }

    private static HttpResponse<byte[]> export(String token, long tenant, String project, String month,
                                               String sections) throws Exception {
        return bytes(ROUTE + "/export?projectId=" + project + "&month=" + month
                + "&sections=" + enc(sections), tenant, token);
    }

    private static void assertWorkbook(HttpResponse<byte[]> response) {
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("spreadsheetml.sheet"));
        assertTrue(response.body().length > 2);
        assertEquals("PK", new String(response.body(), 0, 2, StandardCharsets.US_ASCII));
    }

    private static void assertDeniedExport(HttpResponse<byte[]> response) throws Exception {
        assertTrue(response.statusCode() == 200 || response.statusCode() == 403,
                "Unexpected export HTTP status " + response.statusCode());
        assertFalse(response.body().length >= 2
                && response.body()[0] == 'P' && response.body()[1] == 'K', "Denied export returned Excel bytes");
        if (response.body().length > 0) {
            JsonNode body = JSON.readTree(response.body());
            assertNotEquals(0, body.path("code").asInt());
            assertTrue(body.path("data").isNull() || body.path("data").isMissingNode());
        }
    }
}
