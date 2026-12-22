package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record CollectionLinkReqVO(@NotNull @Positive Long projectId, @NotBlank @Pattern(regexp = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}") String requestId, @Positive Long id, @Positive Integer expectedVersion, @Positive Long sourceTaskId, @Positive Integer sourceVersion,
        @NotEmpty @Size(max = 100) java.util.List<@NotNull @Positive Long> weighingIds, @Size(max = 512) String reason) {}
