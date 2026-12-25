package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.CollectionPointApi;
import cn.iocoder.yudao.module.sanitation.device.api.CollectionVehicleApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.CollectionTemplateVO.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionTemplateRules.*;

@Service
@RequiredArgsConstructor
public class CollectionScheduleService {
    private final CollectionScheduleMapper schedules;
    private final CollectionScheduleVersionMapper versions;
    private final CollectionRouteMapper routes;
    private final CollectionRouteVersionMapper routeVersions;
    private final CollectionRoutePointMapper routePoints;
    private final CollectionPointApi pointCatalog;
    private final CollectionVehicleApi vehicles;
    private final CollectionTemplatePermissions permissions;
    private final CollectionTemplateSupport support;

    private record Values(String action, String requestId, Long scheduleId, Integer expectedVersion,
                          String name, long routeId, long routeVersionId, long vehicleId, int weekMask,
                          LocalDate validFrom, LocalDate validTo, TimeSpec time, String remark, String reason) {}

    private record Binding(long routeId, long routeVersionId, long vehicleId, int weekMask,
                           LocalDate validFrom, LocalDate validTo, TimeSpec time) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<ScheduleSummary> page(String projectText, Integer pageNo, Integer pageSize,
                                            Integer enabledValue, String nameValue) {
        long project = id(projectText, "项目编号");
        PageSpec page = CollectionTemplateRules.page(pageNo, pageSize, MAX_PAGE_SIZE);
        Integer enabled = enabled(enabledValue);
        String name = optionalText(nameValue, 128);
        long tenant = permissions.requireScheduleRead(project);
        long total = schedules.summaryCount(tenant, project, enabled, name);
        List<ScheduleSummary> rows = total == 0 || page.offset() >= total ? List.of()
                : schedules.summaryPage(tenant, project, enabled, name, page.pageSize(), page.offset()).stream()
                .map(row -> new ScheduleSummary(Long.toString(row.id()), Long.toString(row.projectId()),
                        row.currentVersion(), Long.toString(row.currentVersionId()), row.enabled(), row.name(),
                        Long.toString(row.routeId()), Long.toString(row.routeVersionId()), row.routeName(),
                        row.wasteType(), Long.toString(row.vehicleId()), row.weekMask(), row.validFrom().toString(),
                        row.validTo() == null ? null : row.validTo().toString(), timeLabel(row.startMinute()), timeLabel(row.endMinute()),
                        row.endDayOffset(), row.remark()))
                .toList();
        return new PageResult<>(rows, total);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ScheduleDetail get(String projectText, String idText, String versionIdText) {
        long project = id(projectText, "项目编号");
        long scheduleId = id(idText, "班次编号");
        Long versionId = optionalId(versionIdText);
        long tenant = permissions.requireScheduleRead(project);
        CollectionScheduleDO root = schedules.selectSchedule(tenant, project, scheduleId);
        if (root == null) throw exception(NOT_FOUND);
        CollectionScheduleVersionDO current = versions.selectByVersion(tenant, project, scheduleId,
                root.getCurrentVersion());
        if (current == null) throw new IllegalStateException("Current schedule version is missing");
        CollectionScheduleVersionDO selected = versionId == null ? current
                : versions.selectByVersionId(tenant, project, scheduleId, versionId);
        if (selected == null) throw exception(NOT_FOUND);
        CollectionRouteVersionDO routeVersion = routeVersions.selectByVersionId(tenant, project,
                selected.getRouteId(), selected.getRouteVersionId());
        if (routeVersion == null) throw new IllegalStateException("Bound route version is missing");
        return detail(root, current, selected, routeVersion);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<ScheduleVersionSummary> versions(String projectText, String idText, Integer pageNo,
                                                       Integer pageSize) {
        long project = id(projectText, "项目编号");
        long scheduleId = id(idText, "班次编号");
        PageSpec paging = CollectionTemplateRules.page(pageNo, pageSize, MAX_PAGE_SIZE);
        long tenant = permissions.requireScheduleRead(project);
        if (schedules.selectSchedule(tenant, project, scheduleId) == null) throw exception(NOT_FOUND);
        Page<CollectionScheduleVersionDO> result = versions.selectPage(
                new Page<>(paging.pageNo(), paging.pageSize()),
                Wrappers.<CollectionScheduleVersionDO>lambdaQuery()
                        .eq(CollectionScheduleVersionDO::getTenantId, tenant)
                        .eq(CollectionScheduleVersionDO::getProjectId, project)
                        .eq(CollectionScheduleVersionDO::getScheduleId, scheduleId)
                        .orderByDesc(CollectionScheduleVersionDO::getVersion));
        Map<Long, CollectionRouteVersionDO> routeCache = new HashMap<>();
        List<ScheduleVersionSummary> rows = new ArrayList<>();
        for (CollectionScheduleVersionDO row : result.getRecords()) {
            CollectionRouteVersionDO routeVersion = routeCache.computeIfAbsent(row.getRouteVersionId(),
                    ignored -> {
                        CollectionRouteVersionDO found = routeVersions.selectByVersionId(tenant, project,
                                row.getRouteId(), row.getRouteVersionId());
                        if (found == null) throw new IllegalStateException("Bound route version is missing");
                        return found;
                    });
            rows.add(summary(row, routeVersion));
        }
        return new PageResult<>(rows, result.getTotal());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult create(ScheduleCreateCommand command) {
        command.rejectUnknown();
        Values values = values(command, null, null, "SCHEDULE_CREATE", false);
        long project = id(command.getProjectId(), "项目编号");
        permissions.requireScheduleWriteBeforeLock();
        long actor = permissions.actor();
        Map<String, Object> payload = payload(values);
        var context = support.lockProject(project, actor,
                () -> permissions.requireScheduleWriteAfterLock(project));
        String digest = support.digest(context.tenant(), project, actor, values.action(), payload);
        CollectionScheduleVersionDO prior = versions.selectByRequest(context.tenant(), project, values.requestId());
        if (prior != null) return replay(prior, actor, digest);

        validateBinding(context, project, values, null);
        CollectionScheduleDO root = new CollectionScheduleDO();
        root.setTenantId(context.tenant());
        root.setProjectId(project);
        root.setCurrentVersion(1);
        root.setEnabled(1);
        root.setCreator(Long.toString(actor));
        root.setUpdater(Long.toString(actor));
        schedules.insert(root);
        CollectionScheduleVersionDO version = insertVersion(context, project, root.getId(), 1, 1, values,
                digest, actor, support.nowUtc());
        return result(root.getId(), version);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult update(ScheduleUpdateCommand command) {
        command.rejectUnknown();
        long project = id(command.getProjectId(), "项目编号");
        long scheduleId = id(command.getId(), "班次编号");
        int expected = positiveVersion(command.getExpectedVersion(), "预期版本");
        Values values = values(command, scheduleId, expected, "SCHEDULE_UPDATE", true);
        permissions.requireScheduleWriteBeforeLock();
        long actor = permissions.actor();
        var context = support.lockProject(project, actor,
                () -> permissions.requireScheduleWriteAfterLock(project));
        String digest = support.digest(context.tenant(), project, actor, values.action(), payload(values));
        CollectionScheduleVersionDO prior = versions.selectByRequest(context.tenant(), project, values.requestId());
        if (prior != null) return replay(prior, actor, digest);

        CollectionScheduleDO root = schedules.lockSchedule(context.tenant(), project, scheduleId);
        if (root == null) throw exception(NOT_FOUND);
        requireCurrent(root, expected, true);
        CollectionScheduleVersionDO current = versions.selectByVersion(context.tenant(), project, scheduleId,
                root.getCurrentVersion());
        if (current == null) throw new IllegalStateException("Current schedule version is missing");
        validateBinding(context, project, values, current.getVehicleId());
        int next = expected + 1;
        if (next <= 0) throw exception(BAD_REQUEST);
        CollectionScheduleVersionDO version = insertVersion(context, project, scheduleId, next, 1, values,
                digest, actor, support.nowUtc());
        if (schedules.advance(context.tenant(), project, scheduleId, expected, next, 1, actor) != 1) {
            throw exception(BAD_REQUEST);
        }
        return result(scheduleId, version);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult setEnabled(EnabledCommand command) {
        command.rejectUnknown();
        long project = id(command.getProjectId(), "项目编号");
        long scheduleId = id(command.getId(), "班次编号");
        int expected = positiveVersion(command.getExpectedVersion(), "预期版本");
        if (command.getEnabled() == null || (command.getEnabled() != 0 && command.getEnabled() != 1)) {
            throw exception(BAD_REQUEST);
        }
        int targetEnabled = command.getEnabled();
        String requestId = requestId(command.getRequestId());
        String reason = requiredText(command.getReason(), 512);
        permissions.requireScheduleWriteBeforeLock();
        long actor = permissions.actor();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("requestId", requestId);
        payload.put("id", Long.toString(scheduleId));
        payload.put("expectedVersion", expected);
        payload.put("enabled", targetEnabled);
        payload.put("reason", reason);
        var context = support.lockProject(project, actor,
                () -> permissions.requireScheduleWriteAfterLock(project));
        String digest = support.digest(context.tenant(), project, actor, "SCHEDULE_ENABLED", payload);
        CollectionScheduleVersionDO prior = versions.selectByRequest(context.tenant(), project, requestId);
        if (prior != null) return replay(prior, actor, digest);

        CollectionScheduleDO root = schedules.lockSchedule(context.tenant(), project, scheduleId);
        if (root == null) throw exception(NOT_FOUND);
        requireCurrent(root, expected, false);
        if (root.getEnabled() == targetEnabled) throw exception(BAD_REQUEST);
        CollectionScheduleVersionDO current = versions.selectByVersion(context.tenant(), project, scheduleId,
                root.getCurrentVersion());
        if (current == null) throw new IllegalStateException("Current schedule version is missing");
        Values values = new Values("SCHEDULE_ENABLED", requestId, scheduleId, expected, current.getScheduleName(),
                current.getRouteId(), current.getRouteVersionId(), current.getVehicleId(), current.getWeekMask(),
                current.getValidFrom(), current.getValidTo(), new TimeSpec(current.getStartMinute(),
                current.getEndMinute(), current.getEndDayOffset()), current.getRemark(), reason);
        if (targetEnabled == 1) {
            validateBinding(context, project, values, current.getVehicleId());
        }
        int next = expected + 1;
        if (next <= 0) throw exception(BAD_REQUEST);
        CollectionScheduleVersionDO version = insertVersion(context, project, scheduleId, next, targetEnabled,
                values, digest, actor, support.nowUtc());
        if (schedules.advance(context.tenant(), project, scheduleId, expected, next, targetEnabled, actor) != 1) {
            throw exception(BAD_REQUEST);
        }
        return result(scheduleId, version);
    }

    private Values values(ScheduleCreateCommand command, Long scheduleId, Integer expectedVersion,
                          String action, boolean reasonRequired) {
        String requestId = requestId(command.getRequestId());
        String name = requiredText(command.getName(), 128);
        long routeId = id(command.getRouteId(), "线路编号");
        long routeVersionId = id(command.getRouteVersionId(), "线路版本编号");
        long vehicleId = id(command.getVehicleId(), "车辆编号");
        int weekMask = weekMask(command.getWeekMask());
        LocalDate validFrom = date(command.getValidFrom(), "生效日期");
        LocalDate validTo = optionalDate(command.getValidTo());
        if (validTo != null && validTo.isBefore(validFrom)) throw exception(BAD_REQUEST);
        TimeSpec time = time(command.getStartTime(), command.getEndTime(), command.getEndDayOffset());
        window(validFrom, time.startMinute(), time.endMinute(), time.endDayOffset());
        if (validTo != null) {
            window(validTo, time.startMinute(), time.endMinute(), time.endDayOffset());
        }
        String remark = optionalText(command.getRemark(), 512);
        String reason = reasonRequired ? requiredText(command.getReason(), 512)
                : optionalText(command.getReason(), 512);
        return new Values(action, requestId, scheduleId, expectedVersion, name, routeId, routeVersionId,
                vehicleId, weekMask, validFrom, validTo, time, remark, reason);
    }

    private void validateBinding(CollectionTemplateSupport.Context context, long project, Values values,
                                 Long oldVehicleId) {
        CollectionRouteDO route = routes.selectRoute(context.tenant(), project, values.routeId());
        if (route == null) throw exception(NOT_FOUND);
        if (route.getEnabled() != 1) throw exception(BAD_REQUEST);
        CollectionRouteVersionDO routeVersion = routeVersions.selectByVersionId(context.tenant(), project,
                values.routeId(), values.routeVersionId());
        if (routeVersion == null) throw exception(NOT_FOUND);
        if (routeVersion.getEnabled() != 1) throw exception(BAD_REQUEST);
        List<CollectionRoutePointDO> points = routePoints.listByVersion(context.tenant(), project,
                values.routeId(), values.routeVersionId());
        if (points.isEmpty() || points.size() > MAX_POINTS) {
            throw new IllegalStateException("Bound route points are invalid");
        }
        for (int index = 0; index < points.size(); index++) {
            if (points.get(index).getSequenceNo() != index + 1) {
                throw new IllegalStateException("Bound route points are not contiguous");
            }
        }
        SortedSet<Long> vehicleIds = new TreeSet<>();
        vehicleIds.add(values.vehicleId());
        if (oldVehicleId != null) vehicleIds.add(oldVehicleId);
        CollectionVehicleApi.Snapshot target = null;
        for (long vehicleId : vehicleIds) {
            if (vehicleId == values.vehicleId()) {
                target = vehicles.lockCurrent(project, vehicleId);
            } else {
                vehicles.lockAssignedTaskVehicle(project, vehicleId);
            }
        }
        if (target == null || !target.wasteType().equals(routeVersion.getWasteType())) {
            throw exception(BAD_REQUEST);
        }
        for (CollectionRoutePointDO point : points) {
            pointCatalog.requireActive(project, point.getProducerId(), point.getServicePointId());
        }
    }

    private void requireCurrent(CollectionScheduleDO root, int expected, boolean mustEnabled) {
        if (root.getCurrentVersion() != expected) throw exception(BAD_REQUEST);
        if (mustEnabled && root.getEnabled() != 1) throw exception(BAD_REQUEST);
    }

    private Map<String, Object> payload(Values values) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("requestId", values.requestId());
        payload.put("id", values.scheduleId() == null ? null : Long.toString(values.scheduleId()));
        payload.put("expectedVersion", values.expectedVersion());
        payload.put("name", values.name());
        payload.put("routeId", Long.toString(values.routeId()));
        payload.put("routeVersionId", Long.toString(values.routeVersionId()));
        payload.put("vehicleId", Long.toString(values.vehicleId()));
        payload.put("weekMask", values.weekMask());
        payload.put("validFrom", values.validFrom().toString());
        payload.put("validTo", values.validTo() == null ? null : values.validTo().toString());
        payload.put("startMinute", values.time().startMinute());
        payload.put("endMinute", values.time().endMinute());
        payload.put("endDayOffset", values.time().endDayOffset());
        payload.put("remark", values.remark());
        payload.put("reason", values.reason());
        return payload;
    }

    private VersionResult replay(CollectionScheduleVersionDO prior, long actor, String digest) {
        if (prior.getActorUserId() != actor || !prior.getRequestSha256().equals(digest)) {
            throw exception(BAD_REQUEST);
        }
        return result(prior.getScheduleId(), prior);
    }

    private CollectionScheduleVersionDO insertVersion(CollectionTemplateSupport.Context context, long project,
                                                      long scheduleId, int version, int enabled, Values values,
                                                      String digest, long actor, LocalDateTime actedAt) {
        CollectionScheduleVersionDO row = new CollectionScheduleVersionDO();
        row.setTenantId(context.tenant());
        row.setProjectId(project);
        row.setScheduleId(scheduleId);
        row.setVersion(version);
        row.setEnabled(enabled);
        row.setRequestId(values.requestId());
        row.setRequestSha256(digest);
        row.setActorUserId(actor);
        row.setActedAt(actedAt);
        row.setReason(values.reason());
        row.setScheduleName(values.name());
        row.setRouteId(values.routeId());
        row.setRouteVersionId(values.routeVersionId());
        row.setVehicleId(values.vehicleId());
        row.setWeekMask(values.weekMask());
        row.setValidFrom(values.validFrom());
        row.setValidTo(values.validTo());
        row.setStartMinute(values.time().startMinute());
        row.setEndMinute(values.time().endMinute());
        row.setEndDayOffset(values.time().endDayOffset());
        row.setRemark(values.remark());
        row.setCreator(Long.toString(actor));
        row.setUpdater(Long.toString(actor));
        versions.insert(row);
        return row;
    }

    private VersionResult result(long scheduleId, CollectionScheduleVersionDO version) {
        return new VersionResult(Long.toString(scheduleId), Long.toString(version.getId()), version.getVersion(),
                version.getEnabled());
    }

    private ScheduleVersionSummary summary(CollectionScheduleVersionDO row, CollectionRouteVersionDO routeVersion) {
        return new ScheduleVersionSummary(Long.toString(row.getScheduleId()), Long.toString(row.getId()),
                row.getVersion(), row.getEnabled(), row.getScheduleName(), Long.toString(row.getRouteId()),
                Long.toString(row.getRouteVersionId()), routeVersion.getRouteName(), routeVersion.getWasteType(),
                Long.toString(row.getVehicleId()), row.getWeekMask(), row.getValidFrom().toString(),
                row.getValidTo() == null ? null : row.getValidTo().toString(),
                timeLabel(row.getStartMinute()), timeLabel(row.getEndMinute()), row.getEndDayOffset(), row.getRemark(),
                Long.toString(row.getActorUserId()), utc(row.getActedAt()), row.getReason());
    }

    private ScheduleDetail detail(CollectionScheduleDO root, CollectionScheduleVersionDO current,
                                  CollectionScheduleVersionDO selected, CollectionRouteVersionDO routeVersion) {
        return new ScheduleDetail(Long.toString(root.getId()), Long.toString(selected.getId()), selected.getVersion(),
                selected.getEnabled(), selected.getScheduleName(), Long.toString(selected.getRouteId()),
                Long.toString(selected.getRouteVersionId()), routeVersion.getRouteName(), routeVersion.getWasteType(),
                Long.toString(selected.getVehicleId()), selected.getWeekMask(), selected.getValidFrom().toString(),
                selected.getValidTo() == null ? null : selected.getValidTo().toString(),
                timeLabel(selected.getStartMinute()), timeLabel(selected.getEndMinute()),
                selected.getEndDayOffset(), selected.getRemark(), Long.toString(selected.getActorUserId()),
                utc(selected.getActedAt()), selected.getReason(), Long.toString(root.getProjectId()),
                root.getCurrentVersion(), Long.toString(current.getId()), root.getEnabled());
    }

    private static String utc(LocalDateTime value) {
        return value.toInstant(ZoneOffset.UTC).toString();
    }
}
