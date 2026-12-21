package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.UUID;

import static cn.iocoder.yudao.server.SanitationWeighingReviewIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G15_HTTP_TEST", matches = "enabled")
class SanitationWeighingReviewSecurityTest {
    @Test
    void permissionAndProjectAndTenantRemainIndependent() throws Exception {
        String endpoint = "/get?weighingId=" + id("lifecycle");
        denied(http("GET", "/admin-api/sanitation/weighing/review" + endpoint, 1301, null, null));
        var readOnly = login(13402, 1301);
        assertEquals(id("lifecycle"), ok(readOnly.get(endpoint)).path("record").path("weighingId").asText());
        denied(readOnly.submit(submit("lifecycle", 0, "EXCLUDED")));
        denied(readOnly.record("other-project"));
        denied(readOnly.get("/history?weighingId=" + id("other-project")));
        assertEquals("0", ok(readOnly.get("/page?projectId=13202")).path("total").asText());
        assertEquals("0.000", ok(readOnly.get("/summary?projectId=13202")).path("effectiveNetWeight").asText());
        for (long user : new long[]{13404, 13405}) {
            var blocked = login(user, 1301);
            denied(blocked.get(endpoint));
            denied(blocked.get("/page"));
            denied(blocked.get("/summary"));
            denied(blocked.get("/history?weighingId=" + id("lifecycle")));
            denied(blocked.submit(submit("lifecycle", 0, "EXCLUDED")));
        }
        var otherTenant = login(13406, 1302);
        denied(otherTenant.get(endpoint));
        denied(otherTenant.submit(submit("lifecycle", 0, "EXCLUDED")));
        assertEquals("0", ok(otherTenant.get("/page?projectId=13201")).path("total").asText());
        var noProject = login(13407, 1301);
        denied(noProject.get(endpoint));
        denied(noProject.get("/history?weighingId=" + id("lifecycle")));
        denied(noProject.submit(submit("lifecycle", 0, "EXCLUDED")));
        assertEquals("0", ok(noProject.get("/page")).path("total").asText());
        assertEquals("0", ok(noProject.get("/summary")).path("recordCount").asText());
    }

    @Test
    void neverTrustsClientProvidedAuditFieldsOrMistypedWeights() throws Exception {
        var admin = login(13401, 1301);
        for (String field : new String[]{"tenantId", "projectId", "reviewerUserId", "reviewedAt",
                "producerNameSnapshot", "requestSha256", "extra"}) {
            var input = submit("browser", 0, "EXCLUDED");
            input.put(field, "1");
            denied(admin.submit(input));
        }
        var badId = submit("browser", 0, "EXCLUDED");
        badId.put("requestId", UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT));
        denied(admin.submit(badId));
        var longReason = submit("browser", 0, "EXCLUDED");
        longReason.put("reason", "长".repeat(513));
        denied(admin.submit(longReason));
        var noReason = submit("browser", 0, "EXCLUDED");
        noReason.put("reason", "   ");
        denied(admin.submit(noReason));
        var noEvidence = accept("browser", 0, "CONFIRMED", "12.345", child("browser", 0, "12.345", "KEEP"));
        noEvidence.put("evidenceRef", "   ");
        denied(admin.submit(noEvidence));
        assertEquals(0, ok(admin.record("browser")).path("record").path("revision").asInt());
    }
}
