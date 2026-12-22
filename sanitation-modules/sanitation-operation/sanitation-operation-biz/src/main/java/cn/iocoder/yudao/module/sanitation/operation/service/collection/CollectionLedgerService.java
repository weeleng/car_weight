package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingRecordMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionRules.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class CollectionLedgerService {
    private final ProjectAccessApi access;
    private final CollectionPlanMapper plans;
    private final CollectionTaskMapper tasks;
    private final CollectionTaskLogMapper logs;
    private final CollectionTaskPointMapper points;
    private final CollectionLedgerMapper ledger;
    private final CollectionTaskService taskService;
    private final CollectionAssociationService association;
    private final WeighingRecordMapper records;
    private final CollectionTaskWeighingMapper links;

    public PageResult<CollectionPlanRespVO> plans(CollectionPageReqVO req) {
        var scope = scope(req);
        if (scope.isEmpty()) {
            return new PageResult<>(0L);
        }
        check(req.getStatus() == null || req.getStatus() <= PLAN_CANCELLED);
        var page = plans.selectPage(new Page<>(req.getPageNo(), req.getPageSize()),
                Wrappers.<CollectionPlanDO>lambdaQuery().in(CollectionPlanDO::getProjectId, scope)
                        .between(CollectionPlanDO::getWorkDate, req.getWorkDateFrom(), req.getWorkDateTo())
                        .eq(req.getStatus() != null, CollectionPlanDO::getStatus, req.getStatus())
                        .orderByDesc(CollectionPlanDO::getWorkDate, CollectionPlanDO::getId));
        return new PageResult<>(page.getRecords().stream().map(this::planView).toList(), page.getTotal());
    }

    public CollectionPlanRespVO plan(long id) {
        var plan = plans.selectById(id);
        if (plan == null) {
            throw exception(FORBIDDEN);
        }
        access.requireProject(plan.getProjectId());
        return planView(plan);
    }

    private CollectionPlanRespVO planView(CollectionPlanDO row) {
        var children = tasks.selectList(Wrappers.<CollectionTaskDO>lambdaQuery()
                .select(CollectionTaskDO::getStatus).eq(CollectionTaskDO::getPlanId, row.getId()));
        long finished = children.stream().filter(t -> t.getStatus() == FINISHED).count();
        long cancelled = children.stream().filter(t -> t.getStatus() == CANCELLED).count();
        return new CollectionPlanRespVO(s(row.getId()), "P-" + row.getId(), s(row.getProjectId()),
                row.getPlanName(), row.getWorkDate(), row.getPlanType(), row.getStatus(), row.getVersion(),
                row.getRemark(), finished, children.size() - cancelled, cancelled);
    }

    public PageResult<CollectionTaskRespVO> tasks(CollectionPageReqVO req) {
        var scope = scope(req);
        if (scope.isEmpty()) {
            return new PageResult<>(0L);
        }
        var page = tasks.selectPage(new Page<>(req.getPageNo(), req.getPageSize()),
                Wrappers.<CollectionTaskDO>lambdaQuery().in(CollectionTaskDO::getProjectId, scope)
                        .between(CollectionTaskDO::getWorkDate, req.getWorkDateFrom(), req.getWorkDateTo())
                        .eq(req.getStatus() != null, CollectionTaskDO::getStatus, req.getStatus())
                        .eq(req.getVehicleId() != null, CollectionTaskDO::getVehicleId, req.getVehicleId())
                        .and(req.getWasteType() != null, q -> q.eq(CollectionTaskDO::getStartWasteType, req.getWasteType())
                                .or(w -> w.isNull(CollectionTaskDO::getStartWasteType)
                                        .eq(CollectionTaskDO::getPlannedWasteType, req.getWasteType())))
                        .orderByDesc(CollectionTaskDO::getWorkDate, CollectionTaskDO::getId));
        return new PageResult<>(page.getRecords().stream().map(CollectionLedgerService::taskView).toList(), page.getTotal());
    }

    public CollectionLedgerRespVO detail(long id, int pageNo, int pageSize, boolean includeWeighing) {
        var row = authorizedTask(id);
        var selected = points.selectPage(new Page<>(pageNo, pageSize), Wrappers.<CollectionTaskPointDO>lambdaQuery()
                .eq(CollectionTaskPointDO::getTaskId, id).eq(CollectionTaskPointDO::getActive, 1)
                .orderByAsc(CollectionTaskPointDO::getSequenceNo, CollectionTaskPointDO::getId));
        var pointPage = new PageResult<>(selected.getRecords().stream().map(CollectionLedgerService::pointView).toList(),
                selected.getTotal());
        if (!includeWeighing) {
            return new CollectionLedgerRespVO(taskView(row), pointPage, null, null);
        }
        var totals = ledger.totals(access.requireTenant(), row.getProjectId(), id);
        return new CollectionLedgerRespVO(taskView(row), pointPage, linked(row, pageNo, pageSize, totals.records()),
                new CollectionLedgerRespVO.Totals(totals.records(), totals.effectiveRecords(), totals.qualityCount(),
                        totals.effectiveKg() == null ? null : totals.effectiveKg().toPlainString()));
    }

    public PageResult<CollectionLedgerRespVO.Weighing> linked(long id, int pageNo, int pageSize) {
        var task = authorizedTask(id);
        long count = ledger.totals(access.requireTenant(), task.getProjectId(), id).records();
        return linked(task, pageNo, pageSize, count);
    }

    private PageResult<CollectionLedgerRespVO.Weighing> linked(CollectionTaskDO row, int pageNo, int pageSize, long count) {
        var values = ledger.rows(access.requireTenant(), row.getProjectId(), row.getId(), pageSize, offset(pageNo, pageSize))
                .stream().map(item -> new CollectionLedgerRespVO.Weighing(s(item.id()), time(item.occurredAt()), item.review(),
                        item.kg() == null ? null : item.kg().toPlainString(), false)).toList();
        return new PageResult<>(values, count);
    }

    public PageResult<CollectionLedgerRespVO.Weighing> candidates(long id, CollectionPageReqVO req) {
        dates(req.getWorkDateFrom(), req.getWorkDateTo());
        var task = authorizedTask(id);
        long tenant = access.requireTenant();
        check(req.getProjectId() == null || req.getProjectId().equals(task.getProjectId()));
        var now = tasks.databaseTime();
        if (task.getActualStart() == null) {
            return new PageResult<>(0L);
        }
        var end = task.getActualEnd() == null ? now : task.getActualEnd();
        var from = req.getWorkDateFrom().atStartOfDay(BUSINESS_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        var to = req.getWorkDateTo().plusDays(1).atStartOfDay(BUSINESS_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        var lower = from.isAfter(task.getActualStart()) ? from : task.getActualStart();
        var upper = to.isBefore(end) ? to : end;
        if (!lower.isBefore(upper)) {
            return new PageResult<>(0L);
        }
        var other = tasks.selectList(Wrappers.<CollectionTaskDO>lambdaQuery()
                .eq(CollectionTaskDO::getProjectId, task.getProjectId()).eq(CollectionTaskDO::getVehicleId, task.getVehicleId())
                .lt(CollectionTaskDO::getActualStart, upper)
                .and(q -> q.isNull(CollectionTaskDO::getActualEnd).or().gt(CollectionTaskDO::getActualEnd, lower)));
        var result = new ArrayList<CollectionLedgerRespVO.Weighing>();
        long skipped = offset(req.getPageNo(), req.getPageSize());
        long count = 0;
        // Stable batches in this request's consistent snapshot, retaining only the requested page.
        for (int pageNo = 1; ; pageNo++) {
            var batch = records.selectPage(new Page<>(pageNo, 100, false), Wrappers.<WeighingRecordDO>lambdaQuery()
                    .eq(WeighingRecordDO::getProjectId, task.getProjectId())
                    .eq(WeighingRecordDO::getVehicleId, task.getVehicleId())
                    .eq(WeighingRecordDO::getWasteType, task.getStartWasteType())
                    .eq(WeighingRecordDO::getTimeQuality, "VERIFIED_DEVICE_TIME")
                    .ge(WeighingRecordDO::getOccurredAt, lower).lt(WeighingRecordDO::getOccurredAt, upper)
                    .orderByAsc(WeighingRecordDO::getOccurredAt, WeighingRecordDO::getId)).getRecords();
            if (batch.isEmpty()) {
                break;
            }
            var active = links.selectList(Wrappers.<CollectionTaskWeighingDO>lambdaQuery()
                    .eq(CollectionTaskWeighingDO::getProjectId, task.getProjectId())
                    .eq(CollectionTaskWeighingDO::getStatus, 1)
                    .in(CollectionTaskWeighingDO::getWeighingId, batch.stream().map(WeighingRecordDO::getId).toList()))
                    .stream().map(CollectionTaskWeighingDO::getWeighingId).collect(java.util.stream.Collectors.toSet());
            for (var row : batch) {
                if (active.contains(row.getId()) || !association.eligible(tenant, task, row, now)) {
                    continue;
                }
                if (count++ >= skipped && result.size() < req.getPageSize()) {
                    boolean unique = other.stream().filter(t -> CollectionAssociationService.windowMatch(t, row, now)).count() == 1;
                    result.add(new CollectionLedgerRespVO.Weighing(s(row.getId()), time(row.getOccurredAt()), null, null, unique));
                }
            }
            if (batch.size() < 100) {
                break;
            }
        }
        return new PageResult<>(result, count);
    }

    public PageResult<Map<String, Object>> logs(long id, boolean plan, int pageNo, int pageSize, boolean weighing) {
        long project = plan ? Long.parseLong(plan(id).projectId()) : authorizedTask(id).getProjectId();
        var page = logs.selectPage(new Page<>(pageNo, pageSize), Wrappers.<CollectionTaskLogDO>lambdaQuery()
                .eq(CollectionTaskLogDO::getProjectId, project).eq(CollectionTaskLogDO::getTargetId, id)
                .eq(CollectionTaskLogDO::getTargetType, plan ? 0 : 1)
                .notLikeRight(!weighing, CollectionTaskLogDO::getActionCode, "WEIGHING_")
                .orderByDesc(CollectionTaskLogDO::getId));
        return new PageResult<>(page.getRecords().stream().map(row -> {
            Map<String, Object> model = new LinkedHashMap<>();
            model.put("id", s(row.getId()));
            model.put("actorId", s(row.getActorUserId()));
            model.put("action", row.getActionCode());
            model.put("actedAt", time(row.getActedAt()));
            model.put("reason", row.getReason());
            model.put("before", row.getBeforeData());
            model.put("after", row.getAfterData());
            return model;
        }).toList(), page.getTotal());
    }

    private CollectionTaskDO authorizedTask(long id) {
        var row = tasks.selectById(id);
        if (row == null) {
            throw exception(FORBIDDEN);
        }
        access.requireProject(row.getProjectId());
        return row;
    }

    private Set<Long> scope(CollectionPageReqVO req) {
        dates(req.getWorkDateFrom(), req.getWorkDateTo());
        var scope = access.currentScope().orElseThrow();
        if (req.getProjectId() == null) {
            return scope.projects();
        }
        access.requireProject(req.getProjectId());
        return Set.of(req.getProjectId());
    }

    private static long offset(int pageNo, int pageSize) {
        check(pageNo >= 1 && pageSize >= 1 && pageSize <= 100);
        return (long) (pageNo - 1) * pageSize;
    }

    private static String s(Long id) {
        return id == null ? null : id.toString();
    }

    private static OffsetDateTime time(LocalDateTime utc) {
        return utc == null ? null : utc.atOffset(ZoneOffset.UTC);
    }

    private static CollectionTaskRespVO taskView(CollectionTaskDO row) {
        return new CollectionTaskRespVO(s(row.getId()), "T-" + row.getId(), s(row.getProjectId()), s(row.getPlanId()),
                s(row.getVehicleId()), row.getTaskName(), row.getTaskType(), row.getStatus(), row.getVersion(),
                row.getWorkDate(), time(row.getPlannedStart()), time(row.getPlannedEnd()), time(row.getActualStart()),
                time(row.getActualEnd()), row.getStartPlateSnapshot() == null ? row.getPlannedPlateSnapshot() : row.getStartPlateSnapshot(),
                row.getStartWasteType() == null ? row.getPlannedWasteType() : row.getStartWasteType(), row.getRemark());
    }

    private static CollectionLedgerRespVO.Point pointView(CollectionTaskPointDO row) {
        return new CollectionLedgerRespVO.Point(s(row.getId()), s(row.getProducerId()), s(row.getServicePointId()),
                row.getProducerNameSnapshot(), row.getServicePointNameSnapshot(), row.getSequenceNo(),
                row.getResultStatus(), row.getResultReason(), time(row.getResultAt()));
    }
}
