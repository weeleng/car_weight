package cn.iocoder.yudao.module.sanitation.gis.adapter;

import cn.iocoder.yudao.module.sanitation.gis.model.TrackPointCandidate;
import cn.iocoder.yudao.module.sanitation.gis.service.TrackPointRules;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.Instant;

import static cn.iocoder.yudao.module.sanitation.gis.model.TrackPointCandidate.Rejection.*;
import static cn.iocoder.yudao.module.sanitation.gis.model.TrackPointCandidate.rejected;

@Component
public final class IsolatedTrackAdapter {
    private final ObjectMapper wire=new ObjectMapper().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public TrackPointCandidate read(byte[] raw, Instant receivedAt) {
        if (raw.length==0 || raw.length>4096) return rejected(null,INVALID_PAYLOAD);
        final JsonNode node;
        try {
            node=wire.readTree(raw);
            if (node==null || !node.isObject()) return rejected(null,INVALID_PAYLOAD);
        } catch (IOException malformed) {
            return rejected(null,INVALID_PAYLOAD);
        }
        final Instant captured;
        try {
            captured=TrackPointRules.parseUtc(text(node,"capturedAt"));
        } catch (IllegalArgumentException | DateTimeException malformed) {
            return rejected(null,INVALID_TIME);
        }
        if (captured.isAfter(receivedAt)) return rejected(captured,INVALID_TIME);
        if (!"WGS84".equals(text(node,"coordinateSystem"))) return rejected(captured,UNSUPPORTED_COORDINATE_SYSTEM);
        var fix=node.path("fixValid");
        if (!fix.isBoolean() || !fix.booleanValue()) return rejected(captured,INVALID_FIX);
        final BigDecimal lon;
        final BigDecimal lat;
        try {
            lon=TrackPointRules.decimal(text(node,"longitude"),7,-180,180,true);
            lat=TrackPointRules.decimal(text(node,"latitude"),7,-90,90,true);
        } catch (IllegalArgumentException invalid) {
            return rejected(captured,INVALID_COORDINATE);
        }
        if (!TrackPointRules.coordinates(lon,lat)) return rejected(captured,INVALID_COORDINATE);
        try {
            return new TrackPointCandidate(captured,lon,lat,optional(node,"speedKmh",300,true),
                    optional(node,"headingDeg",360,false),optional(node,"accuracyM",100,true),null);
        } catch (IllegalArgumentException invalid) {
            return rejected(captured,INVALID_QUALITY);
        }
    }

    private static String text(JsonNode node,String key) {
        var value=node.path(key);
        return value.isTextual() ? value.textValue() : null;
    }

    private static BigDecimal optional(JsonNode parent,String key,int max,boolean inclusive) {
        var value=parent.get(key);
        if (value==null || value.isNull()) return null;
        return TrackPointRules.decimal(value.textValue(),3,0,max,inclusive);
    }
}
