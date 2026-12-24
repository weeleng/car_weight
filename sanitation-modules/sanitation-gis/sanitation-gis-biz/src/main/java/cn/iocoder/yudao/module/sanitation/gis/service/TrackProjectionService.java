package cn.iocoder.yudao.module.sanitation.gis.service;

import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.TrackOriginalApi;
import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.api.message.TrackIngestRoute;
import cn.iocoder.yudao.module.sanitation.gis.adapter.IsolatedTrackAdapter;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@RequiredArgsConstructor
public class TrackProjectionService {
    public enum Outcome { ACK, REFUSE }
    private final TrackOriginalApi originals;
    private final IsolatedTrackAdapter adapter;
    private final TrackPersistenceService persistence;

    public Outcome consume(OriginalIngestedMessage message) throws Exception {
        if (TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("TRACK consumer cannot acknowledge an ambient transaction");
        }
        return TenantUtils.execute(message.tenantId(), () -> {
            var original=originals.findTrackOriginal(message.tenantId(),message.sourceEventId()).orElse(null);
            if (original==null || !original.sha256().equals(message.originalSha256())
                    || original.tenantId()!=message.tenantId() || original.eventId()!=message.sourceEventId()) return Outcome.REFUSE;
            int kind=TrackIngestRoute.sourceKind(original.issuer());
            if (kind<0) return Outcome.REFUSE;
            TrackPersistenceService.Result result;
            try {
                result=persistence.apply(original,kind,adapter.read(original.original(),original.receivedAt()));
            } catch (DuplicateKeyException race) {
                result=persistence.committedAfterRace(original,kind);
            }
            return result==TrackPersistenceService.Result.COMMITTED ? Outcome.ACK : Outcome.REFUSE;
        });
    }
}
