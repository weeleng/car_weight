package cn.iocoder.yudao.module.sanitation.event.api.ingest;

import java.time.Instant;
import java.util.Optional;

/** Trusted original access for the TRACK projection, scoped to current tenant. */
public interface TrackOriginalApi {
    record TrackOriginal(long eventId, long tenantId, long projectId, long vehicleId, long terminalId,
                         long sourceGrantId, String issuer, String deviceUid, byte[] original,
                         String sha256, Instant receivedAt) {
        public TrackOriginal { original = original.clone(); }
        @Override public byte[] original() { return original.clone(); }
    }

    Optional<TrackOriginal> findTrackOriginal(long tenantId, long sourceEventId);
}
