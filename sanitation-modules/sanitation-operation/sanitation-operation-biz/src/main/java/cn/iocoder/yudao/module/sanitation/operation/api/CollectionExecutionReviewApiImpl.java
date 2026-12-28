package cn.iocoder.yudao.module.sanitation.operation.api;

import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionGenerationDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionRoutePointDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionRouteVersionDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionScheduleVersionDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionTaskDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionTaskPointDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionGenerationMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionRoutePointMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionRouteVersionMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionScheduleVersionMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionTaskMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionTaskPointMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY, readOnly = true,
        isolation = Isolation.REPEATABLE_READ)
public class CollectionExecutionReviewApiImpl implements CollectionExecutionReviewApi {
    private static final String Q = "sanitation:geofence:query";
    private static final String V = "sanitation:geofence:verify";
    private static final String T = "sanitation:track:query";
    private static final String C = "sanitation:collection:query";
    private static final String R = "sanitation:collection:route-query";
    private static final String S = "sanitation:collection:schedule-query";
    private static final String G = "sanitation:collection:generation-query";
    private static final String AVAILABLE = "AVAILABLE";
    private static final String NO_GENERATION_SOURCE = "NO_GENERATION_SOURCE";
    private static final String NOT_AUTHORIZED = "NOT_AUTHORIZED";

    private final ProjectAccessApi access;
    private final SecurityFrameworkService security;
    private final CollectionTaskMapper tasks;
    private final CollectionTaskPointMapper taskPoints;
    private final CollectionGenerationMapper generations;
    private final CollectionScheduleVersionMapper scheduleVersions;
    private final CollectionRouteVersionMapper routeVersions;
    private final CollectionRoutePointMapper routePoints;

    @Override
    public TaskContext read(long projectId, long taskId, long vehicleId, int taskVersion) {
        requireReadOnlyRepeatableRead();
        Long actor = SecurityFrameworkUtils.getLoginUserId();
        if (actor == null || actor <= 0) throw exception(FORBIDDEN);
        long tenant = access.requireTenant();
        access.requireProject(projectId);
        requirePermissions(Q, V, T, C);
        if (taskId <= 0 || vehicleId <= 0 || taskVersion < 1) throw exception(BAD_REQUEST);

        CollectionTaskDO task = tasks.selectOne(Wrappers.<CollectionTaskDO>lambdaQuery()
                .eq(CollectionTaskDO::getTenantId, tenant)
                .eq(CollectionTaskDO::getProjectId, projectId)
                .eq(CollectionTaskDO::getId, taskId));
        if (task == null) throw exception(FORBIDDEN);
        if (!Long.valueOf(vehicleId).equals(task.getVehicleId())
                || !Integer.valueOf(taskVersion).equals(task.getVersion())) {
            throw exception(BAD_REQUEST);
        }
        validateTask(task, projectId, taskId, vehicleId, taskVersion);

        List<TaskPoint> current = currentPoints(tenant, projectId, taskId);
        Origin origin = allSourcePermissions()
                ? origin(tenant, projectId, task) : new Origin(NOT_AUTHORIZED, null, null, null);
        return new TaskContext(taskId, taskVersion, projectId, vehicleId,
                task.getPlanId() == null ? null : Long.toString(task.getPlanId()),
                task.getTaskName(), task.getStatus(), task.getWorkDate(), task.getPlannedStart(),
                task.getPlannedEnd(), task.getActualStart(), task.getActualEnd(), current, origin);
    }

    private List<TaskPoint> currentPoints(long tenant, long project, long taskId) {
        List<CollectionTaskPointDO> rows = taskPoints.selectList(Wrappers.<CollectionTaskPointDO>lambdaQuery()
                .eq(CollectionTaskPointDO::getTenantId, tenant)
                .eq(CollectionTaskPointDO::getProjectId, project)
                .eq(CollectionTaskPointDO::getTaskId, taskId)
                .eq(CollectionTaskPointDO::getActive, 1)
                .orderByAsc(CollectionTaskPointDO::getSequenceNo)
                .orderByAsc(CollectionTaskPointDO::getId)
                .last("LIMIT 101"));
        if (rows.size() > 100) throw integrity();
        List<TaskPoint> result = new ArrayList<>(rows.size());
        for (CollectionTaskPointDO point : rows) {
            if (!Long.valueOf(project).equals(point.getProjectId())
                    || !Long.valueOf(taskId).equals(point.getTaskId())
                    || point.getId() == null || point.getId() <= 0
                    || point.getProducerId() == null || point.getProducerId() <= 0
                    || point.getServicePointId() != null && point.getServicePointId() <= 0
                    || point.getSequenceNo() == null || point.getSequenceNo() < 1
                    || point.getSequenceNo() > 100
                    || point.getResultStatus() == null || point.getResultStatus() < 0
                    || point.getResultStatus() > 4) throw integrity();
            result.add(new TaskPoint(point.getId(), point.getProducerId(), point.getServicePointId(),
                    point.getProducerNameSnapshot(), point.getServicePointNameSnapshot(),
                    point.getSequenceNo(), point.getResultStatus(), point.getResultAt()));
        }
        return List.copyOf(result);
    }

    private Origin origin(long tenant, long project, CollectionTaskDO task) {
        CollectionGenerationDO generation = generations.selectByTask(tenant, project, task.getId());
        if (generation == null) return new Origin(NO_GENERATION_SOURCE, null, null, null);
        if (!Long.valueOf(project).equals(generation.getProjectId())
                || !Long.valueOf(task.getId()).equals(generation.getTaskId())
                || generation.getPlanId() == null || generation.getPlanId() <= 0
                || task.getPlanId() == null || !task.getPlanId().equals(generation.getPlanId())
                || generation.getScheduleId() == null || generation.getScheduleId() <= 0
                || generation.getScheduleVersionId() == null || generation.getScheduleVersionId() <= 0
                || generation.getRouteId() == null || generation.getRouteId() <= 0
                || generation.getRouteVersionId() == null || generation.getRouteVersionId() <= 0
                || generation.getGeneratedAt() == null
                || !task.getWorkDate().equals(generation.getWorkDate())) throw integrity();

        CollectionScheduleVersionDO schedule = scheduleVersions.selectByVersionId(
                tenant, project, generation.getScheduleId(), generation.getScheduleVersionId());
        CollectionRouteVersionDO route = routeVersions.selectByVersionId(
                tenant, project, generation.getRouteId(), generation.getRouteVersionId());
        if (schedule == null || route == null
                || !Long.valueOf(project).equals(schedule.getProjectId())
                || !generation.getScheduleId().equals(schedule.getScheduleId())
                || !generation.getScheduleVersionId().equals(schedule.getId())
                || !generation.getRouteId().equals(schedule.getRouteId())
                || !generation.getRouteVersionId().equals(schedule.getRouteVersionId())
                || schedule.getVersion() == null || schedule.getVersion() < 1
                || schedule.getScheduleName() == null || schedule.getScheduleName().isBlank()
                || !Long.valueOf(project).equals(route.getProjectId())
                || !generation.getRouteId().equals(route.getRouteId())
                || !generation.getRouteVersionId().equals(route.getId())
                || route.getVersion() == null || route.getVersion() < 1
                || route.getRouteName() == null || route.getRouteName().isBlank()) throw integrity();

        List<CollectionRoutePointDO> routeRows = routePoints.selectList(
                Wrappers.<CollectionRoutePointDO>lambdaQuery()
                        .eq(CollectionRoutePointDO::getTenantId, tenant)
                        .eq(CollectionRoutePointDO::getProjectId, project)
                        .eq(CollectionRoutePointDO::getRouteId, generation.getRouteId())
                        .eq(CollectionRoutePointDO::getRouteVersionId, generation.getRouteVersionId())
                        .orderByAsc(CollectionRoutePointDO::getSequenceNo)
                        .orderByAsc(CollectionRoutePointDO::getId)
                        .last("LIMIT 101"));
        if (routeRows.size() > 100) throw integrity();
        List<RoutePoint> points = new ArrayList<>(routeRows.size());
        for (CollectionRoutePointDO point : routeRows) {
            if (!Long.valueOf(project).equals(point.getProjectId())
                    || !generation.getRouteId().equals(point.getRouteId())
                    || !generation.getRouteVersionId().equals(point.getRouteVersionId())
                    || point.getProducerId() == null || point.getProducerId() <= 0
                    || point.getServicePointId() != null && point.getServicePointId() <= 0
                    || point.getSequenceNo() == null || point.getSequenceNo() < 1
                    || point.getSequenceNo() > 100) throw integrity();
            points.add(new RoutePoint(point.getProducerId(), point.getServicePointId(),
                    point.getProducerNameSnapshot(), point.getServicePointNameSnapshot(),
                    point.getSequenceNo()));
        }
        return new Origin(AVAILABLE,
                new Generation(generation.getId(), generation.getGeneratedAt(),
                        generation.getPlanId(), generation.getTaskId()),
                new Route(route.getRouteId(), route.getId(), route.getVersion(), route.getRouteName(), points),
                new Schedule(schedule.getScheduleId(), schedule.getId(), schedule.getVersion(), schedule.getScheduleName()));
    }

    private boolean allSourcePermissions() {
        return security.hasPermission(R) && security.hasPermission(S) && security.hasPermission(G);
    }

    private void requirePermissions(String... permissions) {
        for (String permission : permissions) {
            if (!security.hasPermission(permission)) throw exception(FORBIDDEN);
        }
    }

    private static void validateTask(CollectionTaskDO task, long project, long taskId,
                                     long vehicle, int version) {
        if (!Long.valueOf(project).equals(task.getProjectId())
                || !Long.valueOf(taskId).equals(task.getId())
                || !Long.valueOf(vehicle).equals(task.getVehicleId())
                || !Integer.valueOf(version).equals(task.getVersion())
                || task.getStatus() == null || task.getStatus() < 0 || task.getStatus() > 3
                || task.getTaskName() == null || task.getTaskName().isBlank()
                || task.getWorkDate() == null || task.getPlannedStart() == null || task.getPlannedEnd() == null
                || !task.getPlannedStart().isBefore(task.getPlannedEnd())
                || task.getActualStart() != null && task.getActualEnd() != null
                && !task.getActualStart().isBefore(task.getActualEnd())) throw integrity();
    }

    private static void requireReadOnlyRepeatableRead() {
        Integer isolation = TransactionSynchronizationManager.getCurrentTransactionIsolationLevel();
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !TransactionSynchronizationManager.isCurrentTransactionReadOnly()
                || !Integer.valueOf(TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(isolation)) {
            throw new IllegalStateException("G27 requires a read-only REPEATABLE_READ transaction");
        }
    }

    private static IllegalStateException integrity() {
        return new IllegalStateException("G27 task context integrity violation");
    }
}
