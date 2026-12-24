package cn.iocoder.yudao.module.sanitation.event.service.relay;

import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.IngestEventApi;
import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.event.api.message.TrackIngestRoute;
import cn.iocoder.yudao.module.sanitation.event.config.IngestRelayProperties;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestOutboxMapper;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/** Moves one claim at a time so a batch cannot consume leases while waiting for earlier sends. */
public final class IngestOutboxRelay {
    private final TransactionTemplate transaction;
    private final IngestOutboxMapper mapper;
    private final IngestEventApi events;
    private final IngestOutboxPublisher publisher;
    private final IngestRelayProperties properties;
    private final Clock clock;

    public IngestOutboxRelay(PlatformTransactionManager manager, IngestOutboxMapper mapper, IngestEventApi events,
                           IngestOutboxPublisher publisher, IngestRelayProperties properties, Clock clock) {
        this.transaction = new TransactionTemplate(manager);
        this.mapper = mapper;
        this.events = events;
        this.publisher = publisher;
        this.properties = properties;
        this.clock = clock;
    }

    public int runOnce(long tenantId) {
        if (!properties.enabled() || !properties.tenants().contains(tenantId)) return 0;
        if (TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Relay cannot run inside an ambient transaction");
        }
        return TenantUtils.execute(tenantId, () -> relay(tenantId));
    }

    private int relay(long tenantId) {
        int handled = 0;
        while (handled < properties.batchSize() && !Thread.currentThread().isInterrupted()) {
            var claim = transaction.execute(status -> take(tenantId));
            if (claim == null) break;
            handled++;
            if (claim.token() == null) continue;
            IngestOutboxPublisher.Result outcome;
            try {
                var original = events.findCommitted(tenantId, claim.event()).orElse(null);
                if (original == null) {
                    outcome = IngestOutboxPublisher.Result.INVALID_MESSAGE;
                } else {
                    var event = new OriginalIngestedMessage(tenantId, claim.event(), original.sha256());
                    outcome = TrackIngestRoute.sourceKind(original.issuer()) >= 0
                            ? publisher.publishTrack(claim.id(), event) : publisher.publish(claim.id(), event);
                }
            } catch (RuntimeException transientFailure) {
                outcome = IngestOutboxPublisher.Result.TRANSPORT_FAILURE;
            }
            boolean success = outcome == IngestOutboxPublisher.Result.CONFIRMED;
            boolean terminal = claim.attempt() >= properties.maxAttempts()
                    || outcome == IngestOutboxPublisher.Result.INVALID_MESSAGE;
            String status = success ? "PUBLISHED" : terminal ? "FAILED" : "RETRY";
            String error = success ? null : outcome.name();
            LocalDateTime finished = now();
            transaction.executeWithoutResult(tx -> mapper.finish(tenantId, claim.id(), claim.token(), finished, status,
                    success || terminal ? null : finished.plus(properties.retryDelay()), success ? finished : null, error));
        }
        return handled;
    }

    private Claim take(long tenant) {
        LocalDateTime now = now();
        var row = mapper.lockCandidate(tenant, now);
        if (row == null) return null;
        int attempts = row.getAttemptCount();
        if (attempts >= properties.maxAttempts()) {
            if (mapper.exhaust(tenant, row.getId()) != 1) throw new IllegalStateException("Failed to exhaust claim");
            return new Claim(row.getId(), row.getEventId(), null, attempts);
        }
        byte[] token = UUID.randomUUID().toString().getBytes(StandardCharsets.US_ASCII);
        if (mapper.claim(tenant, row.getId(), token, now.plus(properties.lease())) != 1) {
            throw new IllegalStateException("Failed to reserve outbox item");
        }
        return new Claim(row.getId(), row.getEventId(), token, attempts + 1);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
    }

    private record Claim(long id, long event, byte[] token, int attempt) {}
}
