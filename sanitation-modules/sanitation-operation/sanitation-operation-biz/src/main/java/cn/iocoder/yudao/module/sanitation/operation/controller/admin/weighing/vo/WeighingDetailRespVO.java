package cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo;

import java.math.BigDecimal;

public record WeighingDetailRespVO(int detailNo, String binPosition, String identificationType,
                                   String identificationValueBase64, String identificationStatus, Long producerId,
                                   Long servicePointId, String attributionStatus, BigDecimal grossWeight,
                                   BigDecimal tareWeight, BigDecimal netWeight, String identificationNamespace,
                                   String normalizedIdentificationValue, Long rfidBindingId, Integer capacityLiter,
                                   String producerNameSnapshot, String servicePointNameSnapshot) {}
