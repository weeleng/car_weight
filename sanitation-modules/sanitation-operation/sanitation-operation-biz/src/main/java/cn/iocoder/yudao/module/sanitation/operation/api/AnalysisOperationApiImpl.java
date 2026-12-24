package cn.iocoder.yudao.module.sanitation.operation.api;

import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics.AnalysisOperationMapper;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.CollectionStatisticsService;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.StatisticsQuery;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.StatisticsQuery.Granularity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY, readOnly = true)
public class AnalysisOperationApiImpl implements AnalysisOperationApi {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final Duration MAX_WINDOW = Duration.ofDays(32);
    private static final String WEIGHING_TIME_BASIS = "TRUSTED_OCCURRED_AT[from,cutoff)";
    private static final String WEIGHING_QUALITY_TIME_BASIS =
            "TRUSTED_OCCURRED_AT|UNTRUSTED_RECEIVED_AT[from,cutoff), not additive";
    private static final String TASK_TIME_BASIS = "WORK_DATE_FULL_MONTH";
    private static final String DELIVERY_BATCH_TIME_BASIS = "WORK_DATE_FULL_MONTH";
    private static final String DELIVERY_FACT_TIME_BASIS = "ACCEPTED_BUSINESS_TIME[from,cutoff)";
    private static final String FACILITY_GROUP_NOTE =
            "设施按 facility_id 与批次 facility_name_snapshot 分组；历史更名会产生多组，不代表独立设施数";

    private final ProjectAccessApi projects;
    private final SecurityFrameworkService security;
    private final CollectionStatisticsService statistics;
    private final AnalysisOperationMapper mapper;

    @Override
    public WeighingData weighing(long projectId, Instant from, Instant cutoff, boolean export) {
        long tenant = scope(projectId);
        requirePermission(WEIGHING_QUERY);
        if (export) requirePermission(WEIGHING_EXPORT);
        var window = occurrenceWindow(from, cutoff);
        if (!window.start().isBefore(window.end())) return emptyWeighing();

        var query = new StatisticsQuery(Long.toString(projectId), window.start().toString(),
                window.end().toString(), null, null, null, null, Granularity.DAY, null, null, null);
        var overview = statistics.overview(query);
        var trend = statistics.trend(query);
        var quality = statistics.quality(query);
        var coverage = Objects.requireNonNull(mapper.weighingCoverage(tenant, projectId,
                utc(window.start()), utc(window.end())), "Missing weighing coverage");

        var summary = overview.summary();
        String effectiveCount = requiredText(summary.get("effectiveCount"), "effectiveCount");
        long effective = parseLong(effectiveCount, "effectiveCount");
        if (coverage.effectiveCount() != effective
                || Math.addExact(coverage.knownCount(), coverage.unknownCount()) != coverage.effectiveCount()) {
            throw new IllegalStateException("Inconsistent weighing weight coverage");
        }

        var overviewData = new WeighingOverview(
                requiredText(summary.get("recordCount"), "recordCount"), effectiveCount,
                nullableText(summary.get("effectiveKg")),
                requiredText(summary.get("assignedKg"), "assignedKg"),
                requiredText(summary.get("unassignedKg"), "unassignedKg"),
                requiredText(summary.get("unallocatableKg"), "unallocatableKg"),
                requiredText(summary.get("conservationErrorCount"), "conservationErrorCount"),
                requiredText(summary.get("conservationDifferenceKg"), "conservationDifferenceKg"),
                Long.toString(coverage.knownCount()), Long.toString(coverage.unknownCount()));
        List<TrendRow> trendRows = new ArrayList<>();
        for (Map<String, Object> row : trend.list()) {
            trendRows.add(new TrendRow(requiredText(row.get("period"), "period"),
                    requiredText(row.get("recordCount"), "recordCount"),
                    nullableText(row.get("effectiveKg"))));
        }
        List<WasteRow> wasteRows = new ArrayList<>();
        for (Map<String, Object> row : overview.list()) {
            wasteRows.add(new WasteRow(requiredText(row.get("wasteType"), "wasteType"),
                    requiredText(row.get("recordCount"), "recordCount"),
                    nullableText(row.get("effectiveKg"))));
        }
        var qualitySummary = quality.summary();
        var qualityData = new QualityData(
                requiredText(qualitySummary.get("untrustedTimeCount"), "untrustedTimeCount"),
                requiredText(qualitySummary.get("unknownWasteCount"), "unknownWasteCount"),
                requiredText(qualitySummary.get("pendingCount"), "pendingCount"),
                requiredText(qualitySummary.get("confirmedCount"), "confirmedCount"),
                requiredText(qualitySummary.get("correctedCount"), "correctedCount"),
                requiredText(qualitySummary.get("excludedCount"), "excludedCount"),
                requiredText(qualitySummary.get("needsEvidenceCount"), "needsEvidenceCount"),
                requiredText(qualitySummary.get("unallocatableCount"), "unallocatableCount"));
        return new WeighingData(WEIGHING_TIME_BASIS, WEIGHING_QUALITY_TIME_BASIS, overviewData,
                trendRows, wasteRows, qualityData);
    }

    @Override
    public TaskData task(long projectId, YearMonth month, boolean export) {
        long tenant = scope(projectId);
        requirePermission(TASK_QUERY);
        if (export) requirePermission(TASK_EXPORT);
        validateMonth(month);
        LocalDate start = month.atDay(1);
        LocalDate end = month.plusMonths(1).atDay(1);
        var tasks = Objects.requireNonNull(mapper.taskStatus(tenant, projectId, start, end), "Missing task status");
        if (tasks.invalidCount() != 0
                || sum(tasks.waitingCount(), tasks.runningCount(), tasks.completedCount(), tasks.cancelledCount())
                != tasks.totalCount()) {
            throw new IllegalStateException("Inconsistent collection task status");
        }
        long nonCancelled = tasks.totalCount() - tasks.cancelledCount();
        var points = Objects.requireNonNull(mapper.taskPointResults(tenant, projectId, start, end),
                "Missing task point result");
        long pointTotal = sum(points.pendingCount(), points.collectedCount(), points.noWasteCount(),
                points.closedCount(), points.incompleteCount());
        if (points.invalidCount() != 0 || pointTotal != points.eligibleCount()) {
            throw new IllegalStateException("Inconsistent collection task point result");
        }
        return new TaskData(TASK_TIME_BASIS,
                new TaskOverview(Long.toString(tasks.waitingCount()), Long.toString(tasks.runningCount()),
                        Long.toString(tasks.completedCount()), Long.toString(tasks.cancelledCount()),
                        Long.toString(tasks.totalCount()), percent(tasks.completedCount(), nonCancelled)),
                new TaskPointResults(Long.toString(points.pendingCount()), Long.toString(points.collectedCount()),
                        Long.toString(points.noWasteCount()), Long.toString(points.closedCount()),
                        Long.toString(points.incompleteCount()), Long.toString(points.eligibleCount()),
                        percent(points.collectedCount() + points.noWasteCount(), points.eligibleCount())));
    }

    @Override
    public DeliveryData delivery(long projectId, YearMonth month, Instant from, Instant cutoff, boolean export) {
        long tenant = scope(projectId);
        requirePermission(DELIVERY_QUERY);
        requirePermission(WEIGHING_QUERY);
        requirePermission(WEIGHING_REVIEW_QUERY);
        if (export) requirePermission(DELIVERY_EXPORT);
        validateMonth(month);
        var window = occurrenceWindow(from, cutoff);
        LocalDate start = month.atDay(1);
        LocalDate end = month.plusMonths(1).atDay(1);
        var batches = Objects.requireNonNull(mapper.deliveryBatchStatus(tenant, projectId, start, end),
                "Missing delivery batch status");
        if (batches.invalidCount() != 0
                || sum(batches.draftCount(), batches.transitCount(), batches.deliveredCount(),
                batches.cancelledCount()) != batches.totalCount()) {
            throw new IllegalStateException("Inconsistent delivery batch status");
        }
        var batchSummary = new BatchSummary(Long.toString(batches.draftCount()),
                Long.toString(batches.transitCount()), Long.toString(batches.deliveredCount()),
                Long.toString(batches.cancelledCount()), Long.toString(batches.totalCount()));
        if (!window.start().isBefore(window.end())) {
            return new DeliveryData(DELIVERY_BATCH_TIME_BASIS, DELIVERY_FACT_TIME_BASIS, batchSummary,
                    emptyAccepted(), List.of(), "0", "0", FACILITY_GROUP_NOTE);
        }

        var accepted = Objects.requireNonNull(mapper.deliveryAcceptedSummary(tenant, projectId,
                utc(window.start()), utc(window.end())), "Missing accepted delivery summary");
        if (accepted.invalidReconciliationCount() != 0
                || accepted.receivedKnownCount() + accepted.receivedUnknownCount() != accepted.acceptedCount()
                || sum(accepted.reconciledCount(), accepted.pendingReconciliationCount(),
                accepted.uncomputableCount()) != accepted.acceptedCount()) {
            throw new IllegalStateException("Inconsistent delivery reconciliation status");
        }
        var acceptedRows = mapper.deliveryFacilities(tenant, projectId, utc(window.start()), utc(window.end()), 501);
        if (acceptedRows.size() > 500) throw invalidParamException("设施分组超过 500 组，拒绝截断");
        List<FacilityRow> facilities = new ArrayList<>(acceptedRows.size());
        Set<Long> facilityIds = new HashSet<>();
        for (var row : acceptedRows) {
            if (row.receivedKnownCount() + row.receivedUnknownCount() != row.acceptedCount()) {
                throw new IllegalStateException("Inconsistent facility delivery count");
            }
            facilityIds.add(row.facilityId());
            facilities.add(new FacilityRow(Long.toString(row.facilityId()), row.facilityName(),
                    Long.toString(row.acceptedCount()), Long.toString(row.receivedKnownCount()),
                    Long.toString(row.receivedUnknownCount()), weight(row.receivedKnownKg())));
        }
        var acceptedSummary = new AcceptedSummary(Long.toString(accepted.acceptedCount()),
                Long.toString(accepted.receivedKnownCount()), Long.toString(accepted.receivedUnknownCount()),
                weight(accepted.receivedKnownKg()), Long.toString(accepted.reconciledCount()),
                Long.toString(accepted.pendingReconciliationCount()), Long.toString(accepted.uncomputableCount()),
                weight(accepted.reconciledEffectiveKg()), weight(accepted.reconciledReceivedKg()),
                weight(accepted.reconciledDifferenceKg()));
        return new DeliveryData(DELIVERY_BATCH_TIME_BASIS, DELIVERY_FACT_TIME_BASIS, batchSummary,
                acceptedSummary, facilities, Integer.toString(facilities.size()),
                Integer.toString(facilityIds.size()), FACILITY_GROUP_NOTE);
    }

    private long scope(long projectId) {
        if (projectId <= 0) throw invalidParamException("无效项目");
        long tenant = projects.requireTenant();
        projects.requireProject(projectId);
        return tenant;
    }

    private void requirePermission(String permission) {
        if (!security.hasPermission(permission)) throw exception(FORBIDDEN);
    }

    private static void validateMonth(YearMonth month) {
        if (month == null || month.isAfter(YearMonth.now(BUSINESS_ZONE))) {
            throw invalidParamException("非法或未来年月");
        }
    }

    private record Window(Instant start, Instant end) {}

    private static Window occurrenceWindow(Instant from, Instant cutoff) {
        if (from == null || cutoff == null) throw invalidParamException("无效统计窗口");
        Instant start = from.truncatedTo(ChronoUnit.MILLIS);
        Instant end = cutoff.truncatedTo(ChronoUnit.MILLIS);
        if (end.isBefore(start) || Duration.between(start, end).compareTo(MAX_WINDOW) > 0) {
            throw invalidParamException("无效统计窗口");
        }
        return new Window(start, end);
    }

    private static LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static WeighingData emptyWeighing() {
        return new WeighingData(WEIGHING_TIME_BASIS, WEIGHING_QUALITY_TIME_BASIS,
                new WeighingOverview("0", "0", "0.000", "0.000", "0.000", "0.000",
                        "0", "0.000", "0", "0"),
                List.of(), List.of(), new QualityData("0", "0", "0", "0", "0", "0", "0", "0"));
    }

    private static AcceptedSummary emptyAccepted() {
        return new AcceptedSummary("0", "0", "0", "0.000", "0", "0", "0",
                "0.000", "0.000", "0.000");
    }

    private static String nullableText(Object value) {
        if (value == null) return null;
        if (value instanceof BigDecimal decimal) return decimal.toPlainString();
        if (value instanceof Number number) return number.toString();
        return value.toString();
    }

    private static String requiredText(Object value, String field) {
        String text = nullableText(value);
        if (text == null || text.isBlank()) throw new IllegalStateException("Missing " + field);
        return text;
    }

    private static long parseLong(String value, String field) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException error) {
            throw new IllegalStateException("Invalid " + field, error);
        }
    }

    private static long sum(long... values) {
        long result = 0;
        for (long value : values) result = Math.addExact(result, value);
        return result;
    }

    private static String percent(long numerator, long denominator) {
        if (denominator == 0) return null;
        if (denominator < 0 || numerator < 0) throw new IllegalStateException("Invalid percentage input");
        return BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    private static String weight(BigDecimal value) {
        return value == null ? null : value.setScale(3, java.math.RoundingMode.UNNECESSARY).toPlainString();
    }
}
