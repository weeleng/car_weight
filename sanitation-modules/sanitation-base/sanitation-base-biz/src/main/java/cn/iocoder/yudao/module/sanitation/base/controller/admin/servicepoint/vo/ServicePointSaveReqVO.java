package cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo;

import jakarta.validation.constraints.*;

public record ServicePointSaveReqVO(
        @Positive Long id,
        @NotNull @Positive Long projectId,
        @NotNull @Positive Long producerId,
        @NotBlank @Size(max = 64) String pointCode,
        @NotBlank @Size(max = 256) String pointName,
        @NotBlank String pointType,
        @Size(max = 512) String address,
        @Min(0) @Max(1) Integer status,
        @Size(max = 512) String remark) {}
