package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.GeofenceVO.*;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.GeofenceDO;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.GeofenceVersionDO;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper.AreaRow;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper.VersionRow;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceRules.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class GeofenceService {
    private final GeofenceMapper geofences;
    private final GeofenceVersionMapper versions;
    private final ProjectAccessApi access;
    private final GeofencePermissions permissions;

    public GeofenceService(GeofenceMapper geofences, GeofenceVersionMapper versions,
                           ProjectAccessApi access, GeofencePermissions permissions) {
        this.geofences = geofences;
        this.versions = versions;
        this.access = access;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<AreaView> page(PageQuery input) {
        PageQuery query = GeofenceRules.normalizePage(input);
        long tenant = permissions.requireQuery(query.projectId());
        long offset = (long) (query.pageNo() - 1) * query.pageSize();
        String pattern = GeofenceRules.likePattern(query.name());
        Integer areaType = query.areaType() == null ? null : query.areaType().code();
        Integer areaStatus = query.areaStatus() == null ? null : query.areaStatus().code();
        long total = versions.countAreas(tenant, query.projectId(), areaType, areaStatus, pattern);
        List<AreaRow> rows = total == 0 || offset >= total ? List.of()
                : versions.pageAreas(tenant, query.projectId(), areaType, areaStatus, pattern,
                query.pageSize(), offset);
        requireSequences(tenant, query.projectId(), rows.stream().map(AreaRow::geofenceId).toList());
        return new PageResult<>(rows.stream().map(this::areaView).toList(), total);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AreaView get(Key input) {
        Key key = GeofenceRules.normalizeKey(input);
        long tenant = permissions.requireQuery(key.projectId());
        requireMaster(tenant, key.projectId(), key.geofenceId());
        requireSequence(tenant, key.projectId(), key.geofenceId());
        AreaRow row = versions.getArea(tenant, key.projectId(), key.geofenceId());
        if (row == null) throw new IllegalStateException("Geofence master has no version");
        return areaView(row);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<VersionView> history(HistoryQuery input) {
        HistoryQuery query = GeofenceRules.normalizeHistory(input);
        Kernel key = new Kernel(query.key());
        long tenant = permissions.requireQuery(key.projectId());
        requireMaster(tenant, key.projectId(), key.geofenceId());
        requireSequence(tenant, key.projectId(), key.geofenceId());
        long offset = (long) (query.pageNo() - 1) * query.pageSize();
        long total = versions.historyCount(tenant, key.projectId(), key.geofenceId());
        List<VersionView> rows = total == 0 || offset >= total ? List.of()
                : versions.history(tenant, key.projectId(), key.geofenceId(), query.pageSize(), offset)
                .stream().map(this::versionView).toList();
        return new PageResult<>(rows, total);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public VersionView version(VersionKey input) {
        VersionKey key = GeofenceRules.normalizeVersionKey(input);
        long tenant = permissions.requireQuery(key.projectId());
        requireMaster(tenant, key.projectId(), key.geofenceId());
        requireSequence(tenant, key.projectId(), key.geofenceId());
        VersionRow row = versions.getVersion(tenant, key.projectId(), key.geofenceId(), key.version());
        if (row == null) throw exception(FORBIDDEN);
        return versionView(row);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult create(CreateCommand input) {
        CreateCommand command = GeofenceRules.normalizeCreate(input);
        WriteGuard guard = beginWrite(command.projectId());
        String digest = GeofenceRules.digest(command, guard.actor());
        GeofenceVersionDO prior = versions.selectByRequest(guard.tenant(), command.projectId(), command.requestId());
        if (prior != null) return replay(prior, ActionType.CREATE, null, guard.actor(), digest);
        if (geofences.selectByCode(guard.tenant(), command.projectId(), command.code()) != null) {
            throw exception(BAD_REQUEST);
        }

        GeofenceDO master = new GeofenceDO();
        master.setTenantId(guard.tenant());
        master.setProjectId(command.projectId());
        master.setGeofenceCode(command.code());
        master.setAreaType(command.areaType().code());
        geofences.insert(master);
        if (master.getId() == null || master.getId() <= 0) throw new IllegalStateException("Missing geofence id");

        GeofenceVersionDO row = baseVersion(guard.tenant(), command.projectId(), master.getId(), 1,
                command.shape(), command.reason(), command.requestId(), digest, guard.actor(), databaseTime());
        row.setAreaStatus(AreaStatus.ENABLED.code());
        row.setActionType(ActionType.CREATE.code());
        versions.insert(row);
        if (row.getId() == null || row.getId() <= 0) throw new IllegalStateException("Missing geofence version id");
        return result(row);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult revise(ReviseCommand input) {
        ReviseCommand command = GeofenceRules.normalizeRevise(input);
        WriteGuard guard = beginWrite(command.projectId());
        requireMaster(guard.tenant(), command.projectId(), command.geofenceId());
        String digest = GeofenceRules.digest(command, guard.actor());
        GeofenceVersionDO prior = versions.selectByRequest(guard.tenant(), command.projectId(), command.requestId());
        if (prior != null) return replay(prior, ActionType.REVISE, command.geofenceId(), guard.actor(), digest);
        GeofenceVersionDO latest = requireLatest(guard.tenant(), command.projectId(), command.geofenceId());
        if (command.expectedVersion() != latest.getVersion()
                || !Integer.valueOf(AreaStatus.ENABLED.code()).equals(latest.getAreaStatus())) {
            throw exception(BAD_REQUEST);
        }
        int next = nextVersion(latest.getVersion());
        LocalDateTime now = nextEffectiveTime(latest.getEffectiveFrom());
        GeofenceVersionDO row = baseVersion(guard.tenant(), command.projectId(), command.geofenceId(), next,
                command.shape(), command.reason(), command.requestId(), digest, guard.actor(), now);
        row.setAreaStatus(AreaStatus.ENABLED.code());
        row.setActionType(ActionType.REVISE.code());
        versions.insert(row);
        return result(row);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public VersionResult changeStatus(StatusCommand input) {
        StatusCommand command = GeofenceRules.normalizeStatus(input);
        WriteGuard guard = beginWrite(command.projectId());
        requireMaster(guard.tenant(), command.projectId(), command.geofenceId());
        String digest = GeofenceRules.digest(command, guard.actor());
        GeofenceVersionDO prior = versions.selectByRequest(guard.tenant(), command.projectId(), command.requestId());
        if (prior != null) return replay(prior, command.action(), command.geofenceId(), guard.actor(), digest);
        GeofenceVersionDO latest = requireLatest(guard.tenant(), command.projectId(), command.geofenceId());
        int requiredStatus = command.action() == ActionType.DISABLE
                ? AreaStatus.ENABLED.code() : AreaStatus.DISABLED.code();
        if (command.expectedVersion() != latest.getVersion()
                || !Integer.valueOf(requiredStatus).equals(latest.getAreaStatus())) {
            throw exception(BAD_REQUEST);
        }
        int next = nextVersion(latest.getVersion());
        LocalDateTime now = nextEffectiveTime(latest.getEffectiveFrom());
        GeofenceGeometry.decodeStored(latest.getPolygonJson(), latest.getVertexCount());
        GeofenceVersionDO row = new GeofenceVersionDO();
        row.setTenantId(guard.tenant());
        row.setProjectId(command.projectId());
        row.setGeofenceId(command.geofenceId());
        row.setVersion(next);
        row.setAreaName(latest.getAreaName());
        row.setAreaStatus(command.action() == ActionType.DISABLE
                ? AreaStatus.DISABLED.code() : AreaStatus.ENABLED.code());
        row.setActionType(command.action().code());
        row.setCoordinateSystem(latest.getCoordinateSystem());
        row.setVertexCount(latest.getVertexCount());
        row.setPolygonJson(latest.getPolygonJson());
        row.setSourceProvider(latest.getSourceProvider());
        row.setSourceReference(latest.getSourceReference());
        row.setReason(command.reason());
        row.setEffectiveFrom(now);
        row.setActorUserId(guard.actor());
        row.setRequestId(command.requestId());
        row.setRequestSha256(digest);
        versions.insert(row);
        if (row.getId() == null || row.getId() <= 0) throw new IllegalStateException("Missing geofence version id");
        return result(row);
    }

    private WriteGuard beginWrite(long project) {
        long tenant = permissions.requireWriteBeforeLock(project);
        long actor = permissions.actor();
        access.lockProject(project);
        geofences.flushSessionCache();
        long afterTenant = permissions.requireWriteAfterLock(project);
        long afterActor = permissions.actor();
        if (tenant != afterTenant || actor != afterActor) throw exception(FORBIDDEN);
        return new WriteGuard(tenant, actor);
    }

    private void requireMaster(long tenant, long project, long geofenceId) {
        if (geofences.selectScoped(tenant, project, geofenceId) == null) throw exception(FORBIDDEN);
    }

    private GeofenceVersionDO requireLatest(long tenant, long project, long geofenceId) {
        requireSequence(tenant, project, geofenceId);
        GeofenceVersionDO latest = versions.latest(tenant, project, geofenceId);
        if (latest == null) throw new IllegalStateException("Geofence master has no version");
        return latest;
    }

    private void requireSequence(long tenant, long project, long geofenceId) {
        requireSequences(tenant, project, List.of(geofenceId));
    }

    private void requireSequences(long tenant, long project, List<Long> ids) {
        if (!ids.isEmpty() && versions.countInvalidSequences(tenant, project, ids) != 0) {
            throw new IllegalStateException("Geofence version sequence is incomplete");
        }
    }

    private GeofenceVersionDO baseVersion(long tenant, long project, long geofenceId, int version,
                                          Shape shape, String reason, String requestId, String digest,
                                          long actor, LocalDateTime effectiveFrom) {
        GeofenceVersionDO row = new GeofenceVersionDO();
        row.setTenantId(tenant);
        row.setProjectId(project);
        row.setGeofenceId(geofenceId);
        row.setVersion(version);
        row.setAreaName(shape.name());
        row.setCoordinateSystem(shape.coordinateSystem().code());
        row.setVertexCount(shape.polygon().vertexCount());
        row.setPolygonJson(shape.polygon().canonicalJson());
        row.setSourceProvider(shape.sourceProvider().name());
        row.setSourceReference(shape.sourceReference());
        row.setReason(reason);
        row.setEffectiveFrom(effectiveFrom);
        row.setActorUserId(actor);
        row.setRequestId(requestId);
        row.setRequestSha256(digest);
        return row;
    }

    private VersionResult replay(GeofenceVersionDO prior, ActionType action, Long geofenceId,
                                 long actor, String digest) {
        if (prior.getActorUserId() == null || prior.getActorUserId() != actor
                || prior.getActionType() == null || prior.getActionType() != action.code()
                || !digest.equals(prior.getRequestSha256())
                || action != ActionType.CREATE && (geofenceId == null
                || prior.getGeofenceId() == null || !geofenceId.equals(prior.getGeofenceId()))) {
            throw exception(BAD_REQUEST);
        }
        return result(prior);
    }

    private LocalDateTime databaseTime() {
        LocalDateTime now = geofences.databaseTime();
        if (now == null) throw new IllegalStateException("Missing database time");
        return now.truncatedTo(ChronoUnit.MILLIS);
    }

    private LocalDateTime nextEffectiveTime(LocalDateTime previous) {
        LocalDateTime now = databaseTime();
        if (!now.isAfter(previous)) throw exception(BAD_REQUEST);
        return now;
    }

    private static int nextVersion(int current) {
        if (current >= Integer.MAX_VALUE) throw exception(BAD_REQUEST);
        return current + 1;
    }

    private AreaView areaView(AreaRow row) {
        GeofenceVersionMapper.VersionRow version = row.latestVersion();
        return new AreaView(Long.toString(row.projectId()), Long.toString(row.geofenceId()),
                row.geofenceCode(), AreaType.fromCode(row.areaType()).name(), versionView(version));
    }

    private VersionView versionView(VersionRow row) {
        GeofenceGeometry.Polygon polygon = GeofenceGeometry.decodeStored(row.polygonJson(), row.vertexCount());
        List<List<String>> coordinates = polygon.closedRing().stream()
                .map(point -> List.of(point.longitudeText(), point.latitudeText())).toList();
        return new VersionView(Long.toString(row.versionId()), row.version(), row.areaName(),
                AreaStatus.fromCode(row.areaStatus()).name(), ActionType.fromCode(row.actionType()).name(),
                CoordinateSystem.fromCode(row.coordinateSystem()).name(), coordinates, row.vertexCount(),
                row.sourceProvider(), row.sourceReference(), row.reason(), Long.toString(row.actorUserId()),
                GeofenceRules.utc(row.effectiveFrom()), GeofenceRules.utc(row.effectiveTo()));
    }

    private static VersionResult result(GeofenceVersionDO row) {
        return new VersionResult(Long.toString(row.getProjectId()), Long.toString(row.getGeofenceId()),
                Long.toString(row.getId()), row.getVersion(), AreaStatus.fromCode(row.getAreaStatus()).name(),
                GeofenceRules.utc(row.getEffectiveFrom()));
    }

    private record WriteGuard(long tenant, long actor) {}
    private record Kernel(long projectId, long geofenceId) {
        Kernel(Key key) { this(key.projectId(), key.geofenceId()); }
    }
}
