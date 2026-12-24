package cn.iocoder.yudao.module.sanitation.analysis.controller.admin.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

public final class AnalysisVO {
    private AnalysisVO() {}

    public record Query(String projectId, String month, List<String> sections) {
        public Query {
            if (sections != null) sections = List.copyOf(sections);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MonthlyResp(String projectId, String month, String from, String to, String cutoff,
                              String queriedAt, String timezone, List<String> sections,
                              Weighing weighing, Task task, Delivery delivery, Billing billing) {}

    public record Weighing(String timeBasis, String qualityTimeBasis, WeighingOverview overview,
                           List<TrendRow> trend, List<WasteRow> waste, Quality quality) {}

    public record WeighingOverview(String recordCount, String effectiveCount, String effectiveKg,
                                   String assignedKg, String unassignedKg, String unallocatableKg,
                                   String conservationErrorCount, String conservationDifferenceKg,
                                   String effectiveWeightKnownCount, String effectiveWeightUnknownCount) {}

    public record TrendRow(String period, String recordCount, String effectiveKg) {}

    public record WasteRow(String wasteType, String recordCount, String effectiveKg) {}

    public record Quality(String untrustedTimeCount, String unknownWasteCount, String pendingCount,
                          String confirmedCount, String correctedCount, String excludedCount,
                          String needsEvidenceCount, String unallocatableCount) {}

    public record Task(String timeBasis, TaskOverview overview, PointResults points) {}

    public record TaskOverview(String waitingCount, String runningCount, String completedCount,
                               String cancelledCount, String totalCount, String completionRate) {}

    public record PointResults(String pendingCount, String collectedCount, String noWasteCount,
                               String closedCount, String incompleteCount, String eligibleCount,
                               String resultRate) {}

    public record Delivery(String batchTimeBasis, String deliveryTimeBasis, BatchSummary batches,
                           AcceptedSummary accepted, List<FacilityRow> facilities,
                           String facilityGroupCount, String distinctFacilityIdCount,
                           String facilityGroupNote) {}

    public record BatchSummary(String draftCount, String transitCount, String deliveredCount,
                               String cancelledCount, String totalCount) {}

    public record AcceptedSummary(String acceptedCount, String receivedNetKnownCount,
                                  String receivedNetUnknownCount, String receivedNetKnownKg,
                                  String reconciledCount, String pendingReconciliationCount,
                                  String uncomputableCount, String reconciledEffectiveKg,
                                  String reconciledReceivedKg, String reconciledDifferenceKg) {}

    public record FacilityRow(String facilityId, String facilityName, String acceptedCount,
                              String receivedNetKnownCount, String receivedNetUnknownCount,
                              String receivedNetKnownKg) {}

    public record Billing(String timeBasis, String confirmedBaseAmount, String confirmedAdjustmentAmount,
                          String confirmedReceivableAmount, List<BillingType> types) {}

    public record BillingType(String runType, String runTypeName, String confirmedCount,
                              String confirmedAmount, String draftCount, String voidCount,
                              String totalCount) {}
}
