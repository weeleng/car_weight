package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceGeometry.Coordinate;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceGeometry.Polygon;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceRules.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeofenceRulesTest {
    private static final String ID = "11111111-1111-4111-8111-111111111111";

    @Test
    void parsesStrictCreateAndDigestIgnoresJsonFieldOrderButNotSemantics() {
        String raw = createJson("AREA_01", "FIELD_SURVEY", "项目资料");
        CreateCommand command = GeofenceRules.parseCreate(raw);
        assertEquals(AREA_TYPE_CHECK, command.areaType());
        assertEquals(4, command.shape().polygon().vertexCount());
        assertEquals("[[\"100.0000000\",\"20.0000000\"],[\"100.0100000\",\"20.0000000\"],[\"100.0100000\",\"20.0100000\"],[\"100.0000000\",\"20.0100000\"],[\"100.0000000\",\"20.0000000\"]]",
                command.shape().polygon().canonicalJson());
        String reordered = """
                {"shape":{"sourceReference":"项目资料","vertices":[["100","20"],["100.01","20"],["100.01","20.01"],["100","20.01"]],"sourceProvider":"FIELD_SURVEY","coordinateSystem":"WGS84","name":"服务区域"},"reason":"G26","requestId":"11111111-1111-4111-8111-111111111111","expectedVersion":0,"areaType":"SERVICE_AREA","code":"AREA_01","projectId":"101"}
                """;
        CreateCommand second = GeofenceRules.parseCreate(reordered);
        assertEquals(GeofenceRules.digest(command, 7), GeofenceRules.digest(second, 7));
        CreateCommand differentRequest = GeofenceRules.parseCreate(raw.replace(ID, "22222222-2222-4222-8222-222222222222"));
        assertEquals(GeofenceRules.digest(command, 7), GeofenceRules.digest(differentRequest, 7));
        CreateCommand differentReason = new CreateCommand(command.projectId(), command.code(), command.areaType(),
                0, command.requestId(), "changed", command.shape());
        assertNotEquals(GeofenceRules.digest(command, 7), GeofenceRules.digest(differentReason, 7));
        assertNotEquals(GeofenceRules.digest(command, 7), GeofenceRules.digest(command, 8));
        assertNotNull(GeofenceRules.likePattern("A|B%_C"));
    }

    @Test
    void rejectsStrictJsonShapeAndReferenceViolations() {
        bad("{" + "\"projectId\":\"101\",\"projectId\":\"101\"}");
        bad(createJson("AREA_01", "FIELD_SURVEY", "项目资料") + " {}");
        bad(createJson("AREA_01", "FIELD_SURVEY", "项目资料").replace("\"projectId\":\"101\"", "\"projectId\":101"));
        bad(createJson("area_01", "FIELD_SURVEY", "项目资料"));
        bad(createJson("AREA-01", "FIELD_SURVEY", "项目资料").replace("\"expectedVersion\":0", "\"expectedVersion\":1"));
        bad(createJson("AREA_01", "FIELD_SURVEY", "项目资料").replace("\"reason\":\"G26\"", "\"reason\":\"G26\",\"extra\":1"));
        bad(createJson("AREA_01", "FIELD_SURVEY", "项目资料").replace("项目资料", "https://example.invalid/source"));
        bad(createJson("AREA_01", "FIELD_SURVEY", "项目资料").replace("100.01\",\"20.01", "100.01\",\"20.01\"} , [\"100.01\",\"20.01\""));
        bad(createJson("AREA_01", "FIELD_SURVEY", "项目资料").replace("[\"100\",\"20\"]", "[0,0]"));
        bad(createJson("AREA_01", "FIELD_SURVEY", "项目资料").replace("WGS84", "GCJ02"));
        bad(createJson("AREA_01", "FIELD_SURVEY", "项目资料").replace("\"sourceProvider\":\"FIELD_SURVEY\"",
                "\"sourceProvider\":\"FIELD_SURVEY\",\"unknown\":\"x\""));
        bad("{\"projectId\":\"101\",\"value\":\"" + "x".repeat(32768) + "\"}");
        bad("{\"projectId\":\"0101\",\"code\":\"A\"}");
        bad("{\"projectId\":\"101\",\"code\":\"\"}");
        bad("{\"projectId\":\"101\",\"code\":\"A\",\"extra\":null}");
    }

    @Test
    void parsesGetParametersWithDefaultsAndRejectsUnknownOrNonCanonicalNumbers() {
        PageQuery defaults = GeofenceRules.parsePageQuery(Map.of("projectId", "101"));
        assertNull(defaults.areaType());
        assertNull(defaults.areaStatus());
        assertEquals(1, defaults.pageNo());
        assertEquals(20, defaults.pageSize());
        PageQuery filtered = GeofenceRules.parsePageQuery(Map.of(
                "projectId", "101", "pageNo", "2", "pageSize", "100",
                "areaType", "OPERATION_AREA", "areaStatus", "DISABLED", "name", " 100%项目 "));
        assertEquals(AreaType.OPERATION_AREA, filtered.areaType());
        assertEquals(AreaStatus.DISABLED, filtered.areaStatus());
        assertEquals("100%项目", filtered.name());
        badParam(Map.of("projectId", "101", "pageNo", "01"));
        badParam(Map.of("projectId", "101", "pageSize", "101"));
        badParam(Map.of("projectId", "101", "areaType", "all"));
        badParam(Map.of("projectId", "101", "unknown", "x"));
        badParam(Map.of("projectId", "0"));
        Key key = GeofenceRules.parseKeyQuery(Map.of("projectId", "101", "geofenceId", "202"));
        assertEquals(101, key.projectId());
        assertEquals(202, key.geofenceId());
        VersionKey version = GeofenceRules.parseVersionQuery(Map.of(
                "projectId", "101", "geofenceId", "202", "version", "7"));
        assertEquals(7, version.version());
    }

    @Test
    void parsesVerificationBodiesIncludingExplicitProducerNullAndExactLocationType() {
        VerifyLocationCommand producer = GeofenceRules.parseVerifyLocation("""
                {"projectId":"101","geofenceId":"202","version":3,"type":"PRODUCER","producerId":"301","servicePointId":null}
                """);
        assertNull(producer.servicePointId());
        VerifyLocationCommand point = GeofenceRules.parseVerifyLocation("""
                {"projectId":"101","geofenceId":"202","version":3,"type":"SERVICE_POINT","producerId":"301","servicePointId":"401"}
                """);
        assertEquals(401L, point.servicePointId());
        bad("{\"projectId\":\"101\",\"geofenceId\":\"202\",\"version\":3,\"type\":\"PRODUCER\",\"producerId\":\"301\",\"servicePointId\":\"401\"}");
        bad("{\"projectId\":\"101\",\"geofenceId\":\"202\",\"version\":3,\"type\":\"SERVICE_POINT\",\"producerId\":\"301\",\"servicePointId\":null}");
        VerifyLatestCommand latest = GeofenceRules.parseVerifyLatest(
                "{\"projectId\":\"101\",\"geofenceId\":\"202\",\"version\":3,\"vehicleId\":\"501\"}");
        assertEquals(501, latest.vehicleId());
    }

    @Test
    void utcCursorIsCanonicalScopedAndTamperRejected() {
        LocalDateTime from = GeofenceRules.parseUtc("2026-12-27T00:00:00Z");
        LocalDateTime to = GeofenceRules.parseUtc("2026-12-27T01:00:00.123Z");
        VersionKey key = new VersionKey(101, 202, 3);
        String encoded = GeofenceRules.encodeCursor(key, 501, from, to, "YWJj");
        assertEquals("YWJj", GeofenceRules.decodeCursor(encoded, key, 501, from, to));
        bad(() -> GeofenceRules.decodeCursor(encoded, key, 502, from, to));
        bad(() -> GeofenceRules.decodeCursor(encoded, new VersionKey(101, 202, 4), 501, from, to));
        bad(() -> GeofenceRules.decodeCursor(encoded.substring(0, encoded.length() - 1), key, 501, from, to));
        assertThrows(ServiceException.class, () -> GeofenceRules.parseUtc("0001-01-01T00:00:00Z"));
        assertThrows(ServiceException.class, () -> GeofenceRules.normalizeVerifyHistory(
                new VerifyHistoryCommand(key, 501, from, from.plusHours(24).plusNanos(1_000_000), null, 100)));
        assertFalse(GeofenceRules.canonicalCursorTime(from).isEmpty());
    }

    @Test
    void directNormalizationRejectsForgedInvalidShape() {
        Coordinate p1 = GeofenceGeometry.coordinate("100", "20");
        Coordinate p2 = GeofenceGeometry.coordinate("100.01", "20");
        Coordinate p3 = GeofenceGeometry.coordinate("100.01", "20.01");
        Polygon forged = new Polygon(List.of(p1, p2, p3),
                2, "[[\"100.0000000\",\"20.0000000\"],[\"100.0100000\",\"20.0100000\"]]");
        bad(() -> GeofenceRules.normalizeShape(new Shape("服务区", CoordinateSystem.WGS84, forged,
                SourceProvider.FIELD_SURVEY, "项目资料")));
    }

    private static final AreaType AREA_TYPE_CHECK = AreaType.SERVICE_AREA;

    private static String createJson(String code, String sourceProvider, String sourceReference) {
        return """
                {"projectId":"101","code":"%s","areaType":"SERVICE_AREA","expectedVersion":0,
                 "requestId":"11111111-1111-4111-8111-111111111111","reason":"G26","shape":{
                 "name":"服务区域","coordinateSystem":"WGS84",
                 "vertices":[["100","20"],["100.01","20"],["100.01","20.01"],["100","20.01"]],
                 "sourceProvider":"%s","sourceReference":"%s"}}
                """.formatted(code, sourceProvider, sourceReference);
    }

    private static void bad(String raw) {
        ServiceException error = assertThrows(ServiceException.class, () -> GeofenceRules.parseCreate(raw));
        assertEquals(BAD_REQUEST.getCode(), error.getCode());
    }

    private static void badParam(Map<String, String> params) {
        ServiceException error = assertThrows(ServiceException.class, () -> GeofenceRules.parsePageQuery(params));
        assertEquals(BAD_REQUEST.getCode(), error.getCode());
    }

    private static void bad(Runnable action) {
        ServiceException error = assertThrows(ServiceException.class, action::run);
        assertEquals(BAD_REQUEST.getCode(), error.getCode());
    }
}
