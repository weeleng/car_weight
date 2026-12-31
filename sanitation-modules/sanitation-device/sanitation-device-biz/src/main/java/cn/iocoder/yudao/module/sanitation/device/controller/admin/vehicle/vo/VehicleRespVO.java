package cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle.vo;

import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehicle.VehicleDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory.VehicleHistoryDO;

import java.time.Instant;
import java.time.ZoneOffset;

public record VehicleRespVO(Long id, String vehicleCode, Integer status, String remark, Long historyId, Long projectId,
                            String projectName, String plateNumber, String wasteType, Long version,
                            Instant validFrom, Instant validTo) {
    public static VehicleRespVO from(VehicleDO vehicle, VehicleHistoryDO history) {
        return from(vehicle, history, null);
    }

    public static VehicleRespVO from(VehicleDO vehicle, VehicleHistoryDO history, String projectName) {
        return new VehicleRespVO(vehicle.getId(), vehicle.getVehicleCode(), vehicle.getStatus(), vehicle.getRemark(),
                history.getId(), history.getProjectId(), projectName, history.getPlateNumber(),
                history.getWasteType(), history.getVersion(), history.getValidFrom().toInstant(ZoneOffset.UTC),
                history.getValidTo() == null ? null : history.getValidTo().toInstant(ZoneOffset.UTC));
    }
}
