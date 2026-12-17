package cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle.vo;

import jakarta.validation.constraints.*;

public record VehicleSaveReqVO(@Positive Long id, @Size(max = 64) String vehicleCode,
                               @NotNull @Positive Long projectId, @Size(max = 32) String plateNumber,
                               String wasteType, @PositiveOrZero Long expectedVersion,
                               @Min(0) @Max(1) Integer status, @Size(max = 512) String remark) {
}
