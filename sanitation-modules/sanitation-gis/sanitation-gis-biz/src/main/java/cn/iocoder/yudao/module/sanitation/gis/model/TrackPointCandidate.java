package cn.iocoder.yudao.module.sanitation.gis.model;

import java.math.BigDecimal;
import java.time.Instant;

public record TrackPointCandidate(Instant capturedAt, BigDecimal longitude, BigDecimal latitude,
                                  BigDecimal speed, BigDecimal heading, BigDecimal accuracy,
                                  Rejection rejection) {
    public enum Rejection {
        INVALID_PAYLOAD, INVALID_TIME, INVALID_COORDINATE, UNSUPPORTED_COORDINATE_SYSTEM, INVALID_FIX,
        INVALID_QUALITY, UNRESOLVED_HISTORY, SCOPE_MISMATCH
    }

    public static TrackPointCandidate rejected(Instant capturedAt, Rejection code) {
        return new TrackPointCandidate(capturedAt,null,null,null,null,null,code);
    }
}
