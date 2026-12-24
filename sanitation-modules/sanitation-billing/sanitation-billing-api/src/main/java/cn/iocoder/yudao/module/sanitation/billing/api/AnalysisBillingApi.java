package cn.iocoder.yudao.module.sanitation.billing.api;

import java.time.YearMonth;
import java.util.List;

/** Read-only confirmed billing aggregates for the project monthly analysis board. */
public interface AnalysisBillingApi {

    String BILLING_QUERY = "sanitation:billing:query";
    String BILLING_EXPORT = "sanitation:billing:export";

    BillingData billing(long projectId, YearMonth month, boolean export);

    record BillingData(String timeBasis, String confirmedBaseAmount, String confirmedAdjustmentAmount,
                       String confirmedReceivableAmount, List<TypeSummary> types) {
        public BillingData {
            types = List.copyOf(types);
        }
    }

    record TypeSummary(String runType, String runTypeName, String confirmedCount,
                       String confirmedAmount, String draftCount, String voidCount,
                       String totalCount) {}
}
