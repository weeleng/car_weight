package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.Map;
import java.util.UUID;

import static cn.iocoder.yudao.server.SanitationArchiveIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G14_HTTP_TEST", matches = "enabled")
class SanitationArchiveSecurityTest {
    @Test
    void realTokensCombineTenantProjectAndFunctionPermissions() throws Exception {
        for (long user = 13401; user <= 13407; user++) {
            long tenant = user == 13406 ? 1302 : 1301;
            var session = login(user, tenant);
            long expectedProject = switch ((int) user) {
                case 13403 -> 13202;
                case 13406 -> 13203;
                default -> 13201;
            };
            if (user == 13405 || user == 13407) denied(session.get("project/get?id=" + expectedProject));
            else assertEquals(expectedProject, ok(session.get("project/get?id=" + expectedProject)).path("id").asLong());
            if (user == 13406) denied(http("GET", "/admin-api/sanitation/project/get?id=13201", 1301, session.token(), null));
            ok(http("POST", "/admin-api/system/auth/logout", tenant, session.token(), null));
            denied(session.get("project/get?id=" + expectedProject));
        }
    }

    @Test
    void revocationIsImmediateAndLastAdministratorIsProtected() throws Exception {
        var admin = login(13401, 1301);
        var member = login(13404, 1301);
        String projectCode = "SEC-" + UUID.randomUUID().toString().substring(0, 8);
        long project = ok(admin.post("project/create", Map.of("projectCode", projectCode, "projectName", "Security fixture"))).asLong();
        var grant = Map.of("projectId", project, "userId", 13404, "expectedVersion", 0, "accessRole", 0);
        ok(admin.post("project-user/grant", grant));
        assertEquals(project, ok(member.get("project/get?id=" + project)).path("id").asLong());
        denied(member.post("project-user/grant", Map.of("projectId", project, "userId", 13402,
                "expectedVersion", 0, "accessRole", 0)));
        denied(admin.post("project-user/revoke", Map.of("projectId", project, "userId", 13401, "expectedVersion", 1)));
        denied(admin.post("project-user/grant", Map.of("projectId", project, "userId", 13406,
                "expectedVersion", 0, "accessRole", 0)));
        ok(admin.post("project-user/revoke", Map.of("projectId", project, "userId", 13404, "expectedVersion", 1)));
        denied(member.get("project/get?id=" + project));
    }
}
