package cn.iocoder.yudao.module.sanitation.base.controller.admin.rfidbinding.vo;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.rfidbinding.RfidBindingDO;
import cn.iocoder.yudao.module.sanitation.base.service.rfidbinding.RfidBindingService.BindingView;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;

public record RfidBindingRespVO(Long id, Long projectId, String projectName, String identificationType,
                               String identificationNamespace, String identificationValue, Long producerId,
                               String producerName, Long servicePointId, String servicePointName,
                               Integer capacityLiter, Long version, Instant validFrom, Instant validTo,
                               String creator, String remark) {
    public static RfidBindingRespVO from(RfidBindingDO row) {
        return new RfidBindingRespVO(row.getId(), row.getProjectId(), null, row.getIdentificationType(),
                row.getIdentificationNamespace(), HexFormat.of().withUpperCase().formatHex(row.getIdentificationValue()),
                row.getProducerId(), null, row.getServicePointId(), null, row.getCapacityLiter(), row.getVersion(),
                row.getValidFrom().toInstant(ZoneOffset.UTC),
                row.getValidTo() == null ? null : row.getValidTo().toInstant(ZoneOffset.UTC), row.getCreator(), row.getRemark());
    }

    public static RfidBindingRespVO from(BindingView view) {
        RfidBindingDO row = view.binding();
        return new RfidBindingRespVO(row.getId(), row.getProjectId(), view.projectName(), row.getIdentificationType(),
                row.getIdentificationNamespace(), HexFormat.of().withUpperCase().formatHex(row.getIdentificationValue()),
                row.getProducerId(), view.producerName(), row.getServicePointId(), view.servicePointName(),
                row.getCapacityLiter(), row.getVersion(), row.getValidFrom().toInstant(ZoneOffset.UTC),
                row.getValidTo() == null ? null : row.getValidTo().toInstant(ZoneOffset.UTC), row.getCreator(), row.getRemark());
    }
}
