package cn.iocoder.yudao.module.sanitation.event.api.ingest.dto;

import java.time.Instant;
import java.util.Objects;

/** Minimal immutable projection of a committed original. */
public record IngestEventDTO(long id, long tenantId, long projectId, long vehicleId, String issuer,
                            String deviceUid, byte[] original, String sha256, Instant receivedAt) {
    public IngestEventDTO {
        original = Objects.requireNonNull(original).clone();
        Objects.requireNonNull(sha256);
        Objects.requireNonNull(receivedAt);
    }

    @Override
    public byte[] original() {
        return original.clone();
    }
}
