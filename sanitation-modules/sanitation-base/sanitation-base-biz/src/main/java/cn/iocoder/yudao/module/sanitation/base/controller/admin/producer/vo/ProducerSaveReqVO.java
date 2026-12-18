package cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo;

import jakarta.validation.constraints.*;

public record ProducerSaveReqVO(
        @Positive Long id,
        @NotNull @Positive Long projectId,
        @NotBlank @Size(max = 64) String producerCode,
        @NotBlank @Size(max = 256) String producerName,
        @NotBlank String producerType,
        @Size(max = 18) String creditCode,
        @Size(max = 64) String contactName,
        @Size(max = 32) String contactPhone,
        @Size(max = 512) String address,
        @Min(0) @Max(1) Integer status,
        @Size(max = 512) String remark) {}
