package cn.iocoder.yudao.module.sanitation.analysis.service;

import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.analysis.controller.admin.vo.AnalysisVO;
import cn.iocoder.yudao.module.sanitation.analysis.service.AnalysisPermissions.Section;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.billing.api.AnalysisBillingApi;
import cn.iocoder.yudao.module.sanitation.operation.api.AnalysisOperationApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

@Service
public class AnalysisService {
    private final ProjectAccessApi projects;
    private final SecurityFrameworkService security;
    private final AnalysisOperationApi operation;
    private final AnalysisBillingApi billing;

    public AnalysisService(ProjectAccessApi projects, SecurityFrameworkService security,
                           AnalysisOperationApi operation, AnalysisBillingApi billing) {
        this.projects = projects;
        this.security = security;
        this.operation = operation;
        this.billing = billing;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AnalysisVO.MonthlyResp monthly(AnalysisVO.Query query) {
        return build(query, false);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AnalysisVO.MonthlyResp export(AnalysisVO.Query query) {
        return build(query, true);
    }

    private AnalysisVO.MonthlyResp build(AnalysisVO.Query query, boolean export) {
        if (query == null) throw invalidParamException("无效查询");
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        var plan = AnalysisRules.plan(query.projectId(), query.month(), query.sections(), now);
        projects.requireTenant();
        projects.requireProject(plan.projectId());
        AnalysisPermissions.require(security, export, plan.sections());

        AnalysisVO.Weighing weighing = null;
        AnalysisVO.Task task = null;
        AnalysisVO.Delivery delivery = null;
        AnalysisVO.Billing billingResult = null;
        for (Section section : plan.sections()) {
            switch (section) {
                case WEIGHING -> weighing = mapWeighing(operation.weighing(plan.projectId(),
                        plan.window().from(), plan.window().cutoff(), export));
                case TASK -> task = mapTask(operation.task(plan.projectId(), plan.month(), export));
                case DELIVERY -> delivery = mapDelivery(operation.delivery(plan.projectId(), plan.month(),
                        plan.window().from(), plan.window().cutoff(), export));
                case BILLING -> billingResult = mapBilling(billing.billing(plan.projectId(), plan.month(), export));
            }
        }
        return new AnalysisVO.MonthlyResp(Long.toString(plan.projectId()), plan.month().toString(),
                AnalysisRules.iso(plan.window().from()), AnalysisRules.iso(plan.window().to()),
                AnalysisRules.iso(plan.window().cutoff()), AnalysisRules.iso(plan.window().queriedAt()),
                AnalysisRules.TIMEZONE, plan.sections().stream().map(Enum::name).toList(),
                weighing, task, delivery, billingResult);
    }

    private static AnalysisVO.Weighing mapWeighing(AnalysisOperationApi.WeighingData data) {
        var overview = data.overview();
        return new AnalysisVO.Weighing(data.timeBasis(), data.qualityTimeBasis(),
                new AnalysisVO.WeighingOverview(overview.recordCount(), overview.effectiveCount(),
                        overview.effectiveKg(), overview.assignedKg(), overview.unassignedKg(),
                        overview.unallocatableKg(), overview.conservationErrorCount(),
                        overview.conservationDifferenceKg(), overview.effectiveWeightKnownCount(),
                        overview.effectiveWeightUnknownCount()),
                data.trend().stream().map(row -> new AnalysisVO.TrendRow(row.period(), row.recordCount(),
                        row.effectiveKg())).toList(),
                data.waste().stream().map(row -> new AnalysisVO.WasteRow(row.wasteType(), row.recordCount(),
                        row.effectiveKg())).toList(),
                new AnalysisVO.Quality(data.quality().untrustedTimeCount(), data.quality().unknownWasteCount(),
                        data.quality().pendingCount(), data.quality().confirmedCount(),
                        data.quality().correctedCount(), data.quality().excludedCount(),
                        data.quality().needsEvidenceCount(), data.quality().unallocatableCount()));
    }

    private static AnalysisVO.Task mapTask(AnalysisOperationApi.TaskData data) {
        return new AnalysisVO.Task(data.timeBasis(),
                new AnalysisVO.TaskOverview(data.overview().waitingCount(), data.overview().runningCount(),
                        data.overview().completedCount(), data.overview().cancelledCount(),
                        data.overview().totalCount(), data.overview().completionRate()),
                new AnalysisVO.PointResults(data.points().pendingCount(), data.points().collectedCount(),
                        data.points().noWasteCount(), data.points().closedCount(), data.points().incompleteCount(),
                        data.points().eligibleCount(), data.points().resultRate()));
    }

    private static AnalysisVO.Delivery mapDelivery(AnalysisOperationApi.DeliveryData data) {
        return new AnalysisVO.Delivery(data.batchTimeBasis(), data.deliveryTimeBasis(),
                new AnalysisVO.BatchSummary(data.batches().draftCount(), data.batches().transitCount(),
                        data.batches().deliveredCount(), data.batches().cancelledCount(),
                        data.batches().totalCount()),
                new AnalysisVO.AcceptedSummary(data.accepted().acceptedCount(),
                        data.accepted().receivedNetKnownCount(), data.accepted().receivedNetUnknownCount(),
                        data.accepted().receivedNetKnownKg(), data.accepted().reconciledCount(),
                        data.accepted().pendingReconciliationCount(), data.accepted().uncomputableCount(),
                        data.accepted().reconciledEffectiveKg(), data.accepted().reconciledReceivedKg(),
                        data.accepted().reconciledDifferenceKg()),
                data.facilities().stream().map(row -> new AnalysisVO.FacilityRow(row.facilityId(),
                        row.facilityName(), row.acceptedCount(), row.receivedNetKnownCount(),
                        row.receivedNetUnknownCount(), row.receivedNetKnownKg())).toList(),
                data.facilityGroupCount(), data.distinctFacilityIdCount(), data.facilityGroupNote());
    }

    private static AnalysisVO.Billing mapBilling(AnalysisBillingApi.BillingData data) {
        return new AnalysisVO.Billing(data.timeBasis(), data.confirmedBaseAmount(),
                data.confirmedAdjustmentAmount(), data.confirmedReceivableAmount(),
                data.types().stream().map(row -> new AnalysisVO.BillingType(row.runType(), row.runTypeName(),
                        row.confirmedCount(), row.confirmedAmount(), row.draftCount(), row.voidCount(),
                        row.totalCount())).toList());
    }
}
