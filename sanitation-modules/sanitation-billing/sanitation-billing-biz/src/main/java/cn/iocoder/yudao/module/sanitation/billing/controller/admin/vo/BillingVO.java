package cn.iocoder.yudao.module.sanitation.billing.controller.admin.vo;

import jakarta.validation.constraints.*;
import lombok.Data;

public final class BillingVO {
    private BillingVO() {}

    @Data
    public static class Query {
        @NotBlank @Pattern(regexp="[1-9][0-9]{0,18}")
        private String projectId;
        @Pattern(regexp="[1-9][0-9]{0,18}")
        private String producerId;
        private String month;
        @Min(1)
        private int pageNo = 1;
        @Min(1) @Max(100)
        private int pageSize = 20;
    }
}
