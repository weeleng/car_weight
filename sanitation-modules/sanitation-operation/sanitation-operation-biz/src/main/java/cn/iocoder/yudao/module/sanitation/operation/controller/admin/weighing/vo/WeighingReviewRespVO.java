package cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo;

import java.util.List;

public final class WeighingReviewRespVO {
    private WeighingReviewRespVO() {}

    public record Page<T>(String total, List<T> list) {}

    public record Row(String weighingId, String sourceEventId, String projectId, String vehicleId, String occurredAt,
                      String sourceRecordAt, String receivedAt, String timeQuality, String vehicleHistoryId,
                      String projectName, String vehiclePlate, String wasteType, String mode, String measurementStatus,
                      String grossWeight, String tareWeight, String netWeight, List<String> exceptions,
                      int revision, String reviewStatus, String effectiveNetWeight) {}

    public record OriginDetail(String weighingDetailId, int detailNo, String binPosition, String identificationType,
                               String identificationStatus, String attributionStatus, String producerId,
                               String servicePointId, String producerName, String servicePointName,
                               String grossWeight, String tareWeight, String netWeight, boolean keepAllowed,
                               boolean manualAllowed) {}

    public record Review(String reviewId, String weighingId, int revision, String requestId, String decision,
                         String reviewedNetWeight, String reason, String evidenceRef, String reviewerUserId,
                         String reviewedAt, List<ReviewDetail> details) {}

    public record ReviewDetail(String weighingDetailId, int detailNo, String reviewedNetWeight, String attributionState,
                               String attributionOrigin, String producerId, String servicePointId,
                               String producerName, String servicePointName) {}

    public record RecordView(Row record, List<OriginDetail> details, Review latest) {}

    public record Summary(String recordCount, String pendingCount, String confirmedCount, String correctedCount,
                          String excludedCount, String needsEvidenceCount, String acceptedCount,
                          String effectiveNetWeight, String unallocatableAcceptedCount, String unresolvedAcceptedCount) {}
}
