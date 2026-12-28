package cn.iocoder.yudao.server;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.Map;
import java.util.UUID;

import static cn.iocoder.yudao.server.SanitationGeofenceIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

@EnabledIfEnvironmentVariable(named = "ENG002G26_HTTP_TEST", matches = "enabled")
class SanitationGeofenceSecurityTest {
    @Test
    void permissionVariantsCrossTenantProjectAndAdminBoundariesReturnNoData() throws Exception {
        String admin = login(26001, TENANT);
        JsonNode created = createArea(TENANT, admin, uniqueCode());
        long id = created.path("geofenceId").asLong();
        int version = created.path("version").asInt();

        String noQuery = login(26003, TENANT);
        denied(exchange(TENANT, noQuery, "/sanitation/geofence/get?projectId=26101&geofenceId=" + id, null));
        denied(exchange(TENANT, noQuery, "/sanitation/geofence/verify/latest", verifyLatest(id, version, VEHICLE)));

        String noManage = login(26004, TENANT);
        String deniedCode = uniqueCode();
        denied(exchange(TENANT, noManage, "/sanitation/geofence/create", createBody(deniedCode, UUID.randomUUID().toString())));
        assertEquals(0, queryLong("SELECT COUNT(*) FROM sanitation_geofence WHERE tenant_id=2601 AND project_id=26101 AND geofence_code=" + sql(deniedCode)));

        String noVerify = login(26005, TENANT);
        denied(exchange(TENANT, noVerify, "/sanitation/geofence/verify/latest", verifyLatest(id, version, VEHICLE)));
        denied(exchange(TENANT, noVerify, "/sanitation/geofence/verify/location",
                verifyLocation(id, version, "PRODUCER", PRODUCER, null)));
        String noTrack = login(26006, TENANT);
        denied(exchange(TENANT, noTrack, "/sanitation/geofence/verify/latest", verifyLatest(id, version, VEHICLE)));
        ok(exchange(TENANT, noTrack, "/sanitation/geofence/verify/location",
                verifyLocation(id, version, "PRODUCER", PRODUCER, null)));

        String noSpatial = login(26007, TENANT);
        ok(exchange(TENANT, noSpatial, "/sanitation/geofence/verify/latest",
                verifyLatest(id, version, VEHICLE)));
        denied(exchange(TENANT, noSpatial, "/sanitation/geofence/verify/location",
                verifyLocation(id, version, "PRODUCER", PRODUCER, null)));
        String noProducer = login(26008, TENANT);
        ok(exchange(TENANT, noProducer, "/sanitation/geofence/verify/latest",
                verifyLatest(id, version, VEHICLE)));
        denied(exchange(TENANT, noProducer, "/sanitation/geofence/verify/location",
                verifyLocation(id, version, "PRODUCER", PRODUCER, null)));
        String noServicePoint = login(26009, TENANT);
        denied(exchange(TENANT, noServicePoint, "/sanitation/geofence/verify/location",
                verifyLocation(id, version, "SERVICE_POINT", PRODUCER, SERVICE_POINT)));
        ok(exchange(TENANT, noServicePoint, "/sanitation/geofence/verify/location",
                verifyLocation(id, version, "PRODUCER", PRODUCER, null)));

        String nonAdmin = login(26002, TENANT);
        denied(exchange(TENANT, nonAdmin, "/sanitation/geofence/create",
                createBody(uniqueCode(), UUID.randomUUID().toString())));
        ok(exchange(TENANT, noManage, "/sanitation/geofence/get?projectId=26101&geofenceId=" + id, null));

        String crossTenant = login(26010, 2602);
        denied(exchange(2602, crossTenant, "/sanitation/geofence/get?projectId=26101&geofenceId=" + id, null));
        String otherProject = login(26011, TENANT);
        denied(exchange(TENANT, otherProject, "/sanitation/geofence/get?projectId=26101&geofenceId=" + id, null));
        denied(exchange(TENANT, admin, "/sanitation/geofence/get?projectId=26101&geofenceId=99999999", null));
        denied(exchange(TENANT, admin, "/sanitation/geofence/get?projectId=26101&geofenceId=" + id + "&unknown=1", null));
    }

    private static String sql(String value) { return "'" + value.replace("'", "''") + "'"; }
}
