package cn.iocoder.yudao.module.sanitation.base.controller.admin.rfidbinding.vo;

import jakarta.validation.constraints.*;

public record RfidBindingSaveReqVO(@NotNull @Positive Long projectId,
                                  @NotBlank @Size(max = 32) String identificationType,
                                  @NotBlank @Size(max = 64) String identificationNamespace,
                                  @NotBlank @Size(max = 256) String identificationValue,
                                  @Positive Long producerId, @Positive Long servicePointId,
                                  @Positive Integer capacityLiter, @NotNull @PositiveOrZero Long expectedVersion,
                                  @Size(max = 512) String remark) {
}
