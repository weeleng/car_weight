package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static cn.iocoder.yudao.server.SanitationCollectionTemplateIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ENG002G24_HTTP_TEST", matches = "enabled")
class SanitationCollectionTemplateSecurityTest {

    @BeforeEach
    void clean() throws Exception { cleanProject(); }

    @Test
    void projectTenantMemberAdminAndPermissionBoundariesReturnNoLeakedData() throws Exception {
        Session admin = login(24001, TENANT);
        Session reader = login(24002, TENANT);
        Session noDispatch = login(24003, TENANT);
        Session noPermissions = login(24004, TENANT);
        Session otherProject = login(24005, TENANT);
        Session otherTenant = login(24006, 2402);
        Session noMember = login(24007, TENANT);
        Session ordinaryMember = login(24008, TENANT);

        var route = ok(admin.post("/route/create", routeCommand("G24 安全线路",
                List.of(point("24341", "24441", 1), point("24342", null, 2)), null)));
        var schedule = ok(admin.post("/schedule/create",
                scheduleCommand("G24 安全班次", route, route.path("versionId").asText(), 24141, "10:00", "11:00", 127)));
        var generated = ok(admin.post("/generation/generate", generateCommand("G24 安全生成",
                List.of(selection(schedule, route.path("versionId").asText())))));
        long planId = generated.path("id").asLong();
        String routeId = route.path("id").asText();
        String scheduleId = schedule.path("id").asText();

        // Reader has real member + read permissions, but cannot mutate or preview/generate.
        assertEquals(routeId, ok(reader.get("/route/get?projectId=" + PROJECT + "&id=" + routeId)).path("id").asText());
        assertEquals(1, ok(reader.get("/schedule/get?projectId=" + PROJECT + "&id=" + scheduleId)).path("currentVersion").asInt());
        assertEquals(1, ok(reader.get("/generation/page?projectId=" + PROJECT + "&planId=" + planId)).path("total").asInt());
        Map<String, Long> before = counts();
        deny(reader.post("/route/create", routeCommand("只读越权线路",
                List.of(point("24341", "24441", 1)), null)));
        deny(reader.post("/schedule/create",
                scheduleCommand("只读越权班次", route, route.path("versionId").asText(), 24142, "12:00", "13:00", 127)));
        deny(reader.get("/generation/preview?projectId=" + PROJECT + "&workDate=" + WORK_DATE));
        assertEquals(before, counts());

        // Full write permissions except G24 dispatch: route/schedule write works, preview/generate fails closed.
        var noDispatchRoute = ok(noDispatch.post("/route/create", routeCommand("缺调度线路",
                List.of(point("24341", "24441", 1)), null)));
        var noDispatchSchedule = ok(noDispatch.post("/schedule/create", scheduleCommand("缺调度班次",
                noDispatchRoute, noDispatchRoute.path("versionId").asText(), 24143, "14:00", "15:00", 127)));
        Map<String, Long> beforeDeniedPreview = counts();
        deny(noDispatch.get("/generation/preview?projectId=" + PROJECT + "&workDate=" + WORK_DATE));
        deny(noDispatch.post("/generation/generate", generateCommand("缺调度生成",
                List.of(selection(noDispatchSchedule, noDispatchRoute.path("versionId").asText())))));
        assertEquals(beforeDeniedPreview, counts());

        // Project administrator without G24 menus has no route/schedule/generation permissions.
        Map<String, Long> beforeNoPermissions = counts();
        deny(noPermissions.get("/route/page?projectId=" + PROJECT));
        deny(noPermissions.get("/schedule/page?projectId=" + PROJECT));
        deny(noPermissions.get("/generation/page?projectId=" + PROJECT + "&planId=" + planId));
        deny(noPermissions.post("/route/create", routeCommand("无权限线路",
                List.of(point("24341", "24441", 1)), null)));
        assertEquals(beforeNoPermissions, counts());

        // Same-tenant other project, cross-tenant and non-member cannot read/write IDs from project 24203.
        Map<String, Long> beforeForeign = counts();
        deny(otherProject.get("/route/get?projectId=" + PROJECT + "&id=" + routeId));
        deny(otherProject.get("/schedule/get?projectId=" + PROJECT + "&id=" + scheduleId));
        deny(otherProject.get("/route/get?projectId=24202&id=" + routeId));
        deny(otherProject.get("/generation/page?projectId=" + PROJECT + "&planId=" + planId));
        deny(otherTenant.get("/route/page?projectId=" + PROJECT));
        deny(noMember.get("/route/page?projectId=" + PROJECT));
        deny(noMember.get("/schedule/get?projectId=" + PROJECT + "&id=" + scheduleId));
        assertEquals(beforeForeign, counts());

        // Ordinary member with full menu permissions is still denied administrator-only writes/preview.
        Map<String, Long> beforeOrdinary = counts();
        assertTrue(ok(ordinaryMember.get("/route/page?projectId=" + PROJECT)).path("total").asInt() >= 1);
        deny(ordinaryMember.post("/route/create", routeCommand("普通成员越权",
                List.of(point("24341", "24441", 1)), null)));
        deny(ordinaryMember.post("/schedule/create", scheduleCommand("普通成员班次", route,
                route.path("versionId").asText(), 24144, "15:00", "16:00", 127)));
        deny(ordinaryMember.get("/generation/preview?projectId=" + PROJECT + "&workDate=" + WORK_DATE));
        assertEquals(beforeOrdinary, counts());
    }

    @Test
    void revokedOperatorSessionIsRejectedAndRestoreAllowsOriginalRequest() throws Exception {
        Session admin = login(24001, TENANT);
        Session operator = login(24009, TENANT);
        var route = ok(admin.post("/route/create", routeCommand("G24 撤权线路",
                List.of(point("24341", "24441", 1)), null)));
        assertEquals(route.path("id").asText(),
                ok(operator.get("/route/get?projectId=" + PROJECT + "&id=" + route.path("id").asText())).path("id").asText());
        Map<String, Object> request = routeCommand("G24 撤权后线路",
                List.of(point("24342", null, 1)), null);
        Map<String, Long> before = counts();
        revokeMembership(24009, true);
        try {
            deny(operator.post("/route/create", request));
            assertEquals(before, counts());
        } finally {
            revokeMembership(24009, false);
        }
        var restored = ok(operator.post("/route/create", request));
        assertEquals(1, restored.path("version").asInt());
        assertNotEquals(route.path("id").asText(), restored.path("id").asText());
    }

    private static void revokeMembership(long userId, boolean revoke) throws Exception {
        try (Connection c = database(); PreparedStatement ps = c.prepareStatement(revoke
                ? "UPDATE sanitation_project_user SET valid_to=UTC_TIMESTAMP(3) WHERE tenant_id=? AND project_id=? AND user_id=? AND valid_to IS NULL"
                : "UPDATE sanitation_project_user SET valid_to=NULL WHERE tenant_id=? AND project_id=? AND user_id=? AND version=1")) {
            ps.setLong(1, TENANT); ps.setLong(2, PROJECT); ps.setLong(3, userId);
            assertEquals(1, ps.executeUpdate());
        }
    }
}
