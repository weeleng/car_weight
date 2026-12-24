package cn.iocoder.yudao.module.sanitation.operation.api;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

/** Read-only operational aggregates for the project monthly analysis board. */
public interface AnalysisOperationApi {

    String WEIGHING_QUERY = "sanitation:weighing:query";
    String WEIGHING_EXPORT = "sanitation:statistics:export";
    String TASK_QUERY = "sanitation:collection:query";
    String TASK_EXPORT = "sanitation:analysis:export";
    String DELIVERY_QUERY = "sanitation:delivery:query";
    String DELIVERY_EXPORT = "sanitation:delivery:export";
    String WEIGHING_REVIEW_QUERY = "sanitation:weighing-review:query";

    WeighingData weighing(long projectId, Instant from, Instant cutoff, boolean export);

    TaskData task(long projectId, YearMonth month, boolean export);

    DeliveryData delivery(long projectId, YearMonth month, Instant from, Instant cutoff, boolean export);

    record WeighingData(String timeBasis, String qualityTimeBasis, WeighingOverview overview,
                        List<TrendRow> trend, List<WasteRow> waste, QualityData quality) {
        public WeighingData {
            trend = List.copyOf(trend);
            waste = List.copyOf(waste);
        }
    }

    record WeighingOverview(String recordCount, String effectiveCount, String effectiveKg,
                            String assignedKg, String unassignedKg, String unallocatableKg,
                            String conservationErrorCount, String conservationDifferenceKg,
                            String effectiveWeightKnownCount, String effectiveWeightUnknownCount) {}

    record TrendRow(String period, String recordCount, String effectiveKg) {}

    record WasteRow(String wasteType, String recordCount, String effectiveKg) {}

    record QualityData(String untrustedTimeCount, String unknownWasteCount, String pendingCount,
                       String confirmedCount, String correctedCount, String excludedCount,
                       String needsEvidenceCount, String unallocatableCount) {}

    record TaskData(String timeBasis, TaskOverview overview, TaskPointResults points) {}

    record TaskOverview(String waitingCount, String runningCount, String completedCount,
                        String cancelledCount, String totalCount, String completionRate) {}

    record TaskPointResults(String pendingCount, String collectedCount, String noWasteCount,
                            String closedCount, String incompleteCount, String eligibleCount,
                            String resultRate) {}

    record DeliveryData(String batchTimeBasis, String deliveryTimeBasis, BatchSummary batches,
                        AcceptedSummary accepted, List<FacilityRow> facilities,
                        String facilityGroupCount, String distinctFacilityIdCount,
                        String facilityGroupNote) {
        public DeliveryData {
            facilities = List.copyOf(facilities);
        }
    }

    record BatchSummary(String draftCount, String transitCount, String deliveredCount,
                        String cancelledCount, String totalCount) {}

    record AcceptedSummary(String acceptedCount, String receivedNetKnownCount,
                           String receivedNetUnknownCount, String receivedNetKnownKg,
                           String reconciledCount, String pendingReconciliationCount,
                           String uncomputableCount, String reconciledEffectiveKg,
                           String reconciledReceivedKg, String reconciledDifferenceKg) {}

    record FacilityRow(String facilityId, String facilityName, String acceptedCount,
                       String receivedNetKnownCount, String receivedNetUnknownCount,
                       String receivedNetKnownKg) {}
}
