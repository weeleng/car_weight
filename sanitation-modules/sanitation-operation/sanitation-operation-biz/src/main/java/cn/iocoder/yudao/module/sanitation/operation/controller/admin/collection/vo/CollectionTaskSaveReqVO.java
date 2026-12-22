package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionRules;
import java.time.*;
import java.util.List;

public record CollectionTaskSaveReqVO(@NotNull @Positive Long projectId, @NotBlank @Pattern(regexp = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}") String requestId, @Positive Long id, @Positive Integer expectedVersion, @Positive Long planId, @NotNull @Positive Long vehicleId,
        @NotBlank @Size(max = 128) String name, @NotNull LocalDate workDate, @NotNull CollectionRules.Kind type,
        @NotNull OffsetDateTime plannedStart, @NotNull OffsetDateTime plannedEnd, @Size(max = 512) String remark,
        @Size(max = 512) String reason, @NotNull @Size(max = 100) List<@NotNull @Valid Point> points) {
    public record Point(@NotNull @Positive Long producerId, @Positive Long servicePointId, @NotNull @Positive Integer sequenceNo) {}
}
