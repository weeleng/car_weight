package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.Map;

import static cn.iocoder.yudao.server.SanitationExecutionReviewIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "ENG002G27_HTTP_TEST", matches = "enabled")
class SanitationExecutionReviewSecurityTest {
    @Test
    void permissionMatrixProjectScopeAndSourceAuthorizationFailClosed() throws Exception {
        String admin = login(27001, TENANT);
        JsonNode positive = ok(exchange(TENANT, admin, "/sanitation/geofence/verify/execution",
                vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10))));
        assertEquals("VEHICLE", positive.path("mode").asText());
        ok(exchange(TENANT, login(27002, TENANT), "/sanitation/geofence/verify/execution",
                vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10))));

        denied(exchange(TENANT, login(27003, TENANT), "/sanitation/geofence/verify/execution",
                vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10))));
        denied(exchange(TENANT, login(27004, TENANT), "/sanitation/geofence/verify/execution",
                vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10))));
        denied(exchange(TENANT, login(27005, TENANT), "/sanitation/geofence/verify/execution",
                vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10))));
        denied(exchange(TENANT, login(27006, TENANT), "/sanitation/geofence/verify/execution",
                taskBody(28001L, 3, VEHICLE, AREA, T0, T0.plusMinutes(10), "EXPLICIT")));
        denied(exchange(TENANT, login(27010, TENANT), "/sanitation/geofence/verify/execution",
                vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10))));
        denied(exchange(2702, login(27011, 2702), "/sanitation/geofence/verify/execution",
                vehicleBody(VEHICLE, AREA, T0, T0.plusMinutes(10))));
        denied(exchange(TENANT, admin, "/sanitation/geofence/verify/execution",
                vehicleBody(VEHICLE, 99999999L, T0, T0.plusMinutes(10))));
        denied(exchange(TENANT, admin, "/sanitation/geofence/verify/execution",
                vehicleBody(99999999L, AREA, T0, T0.plusMinutes(10))));
        denied(exchange(TENANT, admin, "/sanitation/geofence/verify/execution",
                vehicleBody(99999998L, AREA, T0, T0.plusMinutes(10))));

        for (long user : new long[] {27007L, 27008L, 27009L}) {
            JsonNode task = ok(exchange(TENANT, login(user, TENANT), "/sanitation/geofence/verify/execution",
                    taskBody(28001L, 3, VEHICLE, AREA, T0, T0.plusMinutes(10), "EXPLICIT")));
            assertEquals("NOT_AUTHORIZED", task.path("task").path("origin").path("state").asText());
            assertTrue(task.path("task").path("origin").path("generation").isNull());
            assertTrue(task.path("task").path("origin").path("route").isNull());
            assertTrue(task.path("task").path("origin").path("schedule").isNull());
            assertTrue(task.path("task").path("origin").path("routeId").isMissingNode());
        }
    }

    private static void denied(JsonNode reply) {
        assertEquals(403, reply.path("code").asInt(-1), reply.toString());
        assertTrue(reply.path("data").isNull(), reply.toString());
        assertFalse(reply.toString().contains("G27 主服务区"), reply.toString());
        assertFalse(reply.toString().contains("27601"), reply.toString());
    }
}
