package cn.iocoder.yudao.module.sanitation.device.controller.admin.device.vo;

import jakarta.validation.constraints.*;

public record DeviceSaveReqVO(@Positive Long id, @NotNull @Positive Long projectId, @Positive Long vehicleId,
                              @Positive Long terminalId, @PositiveOrZero Long expectedVersion,
                              @Positive Long replaceDeviceId, @PositiveOrZero Long replaceExpectedVersion,
                              @Size(max = 64) String deviceCode, @Size(max = 128) String deviceName,
                              @Pattern(regexp = "[A-Za-z0-9._:-]{1,64}") String issuer,
                              @Pattern(regexp = "[A-Za-z0-9._:-]{1,64}") String deviceUid,
                              @Size(max = 128) String manufacturer, @Size(max = 128) String model,
                              @Min(0) @Max(1) Integer status, @Size(max = 512) String remark) {
}
