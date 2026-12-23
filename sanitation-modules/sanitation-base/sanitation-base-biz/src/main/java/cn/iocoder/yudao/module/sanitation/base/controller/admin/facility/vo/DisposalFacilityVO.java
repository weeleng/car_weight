package cn.iocoder.yudao.module.sanitation.base.controller.admin.facility.vo;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import lombok.Data;

public final class DisposalFacilityVO {
    private DisposalFacilityVO() {}

    public record Save(@Positive Long id, @NotNull @Positive Long projectId, @Positive Integer expectedVersion,
            @NotBlank @Pattern(regexp = "[A-Z0-9_-]{1,64}") String code,
            @NotBlank @Size(max = 256) String name, @NotNull @Min(0) @Max(3) Integer type,
            @NotBlank @Size(max = 256) String operator, @NotNull @Min(1) @Max(15) Integer mask,
            @NotBlank @Size(max = 512) String address, @Size(max = 128) String contactName,
            @Size(max = 64) String contactPhone, @Size(max = 256) String receivingHours,
            @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 7) BigDecimal longitude,
            @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 2, fraction = 7) BigDecimal latitude,
            @NotNull @Min(0) @Max(1) Integer status, @Size(max = 512) String remark) {}

    @Data
    public static class Page {
        @Positive private Long projectId;
        @Min(0) @Max(1) private Integer status;
        @Size(max = 128) private String name;
        @Min(1) private int pageNo = 1;
        @Min(1) @Max(100) private int pageSize = 20;
    }
}
