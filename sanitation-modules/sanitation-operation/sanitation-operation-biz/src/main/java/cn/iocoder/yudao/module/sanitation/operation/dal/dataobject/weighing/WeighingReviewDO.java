package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class WeighingReviewDO {
    private Long id;
    private Long tenantId;
    private Long projectId;
    private Long weighingId;
    private int revision;
    private String requestId;
    private String requestSha256;
    private String decision;
    private BigDecimal reviewedNetWeight;
    private String reason;
    private String evidenceRef;
    private Long reviewerUserId;
    private LocalDateTime reviewedAt;

    @Data
    public static class Row {
        private Long id;
        private Long sourceEventId;
        private Long projectId;
        private Long vehicleId;
        private LocalDateTime occurredAt;
        private LocalDateTime sourceRecordAt;
        private LocalDateTime receivedAt;
        private String timeQuality;
        private Long vehicleHistoryId;
        private String projectNameSnapshot;
        private String vehiclePlateSnapshot;
        private String wasteType;
        private String weighingMode;
        private String measurementStatus;
        private BigDecimal grossWeight;
        private BigDecimal tareWeight;
        private BigDecimal netWeight;
        private boolean measurementProblem;
        private boolean timeProblem;
        private boolean attributionProblem;
        private boolean unallocatable;
        private Integer revision;
        private String reviewStatus;
        private BigDecimal reviewedNetWeight;
    }
}
