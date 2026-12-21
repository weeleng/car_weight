package cn.iocoder.yudao.module.sanitation.operation.service.weighing;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.api.WeighingReviewAttributionApi;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.IngestEventApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewPageReqVO;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewPageReqVO.Criteria;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewRespVO;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewSubmitReqVO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingDetailDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingReviewDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingDetailMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingRecordMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingReviewDetailMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingReviewMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.mybatis.spring.SqlSessionHolder;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class WeighingReviewService {
    private static final DateTimeFormatter UTC_MILLIS = new DateTimeFormatterBuilder().appendInstant(3).toFormatter();
    private static final Criteria BY_RECORD = new Criteria(null, null, null, null, null, null, 0, 1);
    private final ProjectAccessApi access;
    private final WeighingReviewAttributionApi attribution;
    private final IngestEventApi originals;
    private final WeighingRecordMapper records;
    private final WeighingDetailMapper details;
    private final WeighingReviewMapper reviews;
    private final WeighingReviewDetailMapper reviewDetails;
    private final SqlSessionTemplate sqlSessions;

    public WeighingReviewService(ProjectAccessApi access, WeighingReviewAttributionApi attribution,
                                 IngestEventApi originals, WeighingRecordMapper records, WeighingDetailMapper details,
                                 WeighingReviewMapper reviews, WeighingReviewDetailMapper reviewDetails,
                                 SqlSessionTemplate sqlSessions) {
        this.access = access;
        this.attribution = attribution;
        this.originals = originals;
        this.records = records;
        this.details = details;
        this.reviews = reviews;
        this.reviewDetails = reviewDetails;
        this.sqlSessions = sqlSessions;
    }

    private void recheckProjectUnderLock(long project) {
        var resource = TransactionSynchronizationManager.getResource(sqlSessions.getSqlSessionFactory());
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !(resource instanceof SqlSessionHolder holder) || !holder.isSynchronizedWithTransaction()) {
            throw new IllegalStateException("Review project authorization requires a transactional MyBatis session");
        }
        // Discard pre-lock reads, including the cached database clock used for membership validity.
        holder.getSqlSession().clearCache();
        access.requireProject(project);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public WeighingReviewRespVO.Page<WeighingReviewRespVO.Row> page(WeighingReviewPageReqVO filter) {
        var criteria = filter.criteria();
        var scope = scope();
        if (scope.projects().isEmpty()) return new WeighingReviewRespVO.Page<>("0", List.of());
        long count = reviews.count(scope.tenantId(), scope.projects(), criteria, null);
        var page = reviews.rows(scope.tenantId(), scope.projects(), criteria, null);
        return new WeighingReviewRespVO.Page<>(Long.toString(count), page.stream().map(WeighingReviewService::row).toList());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public WeighingReviewRespVO.Summary summary(WeighingReviewPageReqVO filter) {
        var criteria = filter.criteria();
        var scope = scope();
        var totals = scope.projects().isEmpty() ? Map.<String, Object>of()
                : reviews.summary(scope.tenantId(), scope.projects(), criteria, null);
        return new WeighingReviewRespVO.Summary(total(totals, "record_count"), total(totals, "pending_count"),
                total(totals, "confirmed_count"), total(totals, "corrected_count"), total(totals, "excluded_count"),
                total(totals, "needs_evidence_count"), total(totals, "accepted_count"),
                kg(new BigDecimal(total(totals, "effective_net_weight"))),
                total(totals, "unallocatable_accepted_count"), total(totals, "unresolved_accepted_count"));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public WeighingReviewRespVO.RecordView get(long id) {
        var scope = scope();
        var source = source(scope.tenantId(), scope.projects(), id);
        var projected = reviews.rows(source.getTenantId(), Set.of(source.getProjectId()), BY_RECORD, id).get(0);
        var current = reviews.latest(source.getTenantId(), source.getProjectId(), id);
        var bins = bins(source).stream().map(item -> new WeighingReviewRespVO.OriginDetail(
                text(item.getId()), item.getDetailNo(), item.getBinPosition(), item.getIdentificationType(),
                item.getIdentificationStatus(), item.getAttributionStatus(), text(item.getProducerId()),
                text(item.getServicePointId()), item.getProducerNameSnapshot(), item.getServicePointNameSnapshot(),
                kg(item.getGrossWeight()), kg(item.getTareWeight()), kg(item.getNetWeight()),
                WeighingReviewRules.keepAllowed(source, item), WeighingReviewRules.manualAllowed(source, item))).toList();
        return new WeighingReviewRespVO.RecordView(row(projected), bins, current == null ? null : review(current));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public WeighingReviewRespVO.Page<WeighingReviewRespVO.Review> history(long id, int pageNo, int pageSize) {
        long offset = WeighingReviewPageReqVO.offset(pageNo, pageSize);
        var scope = scope();
        var source = source(scope.tenantId(), scope.projects(), id);
        long count = reviews.historyCount(source.getTenantId(), source.getProjectId(), id);
        var headers = reviews.history(source.getTenantId(), source.getProjectId(), id, offset, pageSize);
        return new WeighingReviewRespVO.Page<>(Long.toString(count), headers.stream().map(this::review).toList());
    }

    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public WeighingReviewRespVO.Review submit(WeighingReviewSubmitReqVO input) {
        var scope = scope();
        long tenant = scope.tenantId();
        long actor = SecurityFrameworkUtils.getLoginUserId();
        long weighing = input.weighingId();
        long project = source(tenant, scope.projects(), weighing).getProjectId();
        access.lockProject(project);
        recheckProjectUnderLock(project);
        var source = source(tenant, Set.of(project), weighing);
        var bins = bins(source);
        if (input.decision().accepted()) {
            originals.findCommitted(tenant, source.getSourceEventId())
                    .filter(original -> original.projectId() == project && original.vehicleId() == source.getVehicleId())
                    .orElseThrow(() -> exception(BAD_REQUEST));
        }

        String digest = WeighingReviewRules.digest(tenant, project, actor, input);
        var previous = reviews.request(tenant, project, weighing, input.requestId());
        if (previous != null) {
            if (!Objects.equals(previous.getReviewerUserId(), actor) || !digest.equals(previous.getRequestSha256())) {
                throw exception(REPEATED_REQUESTS);
            }
            return review(previous);
        }
        var current = reviews.latest(tenant, project, weighing);
        int latest = current == null ? 0 : current.getRevision();
        if (input.expectedRevision() != latest || latest == Integer.MAX_VALUE) throw exception(LOCKED);
        var children = WeighingReviewRules.validate(source, bins, input, attribution);

        var header = new WeighingReviewDO();
        header.setTenantId(tenant);
        header.setProjectId(project);
        header.setWeighingId(weighing);
        header.setRevision(latest + 1);
        header.setRequestId(input.requestId());
        header.setRequestSha256(digest);
        header.setDecision(input.decision().name());
        header.setReviewedNetWeight(input.reviewedNetWeight());
        header.setReason(input.reason());
        header.setEvidenceRef(input.evidenceRef());
        header.setReviewerUserId(actor);
        header.setReviewedAt(reviews.databaseTime());
        if (reviews.insert(header) != 1 || header.getId() == null) throw new IllegalStateException("Review insertion failed");
        for (var child : children) {
            child.setReviewId(header.getId());
            if (reviewDetails.insert(child, Long.toString(actor)) != 1) throw new IllegalStateException("Review detail insertion failed");
        }
        return review(header);
    }

    private ProjectAccessApi.Scope scope() {
        var user = SecurityFrameworkUtils.getLoginUser();
        var tenant = TenantContextHolder.getTenantId();
        if (user == null || user.getId() == null || user.getId() <= 0 || tenant == null || tenant <= 0
                || !tenant.equals(user.getTenantId()) || TenantContextHolder.isIgnore()) throw exception(FORBIDDEN);
        return access.currentScope().filter(s -> s.tenantId() == tenant)
                .orElseGet(() -> new ProjectAccessApi.Scope(tenant, Set.of()));
    }

    private WeighingRecordDO source(long tenant, Set<Long> projects, long id) {
        if (projects.isEmpty()) throw exception(NOT_FOUND);
        var source = records.selectOne(Wrappers.<WeighingRecordDO>lambdaQuery().eq(WeighingRecordDO::getTenantId, tenant)
                .in(WeighingRecordDO::getProjectId, projects).eq(WeighingRecordDO::getId, id));
        if (source == null) throw exception(NOT_FOUND);
        return source;
    }

    private List<WeighingDetailDO> bins(WeighingRecordDO source) {
        return details.selectList(Wrappers.<WeighingDetailDO>lambdaQuery().eq(WeighingDetailDO::getTenantId, source.getTenantId())
                .eq(WeighingDetailDO::getWeighingId, source.getId()).orderByAsc(WeighingDetailDO::getDetailNo));
    }

    private WeighingReviewRespVO.Review review(WeighingReviewDO item) {
        var children = reviewDetails.details(item.getTenantId(), item.getProjectId(), item.getWeighingId(), item.getId())
                .stream().map(d -> new WeighingReviewRespVO.ReviewDetail(text(d.getWeighingDetailId()), d.getDetailNo(),
                        kg(d.getReviewedNetWeight()), d.getAttributionState(), d.getAttributionOrigin(),
                        text(d.getProducerId()), text(d.getServicePointId()), d.getProducerNameSnapshot(),
                        d.getServicePointNameSnapshot())).toList();
        return new WeighingReviewRespVO.Review(text(item.getId()), text(item.getWeighingId()), item.getRevision(), item.getRequestId(),
                item.getDecision(), kg(item.getReviewedNetWeight()), item.getReason(), item.getEvidenceRef(),
                text(item.getReviewerUserId()), utc(item.getReviewedAt()), children);
    }

    private static WeighingReviewRespVO.Row row(WeighingReviewDO.Row item) {
        var exceptions = new ArrayList<String>();
        if (item.isMeasurementProblem()) exceptions.add("MEASUREMENT");
        if (item.isTimeProblem()) exceptions.add("TIME_OR_VEHICLE");
        if (item.isAttributionProblem()) exceptions.add("ATTRIBUTION");
        if (item.isUnallocatable()) exceptions.add("UNALLOCATABLE");
        return new WeighingReviewRespVO.Row(text(item.getId()), text(item.getSourceEventId()), text(item.getProjectId()),
                text(item.getVehicleId()), utc(item.getOccurredAt()), utc(item.getSourceRecordAt()), utc(item.getReceivedAt()),
                item.getTimeQuality(), text(item.getVehicleHistoryId()), item.getProjectNameSnapshot(), item.getVehiclePlateSnapshot(),
                item.getWasteType(), item.getWeighingMode(), item.getMeasurementStatus(), kg(item.getGrossWeight()),
                kg(item.getTareWeight()), kg(item.getNetWeight()), exceptions, item.getRevision() == null ? 0 : item.getRevision(),
                item.getReviewStatus(), kg(item.getReviewedNetWeight()));
    }

    private static String total(Map<String, Object> totals, String key) {
        return totals.getOrDefault(key, "0").toString();
    }

    private static String kg(BigDecimal value) {
        return value == null ? null : value.setScale(3).toPlainString();
    }

    private static String utc(LocalDateTime value) {
        return value == null ? null : UTC_MILLIS.format(value.toInstant(ZoneOffset.UTC));
    }

    private static String text(Long id) {
        return id == null ? null : id.toString();
    }
}
