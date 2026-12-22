package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDate;

@Data
public class CollectionPageReqVO {
    @Positive
    private Long projectId;
    @Positive
    private Long vehicleId;
    @Min(0)
    @Max(3)
    private Integer status;
    @Size(max = 32)
    private String wasteType;
    @NotNull
    private LocalDate workDateFrom;
    @NotNull
    private LocalDate workDateTo;
    @Min(1)
    private int pageNo = 1;
    @Min(1)
    @Max(100)
    private int pageSize = 20;
}
