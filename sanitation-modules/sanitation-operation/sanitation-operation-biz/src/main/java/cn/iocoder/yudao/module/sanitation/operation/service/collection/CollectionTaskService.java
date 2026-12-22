package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.module.sanitation.base.api.CollectionPointApi;
import cn.iocoder.yudao.module.sanitation.device.api.CollectionVehicleApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionRules.*;
import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionCommandSupport.*;

@Service
@RequiredArgsConstructor
public class CollectionTaskService {
    private final CollectionTaskMapper tasks;
    private final CollectionPlanMapper plans;
    private final CollectionTaskPointMapper points;
    private final CollectionVehicleApi vehicles;
    private final CollectionPointApi pointCatalog;
    private final CollectionCommandSupport commands;

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result save(CollectionTaskSaveReqVO req, boolean create) {
        check(create == (req.id() == null) && create == (req.expectedVersion() == null));
        return commands.command(req.projectId(), req.requestId(), 1, create ? "TASK_CREATE" : "TASK_UPDATE",
                req.reason(), true, req, () -> {
            var old = create ? null : read(req.projectId(), req.id());
            var snapshots = new HashMap<Long, CollectionVehicleApi.Snapshot>();
            var ids = new TreeSet<Long>();
            ids.add(req.vehicleId());
            if (!create) {
                reason(req.reason());
                ids.add(old.getVehicleId());
            }
            for (long vehicle : ids) {
                if (vehicle == req.vehicleId()) {
                    snapshots.put(vehicle, vehicles.lockCurrent(req.projectId(), vehicle));
                } else {
                    vehicles.lockAssignedTaskVehicle(req.projectId(), vehicle);
                }
            }
            var plan = req.planId() == null ? null : plans.lock(req.projectId(), req.planId());
            check(req.planId() == null ? req.type() != Kind.REGULAR
                    : plan != null && plan.getStatus() == DRAFT && plan.getWorkDate().equals(req.workDate()));
            var row = create ? new CollectionTaskDO() : lock(req.projectId(), req.id(), req.expectedVersion());
            var previousPoints = create ? List.<CollectionTaskPointDO>of() : listPoints(row.getId(), true);
            var before = create ? null : state(row, previousPoints);
            if (!create) {
                check(row.getStatus() == WAITING && Objects.equals(row.getPlanId(), req.planId())
                        && row.getWorkDate().equals(req.workDate()) && row.getTaskType() == req.type().ordinal());
            }
            if (create && plan != null) {
                check(tasks.selectCount(Wrappers.<CollectionTaskDO>lambdaQuery()
                        .eq(CollectionTaskDO::getPlanId, plan.getId())) < 100);
            }
            var snapshot = snapshots.get(req.vehicleId());
            var start = utc(req.plannedStart());
            var end = utc(req.plannedEnd());
            window(req.workDate(), start, end, snapshot.databaseTime());
            verifyOverlap(req.vehicleId(), row.getId(), start, end);
            row.setProjectId(req.projectId());
            row.setPlanId(req.planId());
            row.setTaskName(req.name());
            row.setTaskType(req.type().ordinal());
            row.setVehicleId(req.vehicleId());
            row.setPlannedVehicleHistoryId(snapshot.historyId());
            row.setPlannedPlateSnapshot(snapshot.plateNumber());
            row.setPlannedWasteType(snapshot.wasteType());
            row.setWorkDate(req.workDate());
            row.setPlannedStart(start);
            row.setPlannedEnd(end);
            row.setRemark(req.remark());
            row.setStatus(WAITING);
            row.setVersion(create ? 1 : row.getVersion() + 1);
            if (create) {
                tasks.insert(row);
            } else {
                tasks.updateById(row);
            }
            var afterPoints = savePoints(row, req.points(), previousPoints);
            return new Change(Result.of(row.getId(), row.getVersion()), before, state(row, afterPoints));
        });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result transition(CollectionActionReqVO req, int next) {
        long id = existing(req.id(), req.expectedVersion());
        return commands.command(req.projectId(), req.requestId(), 1, "TASK_STATE_" + next,
                req.reason(), next == CANCELLED, req, () -> {
            var initial = read(req.projectId(), id);
            CollectionVehicleApi.Snapshot start = null;
            if (next == RUNNING) {
                start = vehicles.lockCurrent(req.projectId(), initial.getVehicleId());
            } else {
                vehicles.lockAssignedTaskVehicle(req.projectId(), initial.getVehicleId());
            }
            var plan = initial.getPlanId() == null ? null : plans.lock(req.projectId(), initial.getPlanId());
            var row = lock(req.projectId(), id, req.expectedVersion());
            var before = state(row, List.of());
            var now = tasks.databaseTime();
            if (next == RUNNING) {
                check(row.getStatus() == WAITING && (plan == null || plan.getStatus() == PUBLISHED));
                check(row.getPlannedVehicleHistoryId() == start.historyId());
                check(tasks.selectCount(Wrappers.<CollectionTaskDO>lambdaQuery()
                        .eq(CollectionTaskDO::getVehicleId, row.getVehicleId())
                        .eq(CollectionTaskDO::getStatus, RUNNING)) == 0);
                verifyActivePoints(row);
                row.setActualStart(now);
                row.setStartVehicleHistoryId(start.historyId());
                row.setStartPlateSnapshot(start.plateNumber());
                row.setStartWasteType(start.wasteType());
            } else {
                check(row.getStatus() == RUNNING || next == CANCELLED && row.getStatus() == WAITING);
                if (next == CANCELLED) {
                    reason(req.reason());
                } else {
                    check(listPoints(id, false).stream().noneMatch(p -> p.getResultStatus() == 0));
                }
                if (row.getActualStart() != null) {
                    check(now.isAfter(row.getActualStart()));
                    row.setActualEnd(now);
                }
            }
            row.setStatus(next);
            bump(row);
            return new Change(Result.of(id, row.getVersion()), before, state(row, List.of()));
        });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result result(CollectionPointResultReqVO req) {
        long id = existing(req.id(), req.expectedVersion());
        return commands.command(req.projectId(), req.requestId(), 1, "POINT_RESULT", req.reason(), false, req, () -> {
            var initial = read(req.projectId(), id);
            var current = vehicles.lockCurrent(req.projectId(), initial.getVehicleId());
            var task = lock(req.projectId(), id, req.expectedVersion());
            check(task.getStatus() == RUNNING && req.result() != PointResult.PENDING
                    && Objects.equals(task.getStartWasteType(), current.wasteType()));
            if (req.result() != PointResult.COLLECTED) {
                reason(req.reason());
            }
            var point = points.selectOne(Wrappers.<CollectionTaskPointDO>lambdaQuery()
                    .eq(CollectionTaskPointDO::getTaskId, id).eq(CollectionTaskPointDO::getId, req.pointId())
                    .eq(CollectionTaskPointDO::getActive, 1).last("FOR UPDATE"));
            check(point != null);
            var before = state(task, List.of(point));
            point.setResultStatus(req.result().ordinal());
            point.setResultReason(req.reason());
            point.setResultAt(tasks.databaseTime());
            points.updateById(point);
            bump(task);
            return new Change(Result.of(id, task.getVersion()), before, state(task, List.of(point)));
        });
    }

    CollectionTaskDO read(long project, long id) {
        var task = tasks.selectOne(Wrappers.<CollectionTaskDO>lambdaQuery()
                .eq(CollectionTaskDO::getProjectId, project).eq(CollectionTaskDO::getId, id));
        check(task != null);
        return task;
    }

    CollectionTaskDO lock(long project, long id, int version) {
        var task = tasks.lock(project, id);
        check(task != null && task.getVersion() == version);
        return task;
    }

    void bump(CollectionTaskDO row) {
        row.setVersion(row.getVersion() + 1);
        tasks.updateById(row);
    }

    void verifyOverlap(long vehicle, Long except, LocalDateTime start, LocalDateTime end) {
        check(tasks.selectCount(Wrappers.<CollectionTaskDO>lambdaQuery()
                .eq(CollectionTaskDO::getVehicleId, vehicle).ne(CollectionTaskDO::getStatus, CANCELLED)
                .ne(except != null, CollectionTaskDO::getId, except)
                .lt(CollectionTaskDO::getPlannedStart, end).gt(CollectionTaskDO::getPlannedEnd, start)) == 0);
    }

    List<CollectionTaskPointDO> listPoints(long task, boolean locked) {
        return points.selectList(Wrappers.<CollectionTaskPointDO>lambdaQuery()
                .eq(CollectionTaskPointDO::getTaskId, task).eq(!locked, CollectionTaskPointDO::getActive, 1)
                .orderByAsc(!locked, CollectionTaskPointDO::getSequenceNo)
                .orderByAsc(CollectionTaskPointDO::getId).last(locked ? "FOR UPDATE" : ""));
    }

    void verifyActivePoints(CollectionTaskDO task) {
        for (var point : listPoints(task.getId(), false)) {
            pointCatalog.requireActive(task.getProjectId(), point.getProducerId(), point.getServicePointId());
        }
    }

    List<CollectionTaskPointDO> savePoints(CollectionTaskDO task, List<CollectionTaskSaveReqVO.Point> inputs,
                                           List<CollectionTaskPointDO> old) {
        distinctPoints(inputs);
        var stored = new HashMap<String, CollectionTaskPointDO>();
        old.forEach(point -> stored.put(point.getPointKey(), point));
        var changed = new ArrayList<CollectionTaskPointDO>();
        for (var input : inputs) {
            var key = pointKey(input.producerId(), input.servicePointId());
            var snapshot = pointCatalog.requireActive(task.getProjectId(), input.producerId(), input.servicePointId());
            var point = stored.remove(key);
            if (point == null) {
                point = new CollectionTaskPointDO();
                point.setTaskId(task.getId());
                point.setProjectId(task.getProjectId());
                point.setPointKey(key);
                point.setProducerId(input.producerId());
                point.setServicePointId(input.servicePointId());
                point.setProducerNameSnapshot(snapshot.producerName());
                point.setServicePointNameSnapshot(snapshot.pointName());
                point.setActive(1);
                point.setSequenceNo(input.sequenceNo());
                point.setResultStatus(0);
                points.insert(point);
                changed.add(point);
            } else if (point.getActive() != 1 || !point.getSequenceNo().equals(input.sequenceNo())) {
                point.setActive(1);
                point.setSequenceNo(input.sequenceNo());
                points.updateById(point);
                changed.add(point);
            }
        }
        for (var point : old) {
            if (stored.containsKey(point.getPointKey()) && point.getActive() == 1) {
                point.setActive(0);
                points.updateById(point);
                changed.add(point);
            }
        }
        return changed;
    }

    static Object state(CollectionTaskDO row, List<CollectionTaskPointDO> points) {
        return Map.of("task", Arrays.asList(row.getId(), row.getVersion(), row.getStatus(), row.getProjectId(),
                        row.getTaskName(), row.getTaskType(), row.getPlanId(), row.getVehicleId(), row.getWorkDate(),
                        row.getPlannedStart(), row.getPlannedEnd(), row.getPlannedVehicleHistoryId(),
                        row.getPlannedPlateSnapshot(), row.getPlannedWasteType(), row.getActualStart(), row.getActualEnd(),
                        row.getStartVehicleHistoryId(), row.getStartPlateSnapshot(), row.getStartWasteType(), row.getRemark()),
                "points", points.stream().map(p -> Arrays.asList(p.getId(), p.getPointKey(), p.getProducerId(),
                        p.getServicePointId(), p.getProducerNameSnapshot(), p.getServicePointNameSnapshot(),
                        p.getSequenceNo(), p.getActive(), p.getResultStatus(), p.getResultReason(), p.getResultAt())).toList());
    }
}
