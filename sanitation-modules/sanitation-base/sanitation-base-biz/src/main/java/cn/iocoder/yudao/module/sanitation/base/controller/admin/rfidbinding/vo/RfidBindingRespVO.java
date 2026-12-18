package cn.iocoder.yudao.module.sanitation.base.controller.admin.rfidbinding.vo;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.rfidbinding.RfidBindingDO;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;

public record RfidBindingRespVO(Long id, Long projectId, String identificationType, String identificationNamespace,
                               String identificationValue, Long producerId, Long servicePointId, Integer capacityLiter,
                               Long version, Instant validFrom, Instant validTo, String creator, String remark) {
    public static RfidBindingRespVO from(RfidBindingDO row) {
        return new RfidBindingRespVO(row.getId(), row.getProjectId(), row.getIdentificationType(),
                row.getIdentificationNamespace(), HexFormat.of().withUpperCase().formatHex(row.getIdentificationValue()),
                row.getProducerId(), row.getServicePointId(), row.getCapacityLiter(), row.getVersion(),
                row.getValidFrom().toInstant(ZoneOffset.UTC),
                row.getValidTo() == null ? null : row.getValidTo().toInstant(ZoneOffset.UTC), row.getCreator(), row.getRemark());
    }
}
