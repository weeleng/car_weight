package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.CollectionPointApi;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.api.CollectionVehicleApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.CollectionTaskSaveReqVO;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.CollectionTemplateVO.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Supplier;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionTemplateRules.*;

@Service
public class CollectionGenerationService {
    private static final int WAITING = 0;
    private static final int DRAFT = 0;
    private static final int REGULAR = 0;

    private final CollectionScheduleMapper schedules;
    private final CollectionScheduleVersionMapper scheduleVersions;
    private final CollectionRouteMapper routes;
    private final CollectionRouteVersionMapper routeVersions;
    private final CollectionRoutePointMapper routePoints;
    private final CollectionGenerationMapper generations;
    private final CollectionPlanMapper plans;
    private final CollectionTaskMapper tasks;
    private final CollectionTaskService taskService;
    private final CollectionPointApi pointCatalog;
    private final CollectionVehicleApi vehicles;
    private final CollectionCommandSupport commands;
    private final CollectionTemplatePermissions permissions;
    private final CollectionTemplateSupport support;
    private final ProjectAccessApi access;
    private final PlatformTransactionManager transactions;

    public CollectionGenerationService(CollectionScheduleMapper schedules,
                                       CollectionScheduleVersionMapper scheduleVersions,
                                       CollectionRouteMapper routes,
                                       CollectionRouteVersionMapper routeVersions,
                                       CollectionRoutePointMapper routePoints,
                                       CollectionGenerationMapper generations,
                                       CollectionPlanMapper plans,
                                       CollectionTaskMapper tasks,
                                       CollectionTaskService taskService,
                                       CollectionPointApi pointCatalog,
                                       CollectionVehicleApi vehicles,
                                       CollectionCommandSupport commands,
                                       CollectionTemplatePermissions permissions,
                                       CollectionTemplateSupport support,
                                       ProjectAccessApi access,
                                       PlatformTransactionManager transactions) {
        this.schedules = schedules;
        this.scheduleVersions = scheduleVersions;
        this.routes = routes;
        this.routeVersions = routeVersions;
        this.routePoints = routePoints;
        this.generations = generations;
        this.plans = plans;
        this.tasks = tasks;
        this.taskService = taskService;
        this.pointCatalog = pointCatalog;
        this.vehicles = vehicles;
        this.commands = commands;
        this.permissions = permissions;
        this.support = support;
        this.access = access;
        this.transactions = transactions;
    }

    private record Candidate(CollectionScheduleVersionDO scheduleVersion,
                             CollectionRouteVersionDO routeVersion,
                             List<CollectionRoutePointDO> routePoints,
                             CollectionVehicleApi.Snapshot vehicle,
                             Window window) {}

    private record PreviewAttempt(String status, String reasonCode, String plate, String generationId,
                                  Window window, long pointCount) {}

    private record PreviewBatch(long total, List<CollectionScheduleMapper.PreviewCandidate> candidates) {}

    private static final class PreviewStop extends RuntimeException {
        private final String status;
        private final String reasonCode;

        private PreviewStop(String status, String reasonCode) {
            super(status + ":" + reasonCode, null, false, false);
            this.status = status;
            this.reasonCode = reasonCode;
        }
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<GenerationRow> page(String projectText, Integer pageNo, Integer pageSize,
                                          String workDateText, String scheduleIdText, String planIdText,
                                          String taskIdText, String requestIdText) {
        long project = id(projectText, "项目编号");
        PageSpec page = CollectionTemplateRules.page(pageNo, pageSize, MAX_PAGE_SIZE);
        LocalDate workDate = optionalDate(workDateText);
        Long scheduleId = optionalId(scheduleIdText);
        Long planId = optionalId(planIdText);
        Long taskId = optionalId(taskIdText);
        String requestId = requestIdText == null || requestIdText.isBlank() ? null
                : requestId(requestIdText);
        if (workDate == null && scheduleId == null && planId == null && taskId == null && requestId == null) {
            throw exception(BAD_REQUEST);
        }
        long tenant = permissions.requireGenerationQuery(project);
        long total = generations.pageCount(tenant, project, workDate, scheduleId, planId, taskId, requestId);
        List<GenerationRow> rows = total == 0 || page.offset() >= total ? List.of()
                : generations.pageRows(tenant, project, workDate, scheduleId, planId, taskId, requestId,
                        page.pageSize(), page.offset()).stream().map(this::row).toList();
        return new PageResult<>(rows, total);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public GenerationRow get(String projectText, String idText) {
        long project = id(projectText, "项目编号");
        long generationId = id(idText, "生成记录编号");
        long tenant = permissions.requireGenerationQuery(project);
        CollectionGenerationMapper.PageRow row = generations.rowById(tenant, project, generationId);
        if (row == null) throw exception(NOT_FOUND);
        return row(row);
    }

    public PageResult<PreviewRow> preview(String projectText, String workDateText, Integer pageNo, Integer pageSize) {
        long project = id(projectText, "项目编号");
        LocalDate workDate = date(workDateText, "作业日期");
        PageSpec page = CollectionTemplateRules.page(pageNo, pageSize, MAX_PREVIEW_PAGE_SIZE);
        permissions.requireGenerationPreviewBeforeLock();
        long actor = permissions.actor();
        long tenant = permissions.requireTenant();
        permissions.requireGenerationPreviewAfterLock(project);
        requireNotPast(workDate, support.nowUtc());
        int dayBit = dayBit(workDate);
        PreviewBatch batch = readOnly(() -> {
            long total = schedules.previewCandidateCount(tenant, project, workDate, dayBit);
            var candidates = total == 0 || page.offset() >= total
                    ? List.<CollectionScheduleMapper.PreviewCandidate>of()
                    : schedules.previewCandidates(tenant, project, workDate, dayBit,
                            page.pageSize(), page.offset());
            return new PreviewBatch(total, candidates);
        });
        List<PreviewRow> rows = new ArrayList<>(batch.candidates().size());
        for (var candidate : batch.candidates()) {
            rows.add(previewRow(project, actor, workDate, candidate));
        }
        permissions.requireGenerationPreviewAfterLock(project);
        return new PageResult<>(rows, batch.total());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public CollectionCommandSupport.Result generate(GenerationCommand command) {
        command.rejectUnknown();
        long project = id(command.getProjectId(), "项目编号");
        String requestId = requestId(command.getRequestId());
        LocalDate workDate = date(command.getWorkDate(), "作业日期");
        String planName = requiredText(command.getPlanName(), 128);
        String remark = optionalText(command.getRemark(), 512);
        String reason = optionalText(command.getReason(), 512);
        List<SelectionSpec> specs = new ArrayList<>();
        if (command.getSelections() == null) throw exception(BAD_REQUEST);
        for (SelectionInput input : command.getSelections()) {
            if (input == null) throw exception(BAD_REQUEST);
            specs.add(new SelectionSpec(input.getScheduleId(), input.getScheduleVersionId(), input.getRouteVersionId()));
        }
        List<NormalizedSelection> selections = normalizeSelections(specs);
        permissions.requireGenerationPreviewBeforeLock();
        long actor = permissions.actor();
        var context = support.lockProject(project, actor,
                () -> permissions.requireGenerationPreviewAfterLock(project));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("workDate", workDate.toString());
        payload.put("planName", planName);
        payload.put("remark", remark);
        payload.put("reason", reason);
        List<List<Object>> canonicalSelections = new ArrayList<>();
        for (NormalizedSelection selection : selections) {
            canonicalSelections.add(Arrays.asList(Long.toString(selection.scheduleId()),
                    Long.toString(selection.scheduleVersionId()), Long.toString(selection.routeVersionId())));
        }
        payload.put("selections", canonicalSelections);
        return commands.command(project, requestId, 0, "PLAN_GENERATE", reason, true, payload,
                () -> generateOperation(context, requestId, actor, workDate, planName, remark, selections));
    }

    private CollectionCommandSupport.Change generateOperation(CollectionTemplateSupport.Context context,
                                                               String requestId, long actor, LocalDate workDate,
                                                               String planName, String remark,
                                                               List<NormalizedSelection> selections) {
        long project = context.project();
        long tenant = context.tenant();
        LocalDateTime operationNow = tasks.databaseTime();
        requireNotPast(workDate, operationNow);
        List<Candidate> candidates = new ArrayList<>(selections.size());
        int totalPoints = 0;
        for (NormalizedSelection selection : selections) {
            CollectionScheduleDO schedule = schedules.selectSchedule(tenant, project, selection.scheduleId());
            if (schedule == null || schedule.getEnabled() != 1) throw exception(BAD_REQUEST);
            CollectionScheduleVersionDO scheduleVersion = scheduleVersions.selectByVersion(tenant, project,
                    selection.scheduleId(), schedule.getCurrentVersion());
            if (scheduleVersion == null || scheduleVersion.getEnabled() != 1
                    || scheduleVersion.getId() != selection.scheduleVersionId()
                    || scheduleVersion.getRouteVersionId() != selection.routeVersionId()) {
                throw exception(BAD_REQUEST);
            }
            if (workDate.isBefore(scheduleVersion.getValidFrom())
                    || scheduleVersion.getValidTo() != null && workDate.isAfter(scheduleVersion.getValidTo())
                    || !weekdayEnabled(workDate, scheduleVersion.getWeekMask())) {
                throw exception(BAD_REQUEST);
            }
            CollectionRouteDO route = routes.selectRoute(tenant, project, scheduleVersion.getRouteId());
            if (route == null || route.getEnabled() != 1) throw exception(BAD_REQUEST);
            CollectionRouteVersionDO routeVersion = routeVersions.selectByVersionId(tenant, project,
                    scheduleVersion.getRouteId(), scheduleVersion.getRouteVersionId());
            if (routeVersion == null || routeVersion.getEnabled() != 1) throw exception(BAD_REQUEST);
            List<CollectionRoutePointDO> selectedPoints = routePoints.listByVersion(tenant, project,
                    scheduleVersion.getRouteId(), scheduleVersion.getRouteVersionId());
            if (selectedPoints.isEmpty() || selectedPoints.size() > MAX_POINTS) throw exception(BAD_REQUEST);
            for (int index = 0; index < selectedPoints.size(); index++) {
                if (selectedPoints.get(index).getSequenceNo() != index + 1) throw exception(BAD_REQUEST);
            }
            totalPoints = Math.addExact(totalPoints, selectedPoints.size());
            if (totalPoints > MAX_TOTAL_POINTS) throw exception(BAD_REQUEST);
            if (generations.selectByDay(tenant, project, selection.scheduleId(), workDate) != null) {
                throw exception(BAD_REQUEST);
            }
            Window window = window(workDate, scheduleVersion.getStartMinute(), scheduleVersion.getEndMinute(),
                    scheduleVersion.getEndDayOffset());
            candidates.add(new Candidate(scheduleVersion, routeVersion, selectedPoints, null, window));
        }

        SortedMap<Long, CollectionVehicleApi.Snapshot> vehicleSnapshots = new TreeMap<>();
        for (long vehicleId : candidates.stream().map(c -> c.scheduleVersion().getVehicleId())
                .collect(java.util.stream.Collectors.toCollection(TreeSet::new))) {
            vehicleSnapshots.put(vehicleId, vehicles.lockCurrent(project, vehicleId));
        }
        for (int index = 0; index < candidates.size(); index++) {
            Candidate candidate = candidates.get(index);
            CollectionVehicleApi.Snapshot snapshot = vehicleSnapshots.get(candidate.scheduleVersion().getVehicleId());
            if (snapshot == null || !snapshot.wasteType().equals(candidate.routeVersion().getWasteType())) {
                throw exception(BAD_REQUEST);
            }
            candidates.set(index, new Candidate(candidate.scheduleVersion(), candidate.routeVersion(),
                    candidate.routePoints(), snapshot, candidate.window()));
        }
        for (Candidate candidate : candidates) {
            for (CollectionRoutePointDO point : candidate.routePoints()) {
                pointCatalog.requireActive(project, point.getProducerId(), point.getServicePointId());
            }
        }
        Map<Long, List<Window>> batchWindows = new HashMap<>();
        for (Candidate candidate : candidates) {
            LocalDateTime snapshotNow = candidate.vehicle().databaseTime();
            CollectionRules.window(workDate, candidate.window().plannedStart(), candidate.window().plannedEnd(), snapshotNow);
            taskService.verifyOverlap(candidate.scheduleVersion().getVehicleId(), null,
                    candidate.window().plannedStart(), candidate.window().plannedEnd());
            batchWindows.computeIfAbsent(candidate.scheduleVersion().getVehicleId(), ignored -> new ArrayList<>())
                    .add(candidate.window());
        }
        for (List<Window> windows : batchWindows.values()) {
            windows.sort(Comparator.comparing(Window::plannedStart).thenComparing(Window::plannedEnd));
            for (int index = 1; index < windows.size(); index++) {
                if (windows.get(index - 1).plannedEnd().isAfter(windows.get(index).plannedStart())) {
                    throw exception(BAD_REQUEST);
                }
            }
        }
        access.requireProject(project);
        access.requireAdministrator(project);
        permissions.requireGenerationPreviewAfterLock(project);

        LocalDateTime generatedAt = tasks.databaseTime();
        CollectionPlanDO plan = new CollectionPlanDO();
        plan.setTenantId(tenant);
        plan.setProjectId(project);
        plan.setPlanName(planName);
        plan.setPlanType(REGULAR);
        plan.setWorkDate(workDate);
        plan.setStatus(DRAFT);
        plan.setVersion(1);
        plan.setRemark(remark);
        plan.setCreator(Long.toString(actor));
        plan.setUpdater(Long.toString(actor));
        plans.insert(plan);

        List<Object> compactChanges = new ArrayList<>();
        for (Candidate candidate : candidates) {
            CollectionScheduleVersionDO scheduleVersion = candidate.scheduleVersion();
            CollectionVehicleApi.Snapshot snapshot = candidate.vehicle();
            CollectionTaskDO task = new CollectionTaskDO();
            task.setTenantId(tenant);
            task.setProjectId(project);
            task.setPlanId(plan.getId());
            task.setTaskName(scheduleVersion.getScheduleName());
            task.setTaskType(REGULAR);
            task.setVehicleId(scheduleVersion.getVehicleId());
            task.setPlannedVehicleHistoryId(snapshot.historyId());
            task.setPlannedPlateSnapshot(snapshot.plateNumber());
            task.setPlannedWasteType(snapshot.wasteType());
            task.setWorkDate(workDate);
            task.setPlannedStart(candidate.window().plannedStart());
            task.setPlannedEnd(candidate.window().plannedEnd());
            task.setRemark(scheduleVersion.getRemark());
            task.setStatus(WAITING);
            task.setVersion(1);
            task.setCreator(Long.toString(actor));
            task.setUpdater(Long.toString(actor));
            tasks.insert(task);

            List<CollectionTaskSaveReqVO.Point> taskPoints = new ArrayList<>(candidate.routePoints().size());
            for (CollectionRoutePointDO point : candidate.routePoints()) {
                taskPoints.add(new CollectionTaskSaveReqVO.Point(point.getProducerId(), point.getServicePointId(),
                        point.getSequenceNo()));
            }
            List<CollectionTaskPointDO> savedPoints = taskService.savePoints(task, taskPoints, List.of());

            CollectionGenerationDO generation = new CollectionGenerationDO();
            generation.setTenantId(tenant);
            generation.setProjectId(project);
            generation.setScheduleId(scheduleVersion.getScheduleId());
            generation.setScheduleVersionId(scheduleVersion.getId());
            generation.setRouteId(scheduleVersion.getRouteId());
            generation.setRouteVersionId(scheduleVersion.getRouteVersionId());
            generation.setWorkDate(workDate);
            generation.setPlanId(plan.getId());
            generation.setTaskId(task.getId());
            generation.setRequestId(requestId);
            generation.setActorUserId(actor);
            generation.setGeneratedAt(generatedAt);
            generation.setCreator(Long.toString(actor));
            generation.setUpdater(Long.toString(actor));
            generations.insert(generation);

            List<String> pointIds = savedPoints.stream().map(point -> Long.toString(point.getId())).toList();
            List<LocalDateTime> times = Arrays.asList(candidate.window().plannedStart(),
                    candidate.window().plannedEnd());
            compactChanges.add(Arrays.asList(
                    Long.toString(scheduleVersion.getScheduleId()), Long.toString(scheduleVersion.getId()),
                    Long.toString(scheduleVersion.getRouteId()), Long.toString(scheduleVersion.getRouteVersionId()),
                    Long.toString(task.getId()), Long.toString(scheduleVersion.getVehicleId()),
                    candidate.window().plannedStart().toInstant(ZoneOffset.UTC).toEpochMilli(),
                    candidate.window().plannedEnd().toInstant(ZoneOffset.UTC).toEpochMilli(), pointIds));
        }
        return new CollectionCommandSupport.Change(
                CollectionCommandSupport.Result.of(plan.getId(), 1), null, compactChanges);
    }

    private PreviewRow previewRow(long project, long actor, LocalDate workDate,
                                  CollectionScheduleMapper.PreviewCandidate candidate) {
        Window initialWindow = safeWindow(candidate, workDate);
        if (initialWindow == null) {
            return row(candidate, workDate, null, null, "STALE", "DATE_OR_VERSION_CHANGED", null, null);
        }
        PreviewAttempt attempt;
        try {
            attempt = rowTransaction(() -> attemptPreview(project, actor, workDate, candidate));
        } catch (PreviewStop stopped) {
            return row(candidate, workDate, initialWindow, null, stopped.status, stopped.reasonCode, null, null);
        }
        return row(candidate, workDate, attempt.window(), attempt.plate(), attempt.status(), attempt.reasonCode(),
                attempt.generationId(), attempt.pointCount());
    }

    private PreviewAttempt attemptPreview(long project, long actor, LocalDate workDate,
                                          CollectionScheduleMapper.PreviewCandidate candidate) {
        var context = support.lockProject(project, actor,
                () -> permissions.requireGenerationPreviewAfterLock(project));
        CollectionGenerationDO existing = generations.selectByDay(context.tenant(), project,
                candidate.scheduleId(), workDate);
        Window window = safeWindow(candidate, workDate);
        if (existing != null) {
            CollectionTaskDO task = taskService.read(project, existing.getTaskId());
            return new PreviewAttempt("GENERATED", "ALREADY_GENERATED", task.getPlannedPlateSnapshot(),
                    Long.toString(existing.getId()), window, candidate.pointCount());
        }
        if (window == null) throw new PreviewStop("STALE", "DATE_OR_VERSION_CHANGED");

        CollectionScheduleDO schedule = schedules.selectSchedule(context.tenant(), project, candidate.scheduleId());
        if (schedule == null || schedule.getEnabled() != 1) {
            throw new PreviewStop("STALE", "DATE_OR_VERSION_CHANGED");
        }
        CollectionScheduleVersionDO current = scheduleVersions.selectByVersion(context.tenant(), project,
                candidate.scheduleId(), schedule.getCurrentVersion());
        if (current == null || current.getEnabled() != 1 || current.getId() != candidate.scheduleVersionId()
                || current.getRouteVersionId() != candidate.routeVersionId()
                || workDate.isBefore(current.getValidFrom())
                || current.getValidTo() != null && workDate.isAfter(current.getValidTo())
                || !weekdayEnabled(workDate, current.getWeekMask())) {
            throw new PreviewStop("STALE", "DATE_OR_VERSION_CHANGED");
        }
        CollectionRouteDO route = routes.selectRoute(context.tenant(), project, current.getRouteId());
        CollectionRouteVersionDO routeVersion = routeVersions.selectByVersionId(context.tenant(), project,
                current.getRouteId(), current.getRouteVersionId());
        if (route == null || route.getEnabled() != 1 || routeVersion == null || routeVersion.getEnabled() != 1) {
            throw new PreviewStop("BLOCKED", "ROUTE_DISABLED_OR_INVALID");
        }
        List<CollectionRoutePointDO> points = routePoints.listByVersion(context.tenant(), project,
                current.getRouteId(), current.getRouteVersionId());
        if (points.isEmpty() || points.size() > MAX_POINTS) {
            throw new PreviewStop("BLOCKED", "ROUTE_DISABLED_OR_INVALID");
        }
        for (int index = 0; index < points.size(); index++) {
            if (points.get(index).getSequenceNo() != index + 1) {
                throw new PreviewStop("BLOCKED", "ROUTE_DISABLED_OR_INVALID");
            }
        }
        CollectionVehicleApi.Snapshot snapshot;
        try {
            snapshot = vehicles.lockCurrent(project, current.getVehicleId());
        } catch (ServiceException denied) {
            permissions.requireGenerationPreviewAfterLock(project);
            throw new PreviewStop("BLOCKED", "VEHICLE_UNAVAILABLE_OR_WRONG_CATEGORY");
        }
        if (!snapshot.wasteType().equals(routeVersion.getWasteType())) {
            throw new PreviewStop("BLOCKED", "VEHICLE_UNAVAILABLE_OR_WRONG_CATEGORY");
        }
        for (CollectionRoutePointDO point : points) {
            try {
                pointCatalog.requireActive(project, point.getProducerId(), point.getServicePointId());
            } catch (ServiceException denied) {
                permissions.requireGenerationPreviewAfterLock(project);
                throw new PreviewStop("BLOCKED", "POINT_UNAVAILABLE");
            }
        }
        try {
            CollectionRules.window(workDate, window.plannedStart(), window.plannedEnd(), snapshot.databaseTime());
            taskService.verifyOverlap(current.getVehicleId(), null, window.plannedStart(), window.plannedEnd());
        } catch (ServiceException rejected) {
            permissions.requireGenerationPreviewAfterLock(project);
            throw new PreviewStop("BLOCKED", "TIME_CONFLICT");
        }
        return new PreviewAttempt("READY", "OK", snapshot.plateNumber(), null, window, points.size());
    }

    private PreviewRow row(CollectionScheduleMapper.PreviewCandidate candidate, LocalDate workDate,
                           Window window, String plate, String status, String reasonCode,
                           String generationId, Long pointCount) {
        return new PreviewRow(Long.toString(candidate.scheduleId()),
                Long.toString(candidate.scheduleVersionId()), candidate.scheduleName(),
                Long.toString(candidate.routeId()), Long.toString(candidate.routeVersionId()),
                candidate.routeName(), Long.toString(candidate.vehicleId()), plate, candidate.wasteType(), workDate.toString(),
                window == null ? null : utc(window.plannedStart()),
                window == null ? null : utc(window.plannedEnd()),
                pointCount == null ? candidate.pointCount() : pointCount, status, reasonCode, generationId);
    }

    private Window safeWindow(CollectionScheduleMapper.PreviewCandidate candidate, LocalDate workDate) {
        try {
            return window(workDate, candidate.startMinute(), candidate.endMinute(), candidate.endDayOffset());
        } catch (ServiceException | DateTimeException error) {
            return null;
        }
    }

    private GenerationRow row(CollectionGenerationMapper.PageRow row) {
        return new GenerationRow(Long.toString(row.id()), Long.toString(row.projectId()),
                Long.toString(row.scheduleId()), Long.toString(row.scheduleVersionId()), row.scheduleName(),
                Long.toString(row.routeId()), Long.toString(row.routeVersionId()), row.routeName(), row.workDate().toString(),
                Long.toString(row.planId()), Long.toString(row.taskId()), row.requestId(),
                Long.toString(row.actorId()), utc(row.generatedAt()));
    }

    private int dayBit(LocalDate date) {
        return 1 << (date.getDayOfWeek().getValue() - 1);
    }

    private static String utc(LocalDateTime value) {
        return value.toInstant(ZoneOffset.UTC).toString();
    }

    private <T> T readOnly(Supplier<T> action) {
        TransactionTemplate template = new TransactionTemplate(transactions);
        template.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        template.setReadOnly(true);
        return template.execute(status -> action.get());
    }

    private <T> T rowTransaction(Supplier<T> action) {
        TransactionTemplate template = new TransactionTemplate(transactions);
        template.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return template.execute(status -> action.get());
    }
}
