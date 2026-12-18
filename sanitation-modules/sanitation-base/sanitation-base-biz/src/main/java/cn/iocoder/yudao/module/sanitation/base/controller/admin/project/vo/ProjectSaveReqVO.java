package cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo;

import jakarta.validation.constraints.*;

public record ProjectSaveReqVO(
        @Positive Long id,
        @NotBlank @Size(max = 64) String projectCode,
        @NotBlank @Size(max = 128) String projectName,
        @Min(0) @Max(1) Integer status,
        @Size(max = 512) String remark) {}
