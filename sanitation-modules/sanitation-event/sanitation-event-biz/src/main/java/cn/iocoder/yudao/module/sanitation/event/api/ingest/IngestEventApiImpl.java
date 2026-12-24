package cn.iocoder.yudao.module.sanitation.event.api.ingest;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.common.http.OriginalBytes;
import cn.iocoder.yudao.module.sanitation.common.http.Sha256Digest;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.dto.IngestEventDTO;
import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.api.message.TrackIngestRoute;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestEventMapper;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestOutboxMapper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;

@Service
public final class IngestEventApiImpl implements IngestEventApi, TrackOriginalApi {
    private final IngestEventMapper events;
    private final IngestOutboxMapper outbox;

    public IngestEventApiImpl(IngestEventMapper events, IngestOutboxMapper outbox) {
        this.events = events;
        this.outbox = outbox;
    }

    @Override
    public Optional<IngestEventDTO> findCommitted(long tenantId, long sourceEventId) {
        if (tenantId <= 0 || sourceEventId <= 0 || TenantContextHolder.isIgnore()
                || !Objects.equals(TenantContextHolder.getTenantId(), tenantId)) return Optional.empty();
        var row = events.findTenantEvent(tenantId, sourceEventId);
        if (row == null) return Optional.empty();
        var message = outbox.findMessage(tenantId, sourceEventId,
                OriginalIngestedMessage.TYPE.getBytes(StandardCharsets.US_ASCII));
        String digest = HexFormat.of().formatHex(row.getPayloadSha256());
        if (message == null || !Arrays.equals(row.getRawPayload(), message.getMessagePayload())
                || !Sha256Digest.fromHex(digest).matches(OriginalBytes.copyOf(row.getRawPayload()))) {
            throw new IllegalStateException("Committed original integrity verification failed");
        }
        return Optional.of(new IngestEventDTO(row.getId(), row.getTenantId(), row.getProjectId(), row.getVehicleId(),
                new String(row.getIssuer(), StandardCharsets.US_ASCII),
                new String(row.getDeviceUid(), StandardCharsets.US_ASCII),
                row.getRawPayload(), digest, row.getServerObservedTime().toInstant(ZoneOffset.UTC)));
    }
    @Override
    public Optional<TrackOriginal> findTrackOriginal(long tenantId, long sourceEventId) {
        return findCommitted(tenantId, sourceEventId)
                .filter(original -> TrackIngestRoute.sourceKind(original.issuer()) >= 0)
                .map(original -> {
                    var row = events.findTenantEvent(tenantId, sourceEventId);
                    return new TrackOriginal(sourceEventId, tenantId, row.getProjectId(), row.getVehicleId(),
                            row.getTerminalId(), row.getSourceGrantId(), original.issuer(), original.deviceUid(),
                            row.getRawPayload(), original.sha256(), row.getServerObservedTime().toInstant(ZoneOffset.UTC));
                });
    }
}
