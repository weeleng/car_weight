package cn.iocoder.yudao.module.sanitation.base.service.location;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.location.ProducerLocationVersionDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.location.ServicePointLocationVersionDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.location.ProducerLocationVersionMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.location.ServicePointLocationVersionMapper;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.location.vo.SpatialLocationVO.*;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint.ServicePointMapper;
import cn.iocoder.yudao.module.sanitation.base.service.location.SpatialLocationRules.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class SpatialLocationService {
    private final ProducerMapper producers;
    private final ServicePointMapper servicePoints;
    private final ProjectMapper projects;
    private final ProjectAccessApi access;
    private final SpatialLocationPermissions permissions;
    private final ProducerLocationVersionMapper producerLocations;
    private final ServicePointLocationVersionMapper servicePointLocations;
    private final boolean mapPickEnabled;

    public SpatialLocationService(ProducerMapper producers, ServicePointMapper servicePoints,
                                  ProjectMapper projects, ProjectAccessApi access,
                                  SpatialLocationPermissions permissions,
                                  ProducerLocationVersionMapper producerLocations,
                                  ServicePointLocationVersionMapper servicePointLocations,
                                  @Value("${sanitation.spatial.map-pick-enabled:false}") boolean mapPickEnabled) {
        this.producers = producers;
        this.servicePoints = servicePoints;
        this.projects = projects;
        this.access = access;
        this.permissions = permissions;
        this.producerLocations = producerLocations;
        this.servicePointLocations = servicePointLocations;
        this.mapPickEnabled = mapPickEnabled;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<LocationView> page(PageArgs input) {
        PageArgs query = SpatialLocationRules.normalizePage(input);
        long tenant = permissions.requireRead(query.projectId(), query.type());
        long offset = (long) (query.pageNo() - 1) * query.pageSize();
        String pattern = SpatialLocationRules.likePattern(query.name());
        if (query.type() == ObjectType.PRODUCER) {
            long total = producerLocations.count(tenant, query.projectId(), query.archiveStatus(), pattern);
            List<LocationView> rows = total == 0 || offset >= total ? List.of()
                    : producerLocations.page(tenant, query.projectId(), query.archiveStatus(), pattern,
                    query.pageSize(), offset).stream().map(this::producerView).toList();
            return new PageResult<>(rows, total);
        }
        long total = servicePointLocations.count(tenant, query.projectId(), query.archiveStatus(), pattern);
        List<LocationView> rows = total == 0 || offset >= total ? List.of()
                : servicePointLocations.page(tenant, query.projectId(), query.archiveStatus(), pattern,
                query.pageSize(), offset).stream().map(this::servicePointView).toList();
        return new PageResult<>(rows, total);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public LocationView get(KeyArgs input) {
        KeyArgs key = SpatialLocationRules.normalizeKey(input);
        long tenant = permissions.requireRead(key.projectId(), key.type());
        if (key.type() == ObjectType.PRODUCER) {
            ProducerLocationVersionMapper.LocationRow row = producerLocations.byId(tenant, key.projectId(), key.producerId());
            if (row == null) throw exception(FORBIDDEN);
            return producerView(row);
        }
        ServicePointLocationVersionMapper.LocationRow row = servicePointLocations.byId(tenant, key.projectId(),
                key.producerId(), key.servicePointId());
        if (row == null) throw exception(FORBIDDEN);
        return servicePointView(row);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<VersionView> history(HistoryArgs input) {
        HistoryArgs query = SpatialLocationRules.normalizeHistory(input);
        KeyArgs key = query.key();
        long tenant = permissions.requireRead(key.projectId(), key.type());
        Object master = key.type() == ObjectType.PRODUCER
                ? producerLocations.byId(tenant, key.projectId(), key.producerId())
                : servicePointLocations.byId(tenant, key.projectId(), key.producerId(), key.servicePointId());
        if (master == null) throw exception(FORBIDDEN);
        long offset = (long) (query.pageNo() - 1) * query.pageSize();
        if (key.type() == ObjectType.PRODUCER) {
            long total = producerLocations.historyCount(tenant, key.projectId(), key.producerId());
            List<VersionView> rows = total == 0 || offset >= total ? List.of()
                    : producerLocations.history(tenant, key.projectId(), key.producerId(), query.pageSize(), offset)
                    .stream().map(this::producerVersion).toList();
            return new PageResult<>(rows, total);
        }
        long total = servicePointLocations.historyCount(tenant, key.projectId(), key.producerId(), key.servicePointId());
        List<VersionView> rows = total == 0 || offset >= total ? List.of()
                : servicePointLocations.history(tenant, key.projectId(), key.producerId(), key.servicePointId(),
                query.pageSize(), offset).stream().map(this::servicePointVersion).toList();
        return new PageResult<>(rows, total);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<LocationView> resolve(ResolveArgs input) {
        ResolveArgs query = SpatialLocationRules.normalizeResolve(input);
        Set<ObjectType> types = new HashSet<>();
        for (KeyArgs object : query.objects()) types.add(object.type());
        long tenant = permissions.requireResolve(query.projectId(), types);
        Map<String, LocationView> resolved = new HashMap<>();

        List<Long> producerIds = query.objects().stream().filter(object -> object.type() == ObjectType.PRODUCER)
                .map(KeyArgs::producerId).distinct().toList();
        if (!producerIds.isEmpty()) {
            Map<Long, ProducerLocationVersionMapper.LocationRow> rows = new HashMap<>();
            for (ProducerLocationVersionMapper.LocationRow row : producerLocations.resolve(tenant, query.projectId(), producerIds)) {
                rows.put(row.producerId(), row);
            }
            for (KeyArgs object : query.objects()) {
                if (object.type() != ObjectType.PRODUCER) continue;
                ProducerLocationVersionMapper.LocationRow row = rows.get(object.producerId());
                if (row == null) throw exception(FORBIDDEN);
                resolved.put(identity(object), producerView(row));
            }
        }

        List<Long> servicePointIds = query.objects().stream()
                .filter(object -> object.type() == ObjectType.SERVICE_POINT)
                .map(KeyArgs::servicePointId).distinct().toList();
        if (!servicePointIds.isEmpty()) {
            Map<Long, ServicePointLocationVersionMapper.LocationRow> rows = new HashMap<>();
            for (ServicePointLocationVersionMapper.LocationRow row : servicePointLocations.resolve(tenant, query.projectId(), servicePointIds)) {
                rows.put(row.servicePointId(), row);
            }
            for (KeyArgs object : query.objects()) {
                if (object.type() != ObjectType.SERVICE_POINT) continue;
                ServicePointLocationVersionMapper.LocationRow row = rows.get(object.servicePointId());
                if (row == null || object.producerId() != row.producerId()) throw exception(FORBIDDEN);
                resolved.put(identity(object), servicePointView(row));
            }
        }
        List<LocationView> result = new ArrayList<>(query.objects().size());
        for (KeyArgs object : query.objects()) {
            LocationView view = resolved.get(identity(object));
            if (view == null) throw exception(FORBIDDEN);
            result.add(view);
        }
        return List.copyOf(result);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult save(SaveArgs input) {
        SaveArgs command = SpatialLocationRules.normalizeSave(input);
        long tenant = permissions.requireWriteBeforeLock(command.projectId(), command.type());
        long actor = permissions.actor();
        access.lockProject(command.projectId());
        flushAuthorizationCache(command.type());
        long afterTenant = permissions.requireWriteAfterLock(command.projectId(), command.type());
        long afterActor = permissions.actor();
        if (afterTenant != tenant || afterActor != actor) throw exception(FORBIDDEN);
        if (command.type() == ObjectType.PRODUCER) return saveProducer(command, afterTenant, actor);
        return saveServicePoint(command, afterTenant, actor);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult withdraw(WithdrawArgs input) {
        WithdrawArgs command = SpatialLocationRules.normalizeWithdraw(input);
        long tenant = permissions.requireWriteBeforeLock(command.projectId(), command.type());
        long actor = permissions.actor();
        access.lockProject(command.projectId());
        flushAuthorizationCache(command.type());
        long afterTenant = permissions.requireWriteAfterLock(command.projectId(), command.type());
        long afterActor = permissions.actor();
        if (afterTenant != tenant || afterActor != actor) throw exception(FORBIDDEN);
        if (command.type() == ObjectType.PRODUCER) return withdrawProducer(command, afterTenant, actor);
        return withdrawServicePoint(command, afterTenant, actor);
    }

    private VersionResult saveProducer(SaveArgs command, long tenant, long actor) {
        ProducerDO master = lockProducer(tenant, command.projectId(), command.producerId());
        if (command.sourceKind() == SourceKind.MAP_PICK && !mapPickEnabled) throw exception(FORBIDDEN);
        String digest = SpatialLocationRules.digest(command, actor);
        ProducerLocationVersionDO prior = producerLocations.selectByRequest(tenant, command.projectId(), command.requestId());
        if (prior != null) return replayProducer(prior, actor, digest);
        ProducerLocationVersionDO latest = producerLocations.latest(tenant, command.projectId(), command.producerId());
        int current = latest == null ? 0 : latest.getVersion();
        if (command.expectedVersion() != current) throw exception(BAD_REQUEST);
        ProducerLocationVersionDO row = new ProducerLocationVersionDO();
        row.setTenantId(tenant);
        row.setProjectId(command.projectId());
        row.setProducerId(command.producerId());
        row.setVersion(nextVersion(current));
        row.setPositionStatus(1);
        row.setLongitude(command.longitude());
        row.setLatitude(command.latitude());
        row.setCoordinateSystem(command.coordinateSystem().code());
        row.setSourceKind(command.sourceKind().code());
        row.setSourceProvider(command.sourceProvider().name());
        row.setSourceReference(command.sourceReference());
        row.setAccuracyM(command.accuracyM());
        row.setObjectNameSnapshot(master.getProducerName());
        row.setAddressSnapshot(master.getAddress());
        row.setActorUserId(actor);
        row.setActedAt(projects.databaseTime());
        row.setReason(command.reason());
        row.setRequestId(command.requestId());
        row.setRequestSha256(digest);
        producerLocations.insert(row);
        return producerResult(row);
    }

    private VersionResult saveServicePoint(SaveArgs command, long tenant, long actor) {
        ServicePointDO master = lockServicePoint(tenant, command.projectId(), command.producerId(), command.servicePointId());
        if (command.sourceKind() == SourceKind.MAP_PICK && !mapPickEnabled) throw exception(FORBIDDEN);
        String digest = SpatialLocationRules.digest(command, actor);
        ServicePointLocationVersionDO prior = servicePointLocations.selectByRequest(tenant, command.projectId(),
                command.requestId());
        if (prior != null) return replayServicePoint(prior, actor, digest);
        ServicePointLocationVersionDO latest = servicePointLocations.latest(tenant, command.projectId(),
                command.producerId(), command.servicePointId());
        int current = latest == null ? 0 : latest.getVersion();
        if (command.expectedVersion() != current) throw exception(BAD_REQUEST);
        ServicePointLocationVersionDO row = new ServicePointLocationVersionDO();
        row.setTenantId(tenant);
        row.setProjectId(command.projectId());
        row.setProducerId(command.producerId());
        row.setServicePointId(command.servicePointId());
        row.setVersion(nextVersion(current));
        row.setPositionStatus(1);
        row.setLongitude(command.longitude());
        row.setLatitude(command.latitude());
        row.setCoordinateSystem(command.coordinateSystem().code());
        row.setSourceKind(command.sourceKind().code());
        row.setSourceProvider(command.sourceProvider().name());
        row.setSourceReference(command.sourceReference());
        row.setAccuracyM(command.accuracyM());
        row.setObjectNameSnapshot(master.getPointName());
        row.setAddressSnapshot(master.getAddress());
        row.setActorUserId(actor);
        row.setActedAt(projects.databaseTime());
        row.setReason(command.reason());
        row.setRequestId(command.requestId());
        row.setRequestSha256(digest);
        servicePointLocations.insert(row);
        return servicePointResult(row);
    }

    private VersionResult withdrawProducer(WithdrawArgs command, long tenant, long actor) {
        ProducerDO master = lockProducer(tenant, command.projectId(), command.producerId());
        String digest = SpatialLocationRules.digest(command, actor);
        ProducerLocationVersionDO prior = producerLocations.selectByRequest(tenant, command.projectId(), command.requestId());
        if (prior != null) return replayProducer(prior, actor, digest);
        ProducerLocationVersionDO latest = producerLocations.latest(tenant, command.projectId(), command.producerId());
        if (latest == null || latest.getPositionStatus() != 1 || command.expectedVersion() != latest.getVersion()) {
            throw exception(BAD_REQUEST);
        }
        ProducerLocationVersionDO row = new ProducerLocationVersionDO();
        row.setTenantId(tenant);
        row.setProjectId(command.projectId());
        row.setProducerId(command.producerId());
        row.setVersion(nextVersion(latest.getVersion()));
        row.setPositionStatus(2);
        row.setObjectNameSnapshot(master.getProducerName());
        row.setAddressSnapshot(master.getAddress());
        row.setActorUserId(actor);
        row.setActedAt(projects.databaseTime());
        row.setReason(command.reason());
        row.setRequestId(command.requestId());
        row.setRequestSha256(digest);
        producerLocations.insert(row);
        return producerResult(row);
    }

    private VersionResult withdrawServicePoint(WithdrawArgs command, long tenant, long actor) {
        ServicePointDO master = lockServicePoint(tenant, command.projectId(), command.producerId(), command.servicePointId());
        String digest = SpatialLocationRules.digest(command, actor);
        ServicePointLocationVersionDO prior = servicePointLocations.selectByRequest(tenant, command.projectId(),
                command.requestId());
        if (prior != null) return replayServicePoint(prior, actor, digest);
        ServicePointLocationVersionDO latest = servicePointLocations.latest(tenant, command.projectId(),
                command.producerId(), command.servicePointId());
        if (latest == null || latest.getPositionStatus() != 1 || command.expectedVersion() != latest.getVersion()) {
            throw exception(BAD_REQUEST);
        }
        ServicePointLocationVersionDO row = new ServicePointLocationVersionDO();
        row.setTenantId(tenant);
        row.setProjectId(command.projectId());
        row.setProducerId(command.producerId());
        row.setServicePointId(command.servicePointId());
        row.setVersion(nextVersion(latest.getVersion()));
        row.setPositionStatus(2);
        row.setObjectNameSnapshot(master.getPointName());
        row.setAddressSnapshot(master.getAddress());
        row.setActorUserId(actor);
        row.setActedAt(projects.databaseTime());
        row.setReason(command.reason());
        row.setRequestId(command.requestId());
        row.setRequestSha256(digest);
        servicePointLocations.insert(row);
        return servicePointResult(row);
    }

    private ProducerDO lockProducer(long tenant, long project, long producerId) {
        ProducerDO producer = producers.selectOne(com.baomidou.mybatisplus.core.toolkit.Wrappers.<ProducerDO>lambdaQuery()
                .eq(ProducerDO::getTenantId, tenant).eq(ProducerDO::getProjectId, project)
                .eq(ProducerDO::getId, producerId).last("FOR UPDATE"));
        if (producer == null || !Integer.valueOf(0).equals(producer.getStatus())) throw exception(FORBIDDEN);
        return producer;
    }

    private void flushAuthorizationCache(ObjectType type) {
        if (type == ObjectType.PRODUCER) producerLocations.flushAuthorizationCache();
        else servicePointLocations.flushAuthorizationCache();
    }

    private ServicePointDO lockServicePoint(long tenant, long project, long producerId, long servicePointId) {
        lockProducer(tenant, project, producerId);
        ServicePointDO point = servicePoints.selectOne(com.baomidou.mybatisplus.core.toolkit.Wrappers.<ServicePointDO>lambdaQuery()
                .eq(ServicePointDO::getTenantId, tenant).eq(ServicePointDO::getProjectId, project)
                .eq(ServicePointDO::getProducerId, producerId).eq(ServicePointDO::getId, servicePointId)
                .last("FOR UPDATE"));
        if (point == null || !Integer.valueOf(0).equals(point.getStatus())) throw exception(FORBIDDEN);
        return point;
    }

    private VersionResult replayProducer(ProducerLocationVersionDO prior, long actor, String digest) {
        if (prior.getActorUserId() == null || prior.getActorUserId() != actor
                || !digest.equals(prior.getRequestSha256())) throw exception(BAD_REQUEST);
        return producerResult(prior);
    }

    private VersionResult replayServicePoint(ServicePointLocationVersionDO prior, long actor, String digest) {
        if (prior.getActorUserId() == null || prior.getActorUserId() != actor
                || !digest.equals(prior.getRequestSha256())) throw exception(BAD_REQUEST);
        return servicePointResult(prior);
    }

    private static int nextVersion(int current) {
        if (current >= Integer.MAX_VALUE) throw exception(BAD_REQUEST);
        return current + 1;
    }

    private VersionResult producerResult(ProducerLocationVersionDO row) {
        return new VersionResult(Long.toString(row.getProjectId()), ObjectType.PRODUCER.name(),
                Long.toString(row.getProducerId()), null, Long.toString(row.getId()), row.getVersion(), state(row.getPositionStatus()));
    }

    private VersionResult servicePointResult(ServicePointLocationVersionDO row) {
        return new VersionResult(Long.toString(row.getProjectId()), ObjectType.SERVICE_POINT.name(),
                Long.toString(row.getProducerId()), Long.toString(row.getServicePointId()), Long.toString(row.getId()),
                row.getVersion(), state(row.getPositionStatus()));
    }

    private LocationView producerView(ProducerLocationVersionMapper.LocationRow row) {
        VersionView latest = row.versionId() == null ? null : new VersionView(
                Long.toString(row.versionId()), row.version(), state(row.positionStatus()), position(row),
                row.objectNameSnapshot(), row.addressSnapshot(), Long.toString(row.actorUserId()), utc(row.actedAt()), row.reason());
        String currentState = latest == null ? "UNREGISTERED" : latest.state();
        return new LocationView(Long.toString(row.projectId()), ObjectType.PRODUCER.name(), Long.toString(row.producerId()),
                null, row.name(), row.address(), row.archiveStatus(), null,
                row.archiveStatus() == 0 && "REGISTERED".equals(currentState), currentState,
                row.version() == null ? 0 : row.version(), latest);
    }

    private LocationView servicePointView(ServicePointLocationVersionMapper.LocationRow row) {
        VersionView latest = row.versionId() == null ? null : new VersionView(
                Long.toString(row.versionId()), row.version(), state(row.positionStatus()), position(row),
                row.objectNameSnapshot(), row.addressSnapshot(), Long.toString(row.actorUserId()), utc(row.actedAt()), row.reason());
        String currentState = latest == null ? "UNREGISTERED" : latest.state();
        return new LocationView(Long.toString(row.projectId()), ObjectType.SERVICE_POINT.name(), Long.toString(row.producerId()),
                Long.toString(row.servicePointId()), row.name(), row.address(), row.archiveStatus(), row.parentStatus(),
                row.archiveStatus() == 0 && row.parentStatus() == 0 && "REGISTERED".equals(currentState),
                currentState, row.version() == null ? 0 : row.version(), latest);
    }

    private VersionView producerVersion(ProducerLocationVersionDO row) {
        return new VersionView(Long.toString(row.getId()), row.getVersion(), state(row.getPositionStatus()),
                position(row), row.getObjectNameSnapshot(), row.getAddressSnapshot(), Long.toString(row.getActorUserId()),
                utc(row.getActedAt()), row.getReason());
    }

    private VersionView servicePointVersion(ServicePointLocationVersionDO row) {
        return new VersionView(Long.toString(row.getId()), row.getVersion(), state(row.getPositionStatus()),
                position(row), row.getObjectNameSnapshot(), row.getAddressSnapshot(), Long.toString(row.getActorUserId()),
                utc(row.getActedAt()), row.getReason());
    }

    private static PositionView position(ProducerLocationVersionMapper.LocationRow row) {
        return row.positionStatus() == 1 ? new PositionView(
                row.longitude().toPlainString(), row.latitude().toPlainString(),
                CoordinateSystem.fromCode(row.coordinateSystem()).name(), SourceKind.fromCode(row.sourceKind()).name(),
                row.sourceProvider(), row.sourceReference(), row.accuracyM() == null ? null : row.accuracyM().toPlainString()) : null;
    }

    private static PositionView position(ServicePointLocationVersionMapper.LocationRow row) {
        return row.positionStatus() == 1 ? new PositionView(
                row.longitude().toPlainString(), row.latitude().toPlainString(),
                CoordinateSystem.fromCode(row.coordinateSystem()).name(), SourceKind.fromCode(row.sourceKind()).name(),
                row.sourceProvider(), row.sourceReference(), row.accuracyM() == null ? null : row.accuracyM().toPlainString()) : null;
    }

    private static PositionView position(ProducerLocationVersionDO row) {
        return row.getPositionStatus() == 1 ? new PositionView(
                row.getLongitude().toPlainString(), row.getLatitude().toPlainString(),
                CoordinateSystem.fromCode(row.getCoordinateSystem()).name(), SourceKind.fromCode(row.getSourceKind()).name(),
                row.getSourceProvider(), row.getSourceReference(), row.getAccuracyM() == null ? null : row.getAccuracyM().toPlainString()) : null;
    }

    private static PositionView position(ServicePointLocationVersionDO row) {
        return row.getPositionStatus() == 1 ? new PositionView(
                row.getLongitude().toPlainString(), row.getLatitude().toPlainString(),
                CoordinateSystem.fromCode(row.getCoordinateSystem()).name(), SourceKind.fromCode(row.getSourceKind()).name(),
                row.getSourceProvider(), row.getSourceReference(), row.getAccuracyM() == null ? null : row.getAccuracyM().toPlainString()) : null;
    }

    private static String state(Integer status) {
        if (Integer.valueOf(1).equals(status)) return "REGISTERED";
        if (Integer.valueOf(2).equals(status)) return "WITHDRAWN";
        throw new IllegalStateException("Unknown position status");
    }

    private static String utc(LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC).toString();
    }

    private static String identity(KeyArgs object) {
        return object.type().name() + "|" + object.producerId() + "|" + object.servicePointId();
    }
}
