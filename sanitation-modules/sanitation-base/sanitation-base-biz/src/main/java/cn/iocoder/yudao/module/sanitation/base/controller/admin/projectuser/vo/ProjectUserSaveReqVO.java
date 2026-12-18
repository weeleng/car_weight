package cn.iocoder.yudao.module.sanitation.base.controller.admin.projectuser.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ProjectUserSaveReqVO(@NotNull @Positive Long projectId, @NotNull @Positive Long userId,
                                  @NotNull @PositiveOrZero Long expectedVersion, @Min(0) @Max(1) Integer accessRole) {
}
