package cn.iocoder.yudao.module.sanitation.operation.service.weighing;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.event.api.message.OriginalIngestedMessage;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.message.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.message.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.*;
import cn.iocoder.yudao.module.sanitation.operation.model.weighing.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Service
public class WeighingPersistenceService {
    public enum Result { RECORDED, REJECTED, DUPLICATE }
    private static final byte[] CONSUMER = "SANITATION_WEIGHING".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] TYPE = OriginalIngestedMessage.TYPE.getBytes(StandardCharsets.US_ASCII);
    private final TransactionTemplate transaction;
    private final BusinessInboxMapper inbox;
    private final WeighingRecordMapper records;
    private final WeighingDetailMapper details;
    private final BusinessOutboxMapper outbox;

    public WeighingPersistenceService(PlatformTransactionManager manager, BusinessInboxMapper inbox,
                                    WeighingRecordMapper records, WeighingDetailMapper details,
                                    BusinessOutboxMapper outbox) {
        transaction = new TransactionTemplate(manager);
        this.inbox = inbox;
        this.records = records;
        this.details = details;
        this.outbox = outbox;
    }

    public Result record(StandardWeighingEvent event) {
        return commit(event.tenantId(), event.sourceEventId(), event);
    }

    public Result rejectInvalidProjection(long tenantId, long sourceId) {
        return commit(tenantId, sourceId, null);
    }

    private Result commit(long tenantId, long sourceId, StandardWeighingEvent event) {
        if (tenantId <= 0 || sourceId <= 0 || TenantContextHolder.isIgnore()
                || !Objects.equals(TenantContextHolder.getTenantId(), tenantId)
                || TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Expected an isolated business transaction and matching tenant");
        }
        try {
            return Objects.requireNonNull(transaction.execute(status -> write(tenantId, sourceId, event)));
        } catch (DuplicateInbox duplicate) {
            var existing = inbox.selectOne(Wrappers.<BusinessInboxDO>lambdaQuery()
                    .eq(BusinessInboxDO::getTenantId, tenantId)
                    .eq(BusinessInboxDO::getSourceEventId, sourceId)
                    .eq(BusinessInboxDO::getConsumerCode, CONSUMER)
                    .eq(BusinessInboxDO::getMessageType, TYPE));
            if (existing == null || !("RECORDED".equals(existing.getProcessingStatus())
                    || "REJECTED".equals(existing.getProcessingStatus()))) {
                throw new IllegalStateException("Existing inbox has no durable outcome");
            }
            return Result.DUPLICATE;
        }
    }

    private Result write(long tenantId, long sourceId, StandardWeighingEvent event) {
        var audit = LocalDateTime.now(ZoneOffset.UTC).withNano(0);
        var item = new BusinessInboxDO();
        item.setTenantId(tenantId);
        item.setSourceEventId(sourceId);
        item.setConsumerCode(CONSUMER.clone());
        item.setMessageType(TYPE.clone());
        item.setProcessingStatus("PROCESSING");
        item.setCreateTime(audit);
        item.setUpdateTime(audit);
        try {
            requireOne(inbox.insert(item));
        } catch (DuplicateKeyException duplicate) {
            throw new DuplicateInbox(duplicate);
        }
        Result result = Result.REJECTED;
        if (event == null) {
            item.setFailureCode("INVALID_WEIGHING_PROJECTION");
        } else {
            writeWeighing(event, audit);
            result = Result.RECORDED;
        }
        item.setProcessingStatus(result.name());
        item.setProcessedAt(LocalDateTime.now(ZoneOffset.UTC).truncatedTo(java.time.temporal.ChronoUnit.MILLIS));
        requireOne(inbox.updateById(item));
        return result;
    }

    private void writeWeighing(StandardWeighingEvent event, LocalDateTime audit) {
        var row = new WeighingRecordDO();
        row.setTenantId(event.tenantId());
        row.setSourceEventId(event.sourceEventId());
        row.setProjectId(event.projectId());
        row.setVehicleId(event.vehicleId());
        row.setOccurredAt(utc(event.occurredAt()));
        row.setSourceRecordAt(utc(event.sourceRecordAt()));
        row.setReceivedAt(utc(event.receivedAt()));
        row.setTimeQuality(event.timeQuality());
        row.setGrossWeight(WeightMeasurement.kilograms(event.weights().grossGrams()));
        row.setTareWeight(WeightMeasurement.kilograms(event.weights().tareGrams()));
        row.setNetWeight(WeightMeasurement.kilograms(event.weights().netGrams()));
        row.setWeighingMode(event.mode().name());
        row.setMeasurementStatus(event.status().name());
        row.setLongitude(event.longitude());
        row.setLatitude(event.latitude());
        row.setCoordinateSystem(event.coordinateSystem());
        row.setSourceStatus(event.sourceStatus());
        row.setSourceErrorCode(event.sourceErrorCode());
        row.setProjectionVersion(event.projectionVersion());
        row.setCreateTime(audit);
        row.setUpdateTime(audit);
        requireOne(records.insert(row));
        long weighingId = Objects.requireNonNull(row.getId());
        for (var bin : event.bins()) {
            var child = new WeighingDetailDO();
            child.setTenantId(event.tenantId());
            child.setWeighingId(weighingId);
            child.setDetailNo(bin.detailNo());
            child.setBinPosition(bin.binPosition());
            child.setIdentificationType(bin.identificationType());
            child.setIdentificationValue(bin.identificationValue());
            child.setIdentificationStatus(bin.identificationStatus());
            child.setProducerId(bin.producerId());
            child.setServicePointId(bin.servicePointId());
            child.setAttributionStatus(bin.attributionStatus());
            child.setGrossWeight(WeightMeasurement.kilograms(bin.weights().grossGrams()));
            child.setTareWeight(WeightMeasurement.kilograms(bin.weights().tareGrams()));
            child.setNetWeight(WeightMeasurement.kilograms(bin.weights().netGrams()));
            child.setCreateTime(audit);
            child.setUpdateTime(audit);
            requireOne(details.insert(child));
        }
        var message = new BusinessOutboxDO();
        message.setTenantId(event.tenantId());
        message.setAggregateId(weighingId);
        message.setMessageType("WEIGHING_RECORDED".getBytes(StandardCharsets.US_ASCII));
        message.setMessagePayload(("{\"weighingId\":" + weighingId + ",\"sourceEventId\":"
                + event.sourceEventId() + ",\"tenantId\":" + event.tenantId() + "}").getBytes(StandardCharsets.UTF_8));
        message.setStatus("PENDING");
        message.setCreateTime(audit);
        message.setUpdateTime(audit);
        requireOne(outbox.insert(message));
    }

    private static LocalDateTime utc(Instant value) {
        return value == null ? null : LocalDateTime.ofInstant(value, ZoneOffset.UTC);
    }

    private static void requireOne(int affected) {
        if (affected != 1) throw new IllegalStateException("Unexpected business write count");
    }

    private static final class DuplicateInbox extends RuntimeException {
        DuplicateInbox(DuplicateKeyException cause) { super(cause); }
    }
}
