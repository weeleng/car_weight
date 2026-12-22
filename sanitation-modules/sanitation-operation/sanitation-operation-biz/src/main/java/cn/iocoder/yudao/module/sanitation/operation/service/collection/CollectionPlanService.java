package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.module.sanitation.device.api.CollectionVehicleApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.temporal.ChronoUnit;
import java.util.*;

import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionCommandSupport.*;
import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionRules.*;

@Service
@RequiredArgsConstructor
public class CollectionPlanService {
    private final CollectionPlanMapper plans;
    private final CollectionTaskMapper tasks;
    private final CollectionVehicleApi vehicles;
    private final CollectionTaskService taskService;
    private final CollectionCommandSupport commands;

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result save(CollectionPlanSaveReqVO req, boolean create) {
        check(create == (req.id() == null) && create == (req.expectedVersion() == null));
        return commands.command(req.projectId(), req.requestId(), 0, create ? "PLAN_CREATE" : "PLAN_UPDATE",
                req.reason(), true, req, () -> {
            var row = create ? new CollectionPlanDO() : lock(req.projectId(), req.id(), req.expectedVersion());
            var before = create ? null : state(row);
            if (!create) {
                reason(req.reason());
                check(row.getStatus() == DRAFT && row.getWorkDate().equals(req.workDate()));
                check(row.getPlanType() == req.type().ordinal() || children(row.getId()).isEmpty());
            }
            check(!req.workDate().isBefore(businessDay(tasks.databaseTime())));
            row.setProjectId(req.projectId());
            row.setPlanName(req.name());
            row.setPlanType(req.type().ordinal());
            row.setWorkDate(req.workDate());
            row.setRemark(req.remark());
            row.setStatus(DRAFT);
            row.setVersion(create ? 1 : row.getVersion() + 1);
            if (create) {
                plans.insert(row);
            } else {
                plans.updateById(row);
            }
            return new Change(Result.of(row.getId(), row.getVersion()), before, state(row));
        });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result transition(CollectionActionReqVO req, boolean publish) {
        long id = existing(req.id(), req.expectedVersion());
        return commands.command(req.projectId(), req.requestId(), 0, publish ? "PLAN_PUBLISH" : "PLAN_CANCEL",
                req.reason(), true, req, () -> {
            var children = children(id);
            var snapshots = lockVehicles(req.projectId(), children, publish);
            var plan = lock(req.projectId(), id, req.expectedVersion());
            var before = new ArrayList<Object>();
            var after = new ArrayList<Object>();
            before.add(state(plan));
            check(plan.getStatus() != PLAN_CANCELLED);
            if (publish) {
                check(plan.getStatus() == DRAFT && !children.isEmpty());
            } else {
                reason(req.reason());
            }
            for (var row : lockChildren(req.projectId(), children)) {
                if (publish) {
                    var snapshot = snapshots.get(row.getVehicleId());
                    check(row.getStatus() == WAITING && row.getPlannedVehicleHistoryId() == snapshot.historyId());
                    window(plan.getWorkDate(), row.getPlannedStart(), row.getPlannedEnd(), snapshot.databaseTime());
                    taskService.verifyActivePoints(row);
                } else {
                    check(row.getStatus() != RUNNING);
                    if (row.getStatus() == WAITING) {
                        before.add(CollectionTaskService.state(row, List.of()));
                        row.setStatus(CANCELLED);
                        taskService.bump(row);
                        after.add(CollectionTaskService.state(row, List.of()));
                    }
                }
            }
            plan.setStatus(publish ? PUBLISHED : PLAN_CANCELLED);
            plan.setVersion(plan.getVersion() + 1);
            plans.updateById(plan);
            after.add(state(plan));
            return new Change(Result.of(id, plan.getVersion()), before, after);
        });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result copy(CollectionActionReqVO req) {
        long id = existing(req.id(), req.expectedVersion());
        return commands.command(req.projectId(), req.requestId(), 0, "PLAN_COPY", req.reason(), true, req, () -> {
            var children = children(id);
            check(children.size() <= 100);
            var snapshots = lockVehicles(req.projectId(), children, true);
            var source = lock(req.projectId(), id, req.expectedVersion());
            var date = req.workDate() == null ? source.getWorkDate() : req.workDate();
            check(!date.isBefore(businessDay(tasks.databaseTime())));
            long days = ChronoUnit.DAYS.between(source.getWorkDate(), date);
            var plan = new CollectionPlanDO();
            plan.setProjectId(source.getProjectId());
            plan.setPlanName(source.getPlanName());
            plan.setPlanType(source.getPlanType());
            plan.setWorkDate(date);
            plan.setStatus(DRAFT);
            plan.setVersion(1);
            plans.insert(plan);
            int pointCount = 0;
            var generated = new ArrayList<Object>();
            for (var row : lockChildren(req.projectId(), children)) {
                var selected = taskService.listPoints(row.getId(), false);
                pointCount += selected.size();
                check(selected.size() <= 100 && pointCount <= 1000);
                var copy = new CollectionTaskDO();
                var snapshot = snapshots.get(row.getVehicleId());
                copy.setProjectId(plan.getProjectId());
                copy.setPlanId(plan.getId());
                copy.setTaskName(row.getTaskName());
                copy.setTaskType(row.getTaskType());
                copy.setVehicleId(row.getVehicleId());
                copy.setPlannedVehicleHistoryId(snapshot.historyId());
                copy.setPlannedPlateSnapshot(snapshot.plateNumber());
                copy.setPlannedWasteType(snapshot.wasteType());
                copy.setWorkDate(date);
                copy.setPlannedStart(row.getPlannedStart().plusDays(days));
                copy.setPlannedEnd(row.getPlannedEnd().plusDays(days));
                window(date, copy.getPlannedStart(), copy.getPlannedEnd(), snapshot.databaseTime());
                taskService.verifyOverlap(copy.getVehicleId(), null, copy.getPlannedStart(), copy.getPlannedEnd());
                copy.setVersion(1);
                copy.setStatus(WAITING);
                tasks.insert(copy);
                var newPoints = taskService.savePoints(copy, selected.stream()
                        .map(p -> new CollectionTaskSaveReqVO.Point(p.getProducerId(), p.getServicePointId(),
                                p.getSequenceNo())).toList(), List.of());
                generated.add(List.of(row.getId(), row.getVersion(), copy.getId(),
                        newPoints.stream().map(CollectionTaskPointDO::getId).toList()));
            }
            return new Change(Result.of(plan.getId(), 1), state(source),
                    Map.of("plan", state(plan), "copies", generated));
        });
    }

    private List<CollectionTaskDO> lockChildren(long project, List<CollectionTaskDO> children) {
        return children.stream().map(child -> taskService.lock(project, child.getId(), child.getVersion())).toList();
    }

    private List<CollectionTaskDO> children(long id) {
        return tasks.selectList(Wrappers.<CollectionTaskDO>lambdaQuery()
                .eq(CollectionTaskDO::getPlanId, id).orderByAsc(CollectionTaskDO::getId));
    }

    private Map<Long, CollectionVehicleApi.Snapshot> lockVehicles(long project, List<CollectionTaskDO> children,
                                                                 boolean current) {
        var snapshots = new HashMap<Long, CollectionVehicleApi.Snapshot>();
        for (long vehicle : children.stream().map(CollectionTaskDO::getVehicleId).distinct().sorted().toList()) {
            if (current) {
                snapshots.put(vehicle, vehicles.lockCurrent(project, vehicle));
            } else {
                vehicles.lockAssignedTaskVehicle(project, vehicle);
            }
        }
        return snapshots;
    }

    private CollectionPlanDO lock(long project, long id, int version) {
        var row = plans.lock(project, id);
        check(row != null && row.getVersion() == version);
        return row;
    }

    static Object state(CollectionPlanDO row) {
        return Arrays.asList(row.getId(), row.getProjectId(), row.getVersion(), row.getStatus(), row.getPlanName(),
                row.getPlanType(), row.getWorkDate(), row.getRemark());
    }
}
