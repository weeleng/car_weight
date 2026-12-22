package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static cn.iocoder.yudao.server.SanitationCollectionTaskIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G17_HTTP_TEST", matches = "enabled")
class SanitationCollectionTaskSecurityTest {
    @Test
    void scopeAndPermissionChecksUseIndependentRealSessions() throws Exception {
        var date = businessNow().toLocalDate().toString();
        var admin = login(13401, 1301);
        var reader = login(13402, 1301);
        var otherTenant = login(13406, 1302);
        var created = ok(admin.post("/plan/create", plan(date)));
        var path = "/plan/get?id=" + created.path("id").asText();
        assertEquals(created.path("id"), ok(reader.get(path)).path("id"));
        denied(otherTenant.get(path));
        denied(exchange(1301, null, ROOT + path, null));
        denied(reader.post("/plan/create", plan(date)));
        denied(reader.get("/plan/page?projectId=13202&workDateFrom=" + date + "&workDateTo=" + date));
    }
}
