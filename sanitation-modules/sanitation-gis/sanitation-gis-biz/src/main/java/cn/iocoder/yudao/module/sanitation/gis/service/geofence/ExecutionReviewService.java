package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.device.api.TrackVehicleApi;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.ExecutionReviewVO;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.ExecutionReviewVO.*;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.TrackPointDO;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper.VersionRow;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.TrackInboxMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.TrackPointMapper;
import cn.iocoder.yudao.module.sanitation.operation.api.CollectionExecutionReviewApi;
import cn.iocoder.yudao.module.sanitation.operation.api.CollectionExecutionReviewApi.Origin;
import cn.iocoder.yudao.module.sanitation.operation.api.CollectionExecutionReviewApi.TaskContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class ExecutionReviewService {
    private static final String COLLECTION_QUERY = "sanitation:collection:query";
    private static final int HISTORY_SQL_LIMIT = 129;
    private static final int VERSION_SQL_LIMIT = 129;
    private static final int POINT_SQL_LIMIT = 5001;
    private static final int REJECTION_SQL_LIMIT = 5001;

    private final GeofencePermissions permissions;
    private final SecurityFrameworkService security;
    private final TrackVehicleApi vehicles;
    private final TrackPointMapper points;
    private final TrackInboxMapper inbox;
    private final GeofenceMapper geofences;
    private final GeofenceVersionMapper versions;
    private final CollectionExecutionReviewApi operation;
    private final Clock clock;

    @Autowired
    public ExecutionReviewService(GeofencePermissions permissions, SecurityFrameworkService security,
                                  TrackVehicleApi vehicles, TrackPointMapper points, TrackInboxMapper inbox,
                                  GeofenceMapper geofences, GeofenceVersionMapper versions,
                                  CollectionExecutionReviewApi operation) {
        this(permissions, security, vehicles, points, inbox, geofences, versions, operation, Clock.systemUTC());
    }

    ExecutionReviewService(GeofencePermissions permissions, SecurityFrameworkService security,
                           TrackVehicleApi vehicles, TrackPointMapper points, TrackInboxMapper inbox,
                           GeofenceMapper geofences, GeofenceVersionMapper versions,
                           CollectionExecutionReviewApi operation, Clock clock) {
        this.permissions = permissions;
        this.security = security;
        this.vehicles = vehicles;
        this.points = points;
        this.inbox = inbox;
        this.geofences = geofences;
        this.versions = versions;
        this.operation = operation;
        this.clock = clock;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, timeout = 15)
    public ExecutionReviewResponse review(GeofenceRules.ExecutionReviewCommand input) {
        GeofenceRules.ExecutionReviewCommand command = GeofenceRules.normalizeExecutionReview(input);
        long tenant = permissions.requireVerifyTrack(command.projectId());
        if (command.mode() == GeofenceRules.ExecutionMode.TASK
                && !security.hasPermission(COLLECTION_QUERY)) {
            throw exception(FORBIDDEN);
        }
        LocalDateTime queriedAt = now();
        if (command.to().isAfter(queriedAt)) throw exception(BAD_REQUEST);

        TaskContext task = null;
        if (command.mode() == GeofenceRules.ExecutionMode.TASK) {
            task = operation.read(command.projectId(), command.taskId(), command.vehicleId(), command.taskVersion());
            validateTaskContext(command, task);
        }

        List<TrackVehicleApi.HistoryWindow> historyWindows = vehicles.historyWindows(
                tenant, command.projectId(), command.vehicleId(), command.from(), command.to());
        if (historyWindows.size() > ExecutionReviewRules.MAX_HISTORY_WINDOWS) throw limitExceeded();
        if (historyWindows.isEmpty()) throw exception(FORBIDDEN);
        List<ExecutionReviewRules.HistoryInput> histories = historyWindows.stream()
                .map(row -> new ExecutionReviewRules.HistoryInput(
                        row.historyId(), row.validFrom(), row.validTo())).toList();

        if (geofences.selectScoped(tenant, command.projectId(), command.geofenceId()) == null) {
            throw exception(FORBIDDEN);
        }
        if (versions.countInvalidSequences(tenant, command.projectId(), List.of(command.geofenceId())) != 0) {
            throw integrity();
        }
        List<VersionRow> versionRows = versions.windowVersions(
                tenant, command.projectId(), command.geofenceId(), command.from(), command.to(), VERSION_SQL_LIMIT);
        if (versionRows.size() > ExecutionReviewRules.MAX_AREA_VERSIONS) throw limitExceeded();
        List<ExecutionReviewRules.VersionInput> areaVersions = versionRows.stream()
                .map(ExecutionReviewService::versionInput).toList();

        List<TrackPointDO> pointRows = points.history(
                tenant, command.projectId(), command.vehicleId(), command.from(), command.to(),
                null, null, POINT_SQL_LIMIT);
        if (pointRows.size() > ExecutionReviewRules.MAX_POINTS) throw limitExceeded();
        List<ExecutionReviewRules.SampleInput> samples = pointInputs(
                pointRows, tenant, command.projectId(), command.vehicleId(), command.from(), command.to());

        List<TrackInboxMapper.Rejection> rejectionRows = inbox.scopedRejections(
                tenant, command.projectId(), command.vehicleId(), command.from(), command.to(),
                queriedAt, REJECTION_SQL_LIMIT);
        if (rejectionRows.size() > ExecutionReviewRules.MAX_REJECTED) throw limitExceeded();
        List<ExecutionReviewRules.RejectionInput> rejections = rejectionRows.stream()
                .map(row -> new ExecutionReviewRules.RejectionInput(row.capturedAt(), row.reasonCode()))
                .toList();

        ExecutionReviewRules.Calculation calculation = ExecutionReviewRules.calculate(
                command.from(), command.to(), histories, areaVersions, samples, rejections);
        return new ExecutionReviewResponse(
                command.mode().name(), Long.toString(command.projectId()), Long.toString(command.vehicleId()),
                Long.toString(command.geofenceId()), GeofenceRules.utcMillis(command.from()),
                GeofenceRules.utcMillis(command.to()), command.timeBasis().name(),
                GeofenceRules.utcMillis(queriedAt), ExecutionReviewRules.RULE_VERSION,
                ExecutionReviewRules.INTERPRETATION, limits(),
                true,
                calculation.histories(), calculation.versions(), calculation.observations(),
                calculation.diagnostics(), calculation.runs(), calculation.candidates(), calculation.breaks(),
                calculation.summary(), task == null ? null : taskSnapshot(task));
    }

    private static void validateTaskContext(GeofenceRules.ExecutionReviewCommand command, TaskContext task) {
        if (task == null || task.taskId() != command.taskId() || task.taskVersion() != command.taskVersion()
                || task.projectId() != command.projectId() || task.vehicleId() != command.vehicleId()) {
            throw integrity();
        }
        if (command.timeBasis() == GeofenceRules.ExecutionTimeBasis.EXPLICIT) return;
        if (command.timeBasis() == GeofenceRules.ExecutionTimeBasis.ACTUAL) {
            if (task.actualStart() == null || task.actualEnd() == null
                    || !task.actualStart().isBefore(task.actualEnd())
                    || !command.from().equals(task.actualStart()) || !command.to().equals(task.actualEnd())) {
                throw exception(BAD_REQUEST);
            }
            return;
        }
        if (task.plannedStart() == null || task.plannedEnd() == null
                || !task.plannedStart().isBefore(task.plannedEnd())
                || !command.from().equals(task.plannedStart()) || !command.to().equals(task.plannedEnd())) {
            throw exception(BAD_REQUEST);
        }
    }

    private static ExecutionReviewRules.VersionInput versionInput(VersionRow row) {
        if (row == null || row.versionId() == null || row.versionId() <= 0
                || row.version() == null || row.version() < 1 || row.areaName() == null
                || row.areaStatus() == null || row.coordinateSystem() == null || row.vertexCount() == null
                || row.effectiveFrom() == null || row.effectiveTo() != null
                && !row.effectiveFrom().isBefore(row.effectiveTo())
                || row.sourceProvider() == null || row.sourceReference() == null) throw integrity();
        try {
            GeofenceRules.AreaStatus status = GeofenceRules.AreaStatus.fromCode(row.areaStatus());
            GeofenceRules.CoordinateSystem crs = GeofenceRules.CoordinateSystem.fromCode(row.coordinateSystem());
            if (!Set.of("FIELD_SURVEY", "PROJECT_DOCUMENT", "OTHER").contains(row.sourceProvider())) {
                throw integrity();
            }
            return new ExecutionReviewRules.VersionInput(row.versionId(), row.version(), row.areaName(), status, crs,
                    GeofenceGeometry.decodeStored(row.polygonJson(), row.vertexCount()), row.sourceProvider(),
                    row.sourceReference(), row.effectiveFrom(), row.effectiveTo());
        } catch (RuntimeException invalid) {
            if (invalid instanceof IllegalStateException && "G27 execution review integrity violation".equals(invalid.getMessage()))
                throw invalid;
            throw integrity();
        }
    }

    private static List<ExecutionReviewRules.SampleInput> pointInputs(List<TrackPointDO> rows, long tenant,
                                                                       long project, long vehicle,
                                                                       LocalDateTime from, LocalDateTime to) {
        Set<Long> eventIds = new HashSet<>();
        List<ExecutionReviewRules.SampleInput> result = new ArrayList<>(rows.size());
        for (TrackPointDO row : rows) {
            if (row == null || row.getTenantId() == null || row.getTenantId() != tenant
                    || row.getProjectId() == null || row.getProjectId() != project
                    || row.getVehicleId() == null || row.getVehicleId() != vehicle
                    || row.getSourceEventId() == null || row.getSourceEventId() <= 0
                    || row.getVehicleHistoryId() == null || row.getVehicleHistoryId() <= 0
                    || row.getDeviceId() == null || row.getDeviceId() <= 0
                    || row.getInstallationId() == null || row.getInstallationId() <= 0
                    || row.getTerminalId() == null || row.getTerminalId() <= 0
                    || row.getSourceGrantId() == null || row.getSourceGrantId() <= 0
                    || row.getSourceKind() == null || row.getSourceKind() < 0 || row.getSourceKind() > 2
                    || row.getCoordinateSystem() == null
                    || row.getCapturedAt() == null || row.getReceivedAt() == null
                    || row.getCapturedAt().isBefore(from) || !row.getCapturedAt().isBefore(to)
                    || row.getCapturedAt().isAfter(row.getReceivedAt())
                    || !eventIds.add(row.getSourceEventId())) throw integrity();
            result.add(new ExecutionReviewRules.SampleInput(row.getSourceEventId(), row.getVehicleHistoryId(),
                    row.getSourceKind(), row.getDeviceId(), row.getInstallationId(), row.getTerminalId(),
                    row.getSourceGrantId(), row.getCoordinateSystem(), row.getCapturedAt(), row.getReceivedAt(),
                    row.getLongitude(), row.getLatitude(), row.getAccuracyM()));
        }
        return List.copyOf(result);
    }

    private static TaskSnapshot taskSnapshot(TaskContext task) {
        List<TaskPoint> current = task.currentPoints().stream().map(point -> new TaskPoint(
                Long.toString(point.pointId()), Long.toString(point.producerId()),
                point.servicePointId() == null ? null : Long.toString(point.servicePointId()),
                point.producerName(), point.pointName(), point.sequenceNo(), point.result(),
                point.resultAt() == null ? null : GeofenceRules.utcMillis(point.resultAt()))).toList();
        Origin source = task.origin();
        ExecutionReviewVO.Origin origin = new ExecutionReviewVO.Origin(source.state(),
                source.generation() == null ? null : generationView(source.generation()),
                source.route() == null ? null : routeView(source.route()),
                source.schedule() == null ? null : scheduleView(source.schedule()));
        return new TaskSnapshot(Long.toString(task.taskId()), task.taskVersion(),
                Long.toString(task.projectId()), Long.toString(task.vehicleId()), task.planId(), task.name(),
                task.status(), task.workDate().toString(), time(task.plannedStart()), time(task.plannedEnd()),
                time(task.actualStart()), time(task.actualEnd()), current, origin);
    }

    private static ExecutionReviewVO.Generation generationView(CollectionExecutionReviewApi.Generation value) {
        return new ExecutionReviewVO.Generation(Long.toString(value.generationId()),
                GeofenceRules.utcMillis(value.generatedAt()), Long.toString(value.planId()), Long.toString(value.taskId()));
    }

    private static ExecutionReviewVO.Route routeView(CollectionExecutionReviewApi.Route value) {
        List<ExecutionReviewVO.RoutePoint> points = value.points().stream()
                .map(point -> new ExecutionReviewVO.RoutePoint(Long.toString(point.producerId()),
                        point.servicePointId() == null ? null : Long.toString(point.servicePointId()),
                        point.producerName(), point.pointName(), point.sequenceNo())).toList();
        return new ExecutionReviewVO.Route(Long.toString(value.routeId()), Long.toString(value.routeVersionId()),
                value.version(), value.name(), points);
    }

    private static ExecutionReviewVO.Schedule scheduleView(CollectionExecutionReviewApi.Schedule value) {
        return new ExecutionReviewVO.Schedule(Long.toString(value.scheduleId()),
                Long.toString(value.scheduleVersionId()), value.version(), value.name());
    }

    private static ExecutionReviewVO.Limits limits() {
        ExecutionReviewRules.HistoryWindowLimits limits = ExecutionReviewRules.limits();
        return new ExecutionReviewVO.Limits(limits.maxHours(), limits.maxPoints(), limits.maxRejected(),
                limits.maxGapSeconds(), limits.minSamplesPerSide(), limits.maxHistoryWindows(), limits.maxAreaVersions());
    }

    private static String time(LocalDateTime value) {
        return value == null ? null : GeofenceRules.utcMillis(value);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }

    private static ServiceException limitExceeded() {
        return new ServiceException(BAD_REQUEST.getCode(), "LIMIT_EXCEEDED: 请缩小窗口或稍后重试");
    }

    private static IllegalStateException integrity() {
        return new IllegalStateException("G27 execution review integrity violation");
    }

}
