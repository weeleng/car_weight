package cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;

public final class DeliveryVO {
    private DeliveryVO() {}

    public record Command(@NotNull @Positive Long projectId, @Positive Long id, @Positive Integer expectedVersion,
            @NotBlank @Pattern(regexp = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}") String requestId,
            @Size(max = 512) String reason) {}

    public record BatchSave(@NotNull @Valid Command command, @NotNull @Positive Long facilityId,
            @NotNull @Positive Long vehicleId, @NotNull OffsetDateTime windowStart, @NotNull OffsetDateTime windowEnd,
            @NotNull OffsetDateTime departedAt, @Size(max = 512) String remark) {}

    public record Link(@NotNull @Valid Command command,
            @NotEmpty @Size(max = 100) java.util.List<@NotNull @Positive Long> weighingIds) {}

    public record RecordCommand(@NotNull @Valid Command command, @NotNull @Positive Long batchId,
            @NotNull @Positive Integer batchVersion, @Valid Facts facts,
            @Pattern(regexp = "[0-9a-f]{64}") String expectedBasisSha256, @Size(max = 16) String reminderPct) {}

    public record Facts(@NotNull @Min(0) @Max(2) Integer weightMode, @NotNull @Min(0) @Max(2) Integer sourceType,
            OffsetDateTime businessTime, @Size(max = 16) String grossWeight, @Size(max = 16) String tareWeight,
            @Size(max = 16) String netWeight, OffsetDateTime grossAt, OffsetDateTime tareAt,
            @Size(max = 256) String ticketNumber, LocalDate ticketDate, @Size(max = 128) String receiverName,
            @NotNull @Size(max = 3) java.util.List<@NotNull @Positive Long> attachmentIds) {}

    @lombok.Data
    public static class Page {
        @Positive private Long projectId;
        @Positive private Long vehicleId;
        @Positive private Long facilityId;
        @Min(0) @Max(3) private Integer status;
        @jakarta.validation.constraints.Pattern(regexp = "OTHER|KITCHEN|RECYCLABLE|HAZARDOUS") private String wasteType;
        @NotNull private LocalDate dateFrom;
        @NotNull private LocalDate dateTo;
        @Min(1) private int pageNo = 1;
        @Min(1) @Max(100) private int pageSize = 20;
    }

    public static final class UtcTime extends com.fasterxml.jackson.databind.JsonSerializer<LocalDateTime> {
        @Override
        public void serialize(LocalDateTime value, com.fasterxml.jackson.core.JsonGenerator json,
                              com.fasterxml.jackson.databind.SerializerProvider context) throws java.io.IOException {
            json.writeString(new java.time.format.DateTimeFormatterBuilder().appendInstant(3).toFormatter()
                    .format(value.toInstant(ZoneOffset.UTC)));
        }
    }
}
