package cn.iocoder.yudao.module.sanitation.event.service.ingest;

import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApi;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.dto.SourceGrantDTO;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.dto.TerminalIdentityDTO;
import cn.iocoder.yudao.module.sanitation.event.dal.dataobject.ingest.IngestEventDO;
import cn.iocoder.yudao.module.sanitation.event.dal.dataobject.ingest.IngestOutboxDO;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestEventMapper;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestOutboxMapper;
import cn.iocoder.yudao.module.sanitation.ingress.core.IngressInput;
import cn.iocoder.yudao.module.sanitation.ingress.core.IngressOrchestrator;
import cn.iocoder.yudao.module.sanitation.ingress.core.IngressUnavailable;
import cn.iocoder.yudao.module.sanitation.ingress.core.VerifiedIngressEvent;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Objects;

@Service
public final class IngestServiceImpl implements IngestService {
    private static final byte[] MESSAGE_TYPE = "ORIGINAL_INGESTED".getBytes(StandardCharsets.US_ASCII);
    private final TransactionTemplate transaction;
    private final IngressOrchestrator orchestrator;
    private final TerminalIngressApi device;
    private final IngestEventMapper events;
    private final IngestOutboxMapper outbox;

    public IngestServiceImpl(PlatformTransactionManager transactionManager, IngressOrchestrator orchestrator,
                             TerminalIngressApi device, IngestEventMapper events, IngestOutboxMapper outbox) {
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.orchestrator = orchestrator;
        this.device = device;
        this.events = events;
        this.outbox = outbox;
    }

    @Override
    public IngestResult persist(IngressInput input) {
        if (TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isSynchronizationActive()) return IngestResult.EXTERNAL_TRANSACTION;
        try {
            var verification = orchestrator.verifyForPersistence(input);
            if (verification.event().isEmpty()) return refusal(verification.refusal().orElseThrow());
            var event = verification.event().orElseThrow();
            try {
                return transact(event, false);
            } catch (SourceDuplicate duplicate) {
                // This path runs only after the insertion transaction rolled back.
                var fresh = orchestrator.verifyForPersistence(input);
                return fresh.event().isPresent() ? transact(fresh.event().orElseThrow(), true)
                        : refusal(fresh.refusal().orElseThrow());
            }
        } catch (RuntimeException failure) {
            // In particular a commit exception cannot be interpreted as a successful result.
            return IngestResult.UNAVAILABLE;
        }
    }

    private static IngestResult refusal(Object result) {
        return result instanceof IngressUnavailable ? IngestResult.UNAVAILABLE : IngestResult.REJECTED;
    }

    private IngestResult transact(VerifiedIngressEvent event, boolean existingOnly) {
        return TenantUtils.execute(event.scope().tenantId(), () -> Objects.requireNonNull(
                transaction.execute(status -> persistWithinTransaction(event, existingOnly))));
    }

    private IngestResult persistWithinTransaction(VerifiedIngressEvent verified, boolean existingOnly) {
        var s = verified.scope();
        var origin = verified.event();
        var key = origin.identity();
        var terminal = new TerminalIdentityDTO(s.terminalId(), verified.terminal().terminal().value(), s.tenantId(),
                s.credentialVersion(), verified.terminal().expiresAt());
        var grant = new SourceGrantDTO(s.grantId(), s.terminalId(), s.tenantId(), s.projectId(), s.vehicleId(),
                s.grantVersion());
        if (!device.lockCurrentAuthorization(terminal, grant, key.issuer(), key.deviceUid())) return IngestResult.REJECTED;
        byte[] issuer = key.issuer().getBytes(StandardCharsets.US_ASCII);
        byte[] deviceUid = key.deviceUid().getBytes(StandardCharsets.US_ASCII);
        var epoch = new BigDecimal(key.epoch().value());
        var seq = new BigDecimal(key.eventSeq().value());
        byte[] raw = origin.original().copyBytes();
        byte[] messageVersion = verified.versions().messageVersion().getBytes(StandardCharsets.UTF_8);
        byte[] deviceVersion = verified.versions().deviceEventVersion().getBytes(StandardCharsets.UTF_8);
        var existing = events.findBySource(s.tenantId(), issuer, deviceUid, epoch, seq);
        if (existing != null) {
            if (!Objects.equals(existing.getProjectId(), s.projectId()) || !Objects.equals(existing.getVehicleId(), s.vehicleId())
                    || !Arrays.equals(existing.getRawPayload(), raw)
                    || !Objects.equals(existing.getApiMajor(), verified.versions().apiMajor())
                    || !Arrays.equals(existing.getMessageVersion(), messageVersion)
                    || !Arrays.equals(existing.getDeviceEventVersion(), deviceVersion)) return IngestResult.REJECTED;
            var msg = outbox.findMessage(s.tenantId(), existing.getId(), MESSAGE_TYPE);
            return msg != null && Arrays.equals(msg.getMessagePayload(), raw)
                    ? IngestResult.DUPLICATE_COMMITTED : IngestResult.UNAVAILABLE;
        }
        if (existingOnly) return IngestResult.REJECTED;

        String actor = "terminal:" + s.terminalId();
        LocalDateTime auditTime = LocalDateTime.now(ZoneOffset.UTC).withNano(0);
        var row = new IngestEventDO();
        row.setIssuer(issuer);
        row.setDeviceUid(deviceUid);
        row.setEpoch(epoch);
        row.setEventSeq(seq);
        row.setRawPayload(raw);
        row.setPayloadSha256(HexFormat.of().parseHex(origin.digest().hex()));
        row.setApiMajor(verified.versions().apiMajor());
        row.setMessageVersion(messageVersion);
        row.setDeviceEventVersion(deviceVersion);
        row.setDeviceEventTime(verified.deviceEventTime().map(time -> LocalDateTime.ofInstant(time, ZoneOffset.UTC)).orElse(null));
        row.setServerObservedTime(LocalDateTime.ofInstant(verified.serverObservedAt(), ZoneOffset.UTC));
        row.setTerminalId(s.terminalId());
        row.setSourceGrantId(s.grantId());
        row.setProjectId(s.projectId());
        row.setVehicleId(s.vehicleId());
        row.setTenantId(s.tenantId());
        row.setCredentialVersion(s.credentialVersion());
        row.setGrantVersion(s.grantVersion());
        row.setCreator(actor);
        row.setUpdater(actor);
        row.setCreateTime(auditTime);
        row.setUpdateTime(auditTime);
        try {
            if (events.insert(row) != 1 || row.getId() == null) throw new IllegalStateException("Original insert failed");
        } catch (DuplicateKeyException duplicate) {
            throw new SourceDuplicate(duplicate);
        }
        var msg = new IngestOutboxDO();
        msg.setEventId(row.getId());
        msg.setTenantId(s.tenantId());
        msg.setMessageType(MESSAGE_TYPE.clone());
        msg.setStatus("PENDING");
        msg.setMessagePayload(raw);
        msg.setCreator(actor);
        msg.setUpdater(actor);
        msg.setCreateTime(auditTime);
        msg.setUpdateTime(auditTime);
        if (outbox.insert(msg) != 1) throw new IllegalStateException("Outbox insert failed");
        return IngestResult.COMMITTED;
    }

    private static final class SourceDuplicate extends RuntimeException {
        SourceDuplicate(DuplicateKeyException cause) { super(cause); }
    }
}
