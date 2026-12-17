package cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo;

import java.math.BigDecimal;
import java.time.Instant;

public record WeighingRespVO(long id, long sourceEventId, long projectId, long vehicleId, Instant occurredAt,
                             Instant receivedAt, String timeQuality, BigDecimal grossWeight,
                             BigDecimal tareWeight, BigDecimal netWeight, String weighingMode,
                             String measurementStatus, String projectionVersion, Long vehicleHistoryId,
                             String wasteType, String vehiclePlateSnapshot, String projectNameSnapshot) {}
