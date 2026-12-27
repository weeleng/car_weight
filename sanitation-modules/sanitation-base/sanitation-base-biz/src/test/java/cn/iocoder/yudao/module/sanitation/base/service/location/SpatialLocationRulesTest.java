package cn.iocoder.yudao.module.sanitation.base.service.location;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpatialLocationRulesTest {
    private static final String SAVE = """
            {
              "projectId":"9007199254740993",
              "type":"PRODUCER",
              "producerId":"9007199254740995",
              "servicePointId":null,
              "expectedVersion":0,
              "requestId":"11111111-1111-4111-8111-111111111111",
              "reason":"  field survey  ",
              "confirmDirect":true,
              "position":{
                "longitude":"121.1",
                "latitude":"31.12",
                "coordinateSystem":"WGS84",
                "sourceKind":"MANUAL_COORD",
                "sourceProvider":"FIELD_SURVEY",
                "sourceReference":"  survey note  ",
                "accuracyM":"5.5"
              }
            }
            """;

    private static final String POINT_SAVE = SAVE
            .replace("\"type\":\"PRODUCER\"", "\"type\":\"SERVICE_POINT\"")
            .replace("\"servicePointId\":null", "\"servicePointId\":\"9007199254740997\"")
            .replace("\"confirmDirect\":true", "\"confirmDirect\":false");

    @Test
    void acceptsStrictSaveAndNormalizesCanonicalValues() {
        SpatialLocationRules.SaveArgs save = SpatialLocationRules.parseSave(SAVE);
        assertEquals(9007199254740993L, save.projectId());
        assertEquals(9007199254740995L, save.producerId());
        assertEquals(SpatialLocationRules.ObjectType.PRODUCER, save.type());
        assertEquals("field survey", save.reason());
        assertEquals("survey note", save.sourceReference());
        assertEquals(new BigDecimal("121.1000000"), save.longitude());
        assertEquals(new BigDecimal("31.1200000"), save.latitude());
        assertEquals(new BigDecimal("5.50"), save.accuracyM());
        assertTrue(save.confirmDirect());

        SpatialLocationRules.SaveArgs point = SpatialLocationRules.parseSave(POINT_SAVE);
        assertEquals(SpatialLocationRules.ObjectType.SERVICE_POINT, point.type());
        assertEquals(9007199254740997L, point.servicePointId());
        assertEquals(false, point.confirmDirect());

        String mapPick = SAVE
                .replace("\"coordinateSystem\":\"WGS84\"", "\"coordinateSystem\":\"CGCS2000\"")
                .replace("\"sourceKind\":\"MANUAL_COORD\"", "\"sourceKind\":\"MAP_PICK\"")
                .replace("\"sourceProvider\":\"FIELD_SURVEY\"", "\"sourceProvider\":\"TIANDITU\"")
                .replace("\"accuracyM\":\"5.5\"", "\"accuracyM\":null");
        assertEquals(SpatialLocationRules.SourceKind.MAP_PICK, SpatialLocationRules.parseSave(mapPick).sourceKind());
    }

    @Test
    void rejectsUnknownDuplicateWrongTypeAndInvalidJson() {
        String rootEnd = SAVE.substring(0, SAVE.lastIndexOf('}')) + ",\"tenantId\":1}";
        String duplicate = SAVE.replace("\"projectId\":\"9007199254740993\",",
                "\"projectId\":\"9007199254740993\",\"projectId\":\"9007199254740993\",");
        String nestedUnknown = SAVE.replace("\"accuracyM\":\"5.5\"", "\"accuracyM\":\"5.5\",\"extra\":1");
        assertBad(SAVE.replace("\"servicePointId\":null,", ""));
        assertBad(SAVE.replaceFirst(",\\s*\"accuracyM\":\"5.5\"", ""));
        assertBad(SAVE.replace("\"accuracyM\":\"5.5\"", "\"accuracyM\":null,\"unexpected\":\"x\""));
        assertBadWithdraw("{\"projectId\":\"1\",\"type\":\"PRODUCER\",\"producerId\":\"2\","
                + "\"expectedVersion\":1,\"requestId\":\"11111111-1111-4111-8111-111111111111\","
                + "\"reason\":\"withdraw\"}");
        assertBad(SAVE.replace("\"projectId\":\"9007199254740993\"", "\"projectId\":9007199254740993"));
        assertBad(SAVE.replace("\"expectedVersion\":0", "\"expectedVersion\":\"0\""));
        assertBad(SAVE.replace("\"expectedVersion\":0", "\"expectedVersion\":0.0"));
        assertBad(SAVE.replace("\"expectedVersion\":0", "\"expectedVersion\":true"));
        assertBad(SAVE.replace("\"WGS84\"", "\"wgs84\""));
        assertBad(SAVE.replace("\"longitude\":\"121.1\"", "\"longitude\":\"121.12345678\""));
        assertBad(SAVE.replace("\"longitude\":\"121.1\"", "\"longitude\":\"121.1e0\""));
        assertBad(SAVE.replace("\"coordinateSystem\":\"WGS84\"", "\"coordinateSystem\":\"UNKNOWN\""));
        assertBad(SAVE.replace("\"sourceKind\":\"MANUAL_COORD\"", "\"sourceKind\":\"map_pick\""));
        assertBad(SAVE.replace("\"sourceProvider\":\"FIELD_SURVEY\"", "\"sourceProvider\":\"UNKNOWN\""));
        assertBad(SAVE.replace("\"longitude\":\"121.1\"", "\"longitude\":\"0\"")
                .replace("\"latitude\":\"31.12\"", "\"latitude\":\"-0.0\""));
        assertBad(SAVE.replace("\"accuracyM\":\"5.5\"", "\"accuracyM\":\"0\""));
        assertBad(SAVE.replace("\"sourceReference\":\"  survey note  \"",
                "\"sourceReference\":\"https://example.test/source\""));
        assertBad(SAVE.replace("\"confirmDirect\":true", "\"confirmDirect\":false"));
        assertBad(POINT_SAVE.replace("\"confirmDirect\":false", "\"confirmDirect\":true"));
        assertBad(POINT_SAVE.replace("\"servicePointId\":\"9007199254740997\"", "\"servicePointId\":null"));
        assertBad(SAVE.replace("\"servicePointId\":null", "\"servicePointId\":\"9007199254740997\""));
        assertBad(rootEnd);
        assertBad(duplicate);
        assertBad(nestedUnknown);
        assertBad(SAVE + " trailing");
    }

    @Test
    void validatesQueriesWithdrawAndResolve() {
        Map<String, String> page = new LinkedHashMap<>();
        page.put("projectId", "9007199254740993");
        page.put("type", "SERVICE_POINT");
        page.put("name", "50%_x");
        SpatialLocationRules.PageArgs parsed = SpatialLocationRules.parsePageQuery(page);
        assertEquals(1, parsed.pageNo());
        assertEquals(20, parsed.pageSize());
        assertEquals(0, parsed.archiveStatus());
        assertEquals("50|%|_x", SpatialLocationRules.likePattern(parsed.name()));
        page.put("archiveStatus", "ALL");
        {
            Map<String, String> all = new LinkedHashMap<>(page);
            all.remove("name");
            all.put("projectId", "1");
            all.put("type", "PRODUCER");
            all.put("pageNo", "2");
            all.put("pageSize", "100");
            SpatialLocationRules.PageArgs allPage = SpatialLocationRules.parsePageQuery(all);
            assertNull(allPage.archiveStatus());
            assertEquals(2, allPage.pageNo());
            assertEquals(100, allPage.pageSize());
        }
        Map<String, String> unknown = new LinkedHashMap<>(page);
        unknown.put("tenantId", "1");
        assertBadQuery(() -> SpatialLocationRules.parsePageQuery(unknown));

        SpatialLocationRules.WithdrawArgs withdraw = SpatialLocationRules.parseWithdraw("""
                {"projectId":"1","type":"PRODUCER","producerId":"2","servicePointId":null,
                 "expectedVersion":1,"requestId":"11111111-1111-4111-8111-111111111111","reason":"withdraw"}
                """);
        assertEquals(1, withdraw.expectedVersion());
        assertNull(withdraw.servicePointId());
        assertBadWithdraw("""
                {"projectId":"1","type":"PRODUCER","producerId":"2","servicePointId":null,
                 "expectedVersion":1,"requestId":"11111111-1111-4111-8111-111111111111","reason":"withdraw",
                 "position":null}
                """);
        assertBadWithdraw("""
                {"projectId":"1","type":"PRODUCER","producerId":"2","servicePointId":null,
                 "expectedVersion":0,"requestId":"11111111-1111-4111-8111-111111111111","reason":"withdraw"}
                """);
        assertBadResolve(() -> SpatialLocationRules.parseResolve(
                "{\"projectId\":\"1\",\"objects\":[{\"type\":\"PRODUCER\",\"producerId\":\"2\"}]}"));

        List<SpatialLocationRules.KeyArgs> objects = new ArrayList<>();
        objects.add(new SpatialLocationRules.KeyArgs(1, SpatialLocationRules.ObjectType.PRODUCER, 2, null));
        objects.add(new SpatialLocationRules.KeyArgs(1, SpatialLocationRules.ObjectType.SERVICE_POINT, 2, 3L));
        assertEquals(2, SpatialLocationRules.normalizeResolve(new SpatialLocationRules.ResolveArgs(1, objects)).objects().size());
        assertBadResolve(() -> SpatialLocationRules.normalizeResolve(new SpatialLocationRules.ResolveArgs(1,
                List.of(objects.get(0), objects.get(0)))));
        List<SpatialLocationRules.KeyArgs> tooMany = new ArrayList<>();
        for (int i = 0; i < 101; i++) {
            tooMany.add(new SpatialLocationRules.KeyArgs(1, SpatialLocationRules.ObjectType.PRODUCER, i + 2, null));
        }
        assertBadResolve(() -> SpatialLocationRules.normalizeResolve(new SpatialLocationRules.ResolveArgs(1, tooMany)));
    }

    @Test
    void digestIsCanonicalAndSensitiveToActorContentAndVersion() {
        SpatialLocationRules.SaveArgs a = SpatialLocationRules.parseSave(SAVE);
        String equivalent = SAVE.replace("\"longitude\":\"121.1\"", "\"longitude\":\"121.1000000\"")
                .replace("\"latitude\":\"31.12\"", "\"latitude\":\"31.1200000\"")
                .replace("\"accuracyM\":\"5.5\"", "\"accuracyM\":\"5.50\"")
                .replace("  field survey  ", "field survey")
                .replace("  survey note  ", "survey note");
        SpatialLocationRules.SaveArgs b = SpatialLocationRules.parseSave(equivalent);
        assertEquals(SpatialLocationRules.digest(a, 7), SpatialLocationRules.digest(b, 7));
        assertNotEquals(SpatialLocationRules.digest(a, 7), SpatialLocationRules.digest(a, 8));
        assertNotEquals(SpatialLocationRules.digest(a, 7), SpatialLocationRules.digest(
                SpatialLocationRules.parseSave(SAVE.replace("field survey", "another reason")), 7));
        assertTrue(SpatialLocationRules.digest(a, 7).matches("[0-9a-f]{64}"));
    }

    private static void assertBad(String raw) {
        ServiceException error = assertThrows(ServiceException.class, () -> SpatialLocationRules.parseSave(raw));
        assertEquals(BAD_REQUEST.getCode(), error.getCode());
    }

    private static void assertBadWithdraw(String raw) {
        ServiceException error = assertThrows(ServiceException.class, () -> SpatialLocationRules.parseWithdraw(raw));
        assertEquals(BAD_REQUEST.getCode(), error.getCode());
    }

    private static void assertBadQuery(Runnable action) {
        ServiceException error = assertThrows(ServiceException.class, action::run);
        assertEquals(BAD_REQUEST.getCode(), error.getCode());
    }

    private static void assertBadResolve(Runnable action) {
        ServiceException error = assertThrows(ServiceException.class, action::run);
        assertEquals(BAD_REQUEST.getCode(), error.getCode());
    }
}
