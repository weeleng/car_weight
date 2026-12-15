package cn.iocoder.yudao.module.sanitation.operation.service.weighing;

import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.IngestEventApi;
import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.operation.adapter.weighing.MobaWeighingAdapter;
import cn.iocoder.yudao.module.sanitation.operation.model.weighing.StandardWeighingEvent;
import org.springframework.stereotype.Service;

@Service
public class WeighingProjectionService {
    public enum Outcome { ACKNOWLEDGE, REFUSE }
    private final IngestEventApi events;
    private final WeighingPersistenceService business;
    private final MobaWeighingAdapter moba = new MobaWeighingAdapter();

    public WeighingProjectionService(IngestEventApi events, WeighingPersistenceService business) {
        this.events = events;
        this.business = business;
    }

    public Outcome consume(OriginalIngestedMessage message) {
        return TenantUtils.execute(message.tenantId(), () -> apply(message));
    }

    private Outcome apply(OriginalIngestedMessage message) {
        var event = events.findCommitted(message.tenantId(), message.sourceEventId()).orElse(null);
        if (event == null || event.tenantId() != message.tenantId() || event.id() != message.sourceEventId()
                || !event.sha256().equals(message.originalSha256())) return Outcome.REFUSE;
        if (!"MOBA-TEST".equals(event.issuer())) {
            // This projection is restricted to the approved isolated vendor source.
            return Outcome.REFUSE;
        }
        StandardWeighingEvent record;
        try {
            record = moba.project(event.id(), event.tenantId(), event.projectId(), event.vehicleId(),
                    event.receivedAt(), event.original());
        } catch (IllegalArgumentException invalidReport) {
            business.rejectInvalidProjection(event.tenantId(), event.id());
            return Outcome.ACKNOWLEDGE;
        }
        business.record(record);
        return Outcome.ACKNOWLEDGE;
    }
}
