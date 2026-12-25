package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.CollectionPointApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.CollectionTemplateVO.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionRouteDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionRoutePointDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionRouteVersionDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionRouteMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionRoutePointMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionRouteVersionMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionTemplateRules.*;

@Service
@RequiredArgsConstructor
public class CollectionRouteService {
    private final CollectionRouteMapper routes;
    private final CollectionRouteVersionMapper versions;
    private final CollectionRoutePointMapper points;
    private final CollectionPointApi pointCatalog;
    private final CollectionTemplatePermissions permissions;
    private final CollectionTemplateSupport support;

    private record PointSnapshot(long producerId, Long servicePointId, int sequenceNo, String pointKey,
                                 String producerName, String pointName) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<RouteSummary> page(String projectText, Integer pageNo, Integer pageSize,
                                         Integer enabledValue, String nameValue) {
        long project = id(projectText, "项目编号");
        PageSpec page = CollectionTemplateRules.page(pageNo, pageSize, MAX_PAGE_SIZE);
        Integer enabled = enabled(enabledValue);
        String name = optionalText(nameValue, 128);
        long tenant = permissions.requireRouteRead(project);
        long total = routes.summaryCount(tenant, project, enabled, name);
        List<RouteSummary> rows = total == 0 || page.offset() >= total ? List.of()
                : routes.summaryPage(tenant, project, enabled, name, page.pageSize(), page.offset()).stream()
                .map(row -> new RouteSummary(Long.toString(row.id()), Long.toString(row.projectId()),
                        row.currentVersion(), Long.toString(row.currentVersionId()), row.enabled(),
                        row.name(), row.wasteType(), row.pointCount(), row.remark()))
                .toList();
        return new PageResult<>(rows, total);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public RouteDetail get(String projectText, String idText, String versionIdText) {
        long project = id(projectText, "项目编号");
        long routeId = id(idText, "线路编号");
        Long versionId = optionalId(versionIdText);
        long tenant = permissions.requireRouteRead(project);
        CollectionRouteDO root = routes.selectRoute(tenant, project, routeId);
        if (root == null) throw exception(NOT_FOUND);
        CollectionRouteVersionDO current = versions.selectByVersion(tenant, project, routeId, root.getCurrentVersion());
        if (current == null) throw new IllegalStateException("Current route version is missing");
        CollectionRouteVersionDO selected = versionId == null ? current
                : versions.selectByVersionId(tenant, project, routeId, versionId);
        if (selected == null) throw exception(NOT_FOUND);
        List<RoutePointView> routePoints = points.listByVersion(tenant, project, routeId, selected.getId()).stream()
                .map(point -> new RoutePointView(Long.toString(point.getProducerId()),
                        point.getServicePointId() == null ? null : Long.toString(point.getServicePointId()),
                        point.getSequenceNo(), point.getProducerNameSnapshot(), point.getServicePointNameSnapshot()))
                .toList();
        return new RouteDetail(Long.toString(root.getId()), Long.toString(selected.getId()), selected.getVersion(),
                selected.getEnabled(), selected.getRouteName(), selected.getWasteType(), selected.getRemark(),
                Long.toString(selected.getActorUserId()), utc(selected.getActedAt()), selected.getReason(),
                Long.toString(root.getProjectId()), root.getCurrentVersion(), Long.toString(current.getId()),
                root.getEnabled(), routePoints);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<RouteVersionSummary> versions(String projectText, String idText, Integer pageNo, Integer pageSize) {
        long project = id(projectText, "项目编号");
        long routeId = id(idText, "线路编号");
        PageSpec paging = CollectionTemplateRules.page(pageNo, pageSize, MAX_PAGE_SIZE);
        long tenant = permissions.requireRouteRead(project);
        if (routes.selectRoute(tenant, project, routeId) == null) throw exception(NOT_FOUND);
        Page<CollectionRouteVersionDO> result = versions.selectPage(
                new Page<>(paging.pageNo(), paging.pageSize()),
                Wrappers.<CollectionRouteVersionDO>lambdaQuery()
                        .eq(CollectionRouteVersionDO::getTenantId, tenant)
                        .eq(CollectionRouteVersionDO::getProjectId, project)
                        .eq(CollectionRouteVersionDO::getRouteId, routeId)
                        .orderByDesc(CollectionRouteVersionDO::getVersion));
        return new PageResult<>(result.getRecords().stream().map(this::summary).toList(), result.getTotal());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult create(RouteCreateCommand command) {
        command.rejectUnknown();
        long project = id(command.getProjectId(), "项目编号");
        String requestId = requestId(command.getRequestId());
        String name = requiredText(command.getName(), 128);
        String wasteType = wasteType(command.getWasteType());
        String remark = optionalText(command.getRemark(), 512);
        String reason = optionalText(command.getReason(), 512);
        List<NormalizedPoint> routePoints = normalize(command.getPoints());
        permissions.requireRouteWriteBeforeLock();
        long actor = permissions.actor();
        Map<String, Object> payload = payload(requestId, null, null, name, wasteType, remark, reason, routePoints);
        var context = support.lockProject(project, actor,
                () -> permissions.requireRouteWriteAfterLock(project));
        String digest = support.digest(context.tenant(), project, actor, "ROUTE_CREATE", payload);
        CollectionRouteVersionDO prior = versions.selectByRequest(context.tenant(), project, requestId);
        if (prior != null) return replay(prior, actor, digest);

        List<PointSnapshot> snapshots = resolveActive(project, routePoints);
        var now = support.nowUtc();
        CollectionRouteDO root = new CollectionRouteDO();
        root.setTenantId(context.tenant());
        root.setProjectId(project);
        root.setCurrentVersion(1);
        root.setEnabled(1);
        root.setCreator(Long.toString(actor));
        root.setUpdater(Long.toString(actor));
        routes.insert(root);
        CollectionRouteVersionDO version = insertVersion(context, project, root.getId(), 1, 1, requestId,
                digest, actor, now, reason, name, wasteType, remark);
        insertPoints(context.tenant(), project, root.getId(), version.getId(), snapshots);
        return result(root.getId(), version);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult update(RouteUpdateCommand command) {
        command.rejectUnknown();
        long project = id(command.getProjectId(), "项目编号");
        long routeId = id(command.getId(), "线路编号");
        int expected = positiveVersion(command.getExpectedVersion(), "预期版本");
        String requestId = requestId(command.getRequestId());
        String name = requiredText(command.getName(), 128);
        String wasteType = wasteType(command.getWasteType());
        String remark = optionalText(command.getRemark(), 512);
        String reason = requiredText(command.getReason(), 512);
        List<NormalizedPoint> routePoints = normalize(command.getPoints());
        permissions.requireRouteWriteBeforeLock();
        long actor = permissions.actor();
        Map<String, Object> payload = payload(requestId, routeId, expected, name, wasteType, remark, reason, routePoints);
        var context = support.lockProject(project, actor,
                () -> permissions.requireRouteWriteAfterLock(project));
        String digest = support.digest(context.tenant(), project, actor, "ROUTE_UPDATE", payload);
        CollectionRouteVersionDO prior = versions.selectByRequest(context.tenant(), project, requestId);
        if (prior != null) return replay(prior, actor, digest);

        CollectionRouteDO root = routes.lockRoute(context.tenant(), project, routeId);
        if (root == null) throw exception(NOT_FOUND);
        requireCurrent(root, expected, true);
        List<PointSnapshot> snapshots = resolveActive(project, routePoints);
        int next = expected + 1;
        if (next <= 0) throw exception(BAD_REQUEST);
        CollectionRouteVersionDO version = insertVersion(context, project, routeId, next, 1, requestId,
                digest, actor, support.nowUtc(), reason, name, wasteType, remark);
        if (routes.advance(context.tenant(), project, routeId, expected, next, 1, actor) != 1) {
            throw exception(BAD_REQUEST);
        }
        insertPoints(context.tenant(), project, routeId, version.getId(), snapshots);
        return result(routeId, version);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult setEnabled(EnabledCommand command) {
        command.rejectUnknown();
        long project = id(command.getProjectId(), "项目编号");
        long routeId = id(command.getId(), "线路编号");
        int expected = positiveVersion(command.getExpectedVersion(), "预期版本");
        if (command.getEnabled() == null || (command.getEnabled() != 0 && command.getEnabled() != 1)) {
            throw exception(BAD_REQUEST);
        }
        int targetEnabled = command.getEnabled();
        String requestId = requestId(command.getRequestId());
        String reason = requiredText(command.getReason(), 512);
        permissions.requireRouteWriteBeforeLock();
        long actor = permissions.actor();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("requestId", requestId);
        payload.put("id", Long.toString(routeId));
        payload.put("expectedVersion", expected);
        payload.put("enabled", targetEnabled);
        payload.put("reason", reason);
        var context = support.lockProject(project, actor,
                () -> permissions.requireRouteWriteAfterLock(project));
        String digest = support.digest(context.tenant(), project, actor, "ROUTE_ENABLED", payload);
        CollectionRouteVersionDO prior = versions.selectByRequest(context.tenant(), project, requestId);
        if (prior != null) return replay(prior, actor, digest);

        CollectionRouteDO root = routes.lockRoute(context.tenant(), project, routeId);
        if (root == null) throw exception(NOT_FOUND);
        requireCurrent(root, expected, false);
        if (root.getEnabled() == targetEnabled) throw exception(BAD_REQUEST);
        CollectionRouteVersionDO current = versions.selectByVersion(context.tenant(), project, routeId,
                root.getCurrentVersion());
        if (current == null) throw new IllegalStateException("Current route version is missing");
        List<CollectionRoutePointDO> oldPoints = points.listByVersion(context.tenant(), project, routeId, current.getId());
        if (oldPoints.isEmpty() || oldPoints.size() > MAX_POINTS) {
            throw new IllegalStateException("Current route points are invalid");
        }
        List<PointSnapshot> snapshots = new ArrayList<>();
        if (targetEnabled == 1) {
            for (CollectionRoutePointDO point : oldPoints) {
                CollectionPointApi.Snapshot snapshot = pointCatalog.requireActive(project, point.getProducerId(),
                        point.getServicePointId());
                snapshots.add(new PointSnapshot(point.getProducerId(), point.getServicePointId(),
                        point.getSequenceNo(), point.getPointKey(), snapshot.producerName(), snapshot.pointName()));
            }
        } else {
            for (CollectionRoutePointDO point : oldPoints) {
                snapshots.add(new PointSnapshot(point.getProducerId(), point.getServicePointId(),
                        point.getSequenceNo(), point.getPointKey(), point.getProducerNameSnapshot(),
                        point.getServicePointNameSnapshot()));
            }
        }
        int next = expected + 1;
        if (next <= 0) throw exception(BAD_REQUEST);
        CollectionRouteVersionDO version = insertVersion(context, project, routeId, next, targetEnabled,
                requestId, digest, actor, support.nowUtc(), reason, current.getRouteName(),
                current.getWasteType(), current.getRemark());
        if (routes.advance(context.tenant(), project, routeId, expected, next, targetEnabled, actor) != 1) {
            throw exception(BAD_REQUEST);
        }
        insertPoints(context.tenant(), project, routeId, version.getId(), snapshots);
        return result(routeId, version);
    }

    private void requireCurrent(CollectionRouteDO root, int expected, boolean mustEnabled) {
        if (root.getCurrentVersion() != expected) throw exception(BAD_REQUEST);
        if (mustEnabled && root.getEnabled() != 1) throw exception(BAD_REQUEST);
    }

    private List<NormalizedPoint> normalize(List<PointInput> inputs) {
        if (inputs == null) throw exception(BAD_REQUEST);
        List<PointSpec> specs = new ArrayList<>(inputs.size());
        for (PointInput input : inputs) {
            if (input == null) throw exception(BAD_REQUEST);
            specs.add(new PointSpec(id(input.getProducerId(), "责任主体编号"),
                    optionalId(input.getServicePointId()), input.getSequenceNo()));
        }
        return normalizePoints(specs);
    }

    private List<PointSnapshot> resolveActive(long project, List<NormalizedPoint> routePoints) {
        List<PointSnapshot> result = new ArrayList<>(routePoints.size());
        for (NormalizedPoint point : routePoints) {
            CollectionPointApi.Snapshot snapshot = pointCatalog.requireActive(project, point.producerId(),
                    point.servicePointId());
            result.add(new PointSnapshot(point.producerId(), point.servicePointId(), point.sequenceNo(),
                    point.pointKey(), snapshot.producerName(), snapshot.pointName()));
        }
        return result;
    }

    private Map<String, Object> payload(String requestId, Long routeId, Integer expectedVersion, String name,
                                       String wasteType, String remark, String reason,
                                       List<NormalizedPoint> routePoints) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("requestId", requestId);
        payload.put("id", routeId == null ? null : Long.toString(routeId));
        payload.put("expectedVersion", expectedVersion);
        payload.put("name", name);
        payload.put("wasteType", wasteType);
        payload.put("remark", remark);
        payload.put("reason", reason);
        List<List<Object>> canonicalPoints = new ArrayList<>();
        for (NormalizedPoint point : routePoints) {
            List<Object> item = new ArrayList<>();
            item.add(Long.toString(point.producerId()));
            item.add(point.servicePointId() == null ? null : Long.toString(point.servicePointId()));
            item.add(point.sequenceNo());
            canonicalPoints.add(item);
        }
        payload.put("points", canonicalPoints);
        return payload;
    }

    private VersionResult replay(CollectionRouteVersionDO prior, long actor, String digest) {
        if (prior.getActorUserId() != actor || !prior.getRequestSha256().equals(digest)) {
            throw exception(BAD_REQUEST);
        }
        return result(prior.getRouteId(), prior);
    }

    private CollectionRouteVersionDO insertVersion(CollectionTemplateSupport.Context context, long project,
                                                   long routeId, int version, int enabled, String requestId,
                                                   String digest, long actor, java.time.LocalDateTime actedAt,
                                                   String reason, String name, String wasteType, String remark) {
        CollectionRouteVersionDO row = new CollectionRouteVersionDO();
        row.setTenantId(context.tenant());
        row.setProjectId(project);
        row.setRouteId(routeId);
        row.setVersion(version);
        row.setEnabled(enabled);
        row.setRequestId(requestId);
        row.setRequestSha256(digest);
        row.setActorUserId(actor);
        row.setActedAt(actedAt);
        row.setReason(reason);
        row.setRouteName(name);
        row.setWasteType(wasteType);
        row.setRemark(remark);
        row.setCreator(Long.toString(actor));
        row.setUpdater(Long.toString(actor));
        versions.insert(row);
        return row;
    }

    private void insertPoints(long tenant, long project, long routeId, long versionId,
                              List<PointSnapshot> snapshots) {
        for (PointSnapshot snapshot : snapshots) {
            CollectionRoutePointDO row = new CollectionRoutePointDO();
            row.setTenantId(tenant);
            row.setProjectId(project);
            row.setRouteId(routeId);
            row.setRouteVersionId(versionId);
            row.setPointKey(snapshot.pointKey());
            row.setProducerId(snapshot.producerId());
            row.setServicePointId(snapshot.servicePointId());
            row.setProducerNameSnapshot(snapshot.producerName());
            row.setServicePointNameSnapshot(snapshot.pointName());
            row.setSequenceNo(snapshot.sequenceNo());
            points.insert(row);
        }
    }

    private VersionResult result(long routeId, CollectionRouteVersionDO version) {
        return new VersionResult(Long.toString(routeId), Long.toString(version.getId()), version.getVersion(),
                version.getEnabled());
    }

    private RouteVersionSummary summary(CollectionRouteVersionDO row) {
        return new RouteVersionSummary(Long.toString(row.getRouteId()), Long.toString(row.getId()), row.getVersion(),
                row.getEnabled(), row.getRouteName(), row.getWasteType(), row.getRemark(),
                Long.toString(row.getActorUserId()), utc(row.getActedAt()), row.getReason());
    }

    private static String utc(java.time.LocalDateTime value) {
        return value.toInstant(ZoneOffset.UTC).toString();
    }
}
