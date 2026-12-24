package cn.iocoder.yudao.module.sanitation.gis.service;

import cn.iocoder.yudao.module.sanitation.gis.adapter.IsolatedTrackAdapter;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.TrackPointDO;
import cn.iocoder.yudao.module.sanitation.gis.model.TrackPointCandidate;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TrackPointRulesTest {
    private static final LocalDateTime NOW = LocalDateTime.parse("2026-12-24T02:00:00");

    @Test
    void exactPreferenceAndExpiryBoundaries() {
        var pda = point(2,0,5);
        assertEquals(0,TrackPointRules.latest(List.of(pda,point(0,30,2)),NOW).point().getSourceKind());
        assertEquals(2,TrackPointRules.latest(List.of(pda,point(0,31,3)),NOW).point().getSourceKind());
        assertEquals(TrackPointRules.State.FRESH,TrackPointRules.latest(List.of(point(1,180,1)),NOW).state());
        assertEquals(TrackPointRules.State.STALE,TrackPointRules.latest(List.of(point(1,181,1)),NOW).state());
        assertEquals(TrackPointRules.State.NO_VALID_POSITION,TrackPointRules.latest(List.of(point(1,-1,1)),NOW).state());
        assertEquals(4,TrackPointRules.latest(List.of(point(1,185,3),point(0,185,4)),NOW).point().getSourceEventId());
    }

    @Test
    void decimalAndQualityBoundsKeepUnroundedValues() {
        var adapter=new IsolatedTrackAdapter();
        var payload="""
            {"capturedAt":"2026-12-24T02:00:00.123Z","coordinateSystem":"WGS84","fixValid":true,
             "longitude":"180.0000000","latitude":"-90.0000000","speedKmh":"300.000","headingDeg":"359.999","accuracyM":"100.000"}
            """;
        var verified=adapt(adapter,payload);
        assertNull(verified.rejection());
        assertEquals("180.0000000",verified.longitude().toPlainString());
        assertEquals("359.999",verified.heading().toPlainString());
        assertEquals(TrackPointCandidate.Rejection.INVALID_QUALITY,adapt(adapter,payload.replace("359.999","360")).rejection());
        assertEquals(TrackPointCandidate.Rejection.INVALID_COORDINATE,adapt(adapter,payload.replace("180.0000000","1e2")).rejection());
        assertEquals(TrackPointCandidate.Rejection.INVALID_TIME,adapt(adapter,payload.replace(".123Z",".1234Z")).rejection());
        assertEquals(TrackPointCandidate.Rejection.UNSUPPORTED_COORDINATE_SYSTEM,
                adapt(adapter,payload.replace("WGS84","wgs84")).rejection());
    }

    private static TrackPointCandidate adapt(IsolatedTrackAdapter adapter,String payload) {
        return adapter.read(payload.getBytes(StandardCharsets.UTF_8), Instant.parse("2026-12-24T02:00:00.999Z"));
    }

    private static TrackPointDO point(int kind,int age,long id) {
        var p=new TrackPointDO();
        p.setSourceKind(kind);p.setCapturedAt(NOW.minusSeconds(age));p.setSourceEventId(id);
        return p;
    }
}
