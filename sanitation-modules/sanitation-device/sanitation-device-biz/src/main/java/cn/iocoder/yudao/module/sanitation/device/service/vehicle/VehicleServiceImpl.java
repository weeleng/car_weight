package cn.iocoder.yudao.module.sanitation.device.service.vehicle;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.api.SanitationLookupRules;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle.vo.*;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.deviceinstallation.DeviceInstallationDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehicle.VehicleDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory.VehicleHistoryDO;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.deviceinstallation.DeviceInstallationMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehicle.VehicleMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehiclehistory.VehicleHistoryMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.SourceGrantMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

@Service
public class VehicleServiceImpl implements VehicleService {
    private static final Set<String> WASTE_TYPES = Set.of("OTHER", "KITCHEN", "RECYCLABLE", "HAZARDOUS");
    private final ProjectAccessApi access;
    private final VehicleMapper vehicles;
    private final VehicleHistoryMapper history;
    private final DeviceInstallationMapper installations;
    private final SourceGrantMapper grants;

    public VehicleServiceImpl(ProjectAccessApi access, VehicleMapper vehicles, VehicleHistoryMapper history,
                              DeviceInstallationMapper installations, SourceGrantMapper grants) {
        this.access = access;
        this.vehicles = vehicles;
        this.history = history;
        this.installations = installations;
        this.grants = grants;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public long create(VehicleSaveReqVO req) {
        validateAssignment(req);
        if (req.id() != null || req.vehicleCode() == null || req.vehicleCode().isBlank()
                || Integer.valueOf(1).equals(req.status())) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        long tenant = access.requireTenant();
        access.requireProject(req.projectId());
        access.lockCurrentTenant();
        access.lockProject(req.projectId());
        access.requireProject(req.projectId());
        ensurePlateAvailable(tenant, req.plateNumber(), null);
        var vehicle = new VehicleDO();
        vehicle.setTenantId(tenant);
        vehicle.setVehicleCode(req.vehicleCode());
        vehicle.setStatus(0);
        vehicle.setRemark(req.remark());
        vehicles.insert(vehicle);
        insertHistory(req, tenant, vehicle.getId(), 1, vehicles.databaseTime());
        return vehicle.getId();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(VehicleSaveReqVO req) {
        long tenant = access.requireTenant();
        var initial = requireCurrent(req, tenant);
        access.lockCurrentTenant();
        var current = requireCurrent(req, tenant);
        if (!current.getId().equals(initial.getId())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        access.lockProject(current.getProjectId());
        var vehicle = vehicles.lock(current.getVehicleId(), tenant);
        var latest = requireUnchanged(current, tenant, vehicle);
        if (req.plateNumber() != null) {
            if (req.plateNumber().isBlank()) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
            ensurePlateAvailable(tenant, req.plateNumber(), latest.getVehicleId());
        }
        if (!vehicle.getVehicleCode().equals(req.vehicleCode())
                || Integer.valueOf(1).equals(req.status()) && hasDependencies(tenant, latest, vehicles.databaseTime())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        vehicles.update(null, Wrappers.<VehicleDO>lambdaUpdate().eq(VehicleDO::getTenantId, tenant)
                .eq(VehicleDO::getId, vehicle.getId()).set(VehicleDO::getRemark, req.remark())
                .set(req.status() != null, VehicleDO::getStatus, req.status()));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void assign(VehicleSaveReqVO req) {
        validateAssignment(req);
        long tenant = access.requireTenant();
        var initial = requireCurrent(req, tenant);
        access.requireProject(req.projectId());
        access.lockCurrentTenant();
        var current = requireCurrent(req, tenant);
        if (!current.getId().equals(initial.getId())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        access.requireProject(req.projectId());
        LongStream.of(current.getProjectId(), req.projectId()).distinct().sorted().forEach(access::lockProject);
        var vehicle = vehicles.lock(current.getVehicleId(), tenant);
        var latest = requireUnchanged(current, tenant, vehicle);
        access.requireProject(req.projectId());
        ensurePlateAvailable(tenant, req.plateNumber(), latest.getVehicleId());
        var now = vehicles.databaseTime();
        if (vehicle.getStatus() != 0 || req.expectedVersion() == null || !latest.getVersion().equals(req.expectedVersion())
                || !now.isAfter(latest.getValidFrom())
                || !latest.getProjectId().equals(req.projectId()) && hasDependencies(tenant, latest, now)) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        if (history.update(null, Wrappers.<VehicleHistoryDO>lambdaUpdate().eq(VehicleHistoryDO::getTenantId, tenant)
                .eq(VehicleHistoryDO::getId, latest.getId()).isNull(VehicleHistoryDO::getValidTo)
                .set(VehicleHistoryDO::getValidTo, now)
                .set(VehicleHistoryDO::getUpdater, String.valueOf(cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId()))) != 1) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        insertHistory(req, tenant, latest.getVehicleId(), Math.addExact(latest.getVersion(), 1), now);
    }

    private VehicleHistoryDO requireCurrent(VehicleSaveReqVO req, long tenant) {
        if (req.id() == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        var current = current(tenant, req.id());
        if (current == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        access.requireProject(current.getProjectId());
        return current;
    }

    private VehicleHistoryDO requireUnchanged(VehicleHistoryDO old, long tenant, VehicleDO vehicle) {
        var latest = current(tenant, old.getVehicleId());
        if (vehicle == null || latest == null || !latest.getId().equals(old.getId())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        access.requireProject(latest.getProjectId());
        return latest;
    }

    private VehicleHistoryDO current(long tenant, long vehicle) {
        return history.selectOne(Wrappers.<VehicleHistoryDO>lambdaQuery().eq(VehicleHistoryDO::getTenantId, tenant)
                .eq(VehicleHistoryDO::getVehicleId, vehicle).isNull(VehicleHistoryDO::getValidTo));
    }

    private boolean hasDependencies(long tenant, VehicleHistoryDO old, LocalDateTime now) {
        return installations.exists(Wrappers.<DeviceInstallationDO>lambdaQuery()
                .eq(DeviceInstallationDO::getTenantId, tenant)
                .eq(DeviceInstallationDO::getVehicleId, old.getVehicleId()).isNull(DeviceInstallationDO::getValidTo))
                || grants.activeForVehicle(tenant, old.getVehicleId(), now);
    }

    private static void validateAssignment(VehicleSaveReqVO req) {
        if (req.projectId() == null || req.projectId() <= 0
                || req.plateNumber() == null || req.plateNumber().isBlank() || req.wasteType() == null
                || !WASTE_TYPES.contains(req.wasteType())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
    }

    private void insertHistory(VehicleSaveReqVO req, long tenant, long vehicle, long version, LocalDateTime now) {
        var row = new VehicleHistoryDO();
        row.setTenantId(tenant);
        row.setVehicleId(vehicle);
        row.setProjectId(req.projectId());
        row.setPlateNumber(normalizePlate(req.plateNumber()));
        row.setWasteType(req.wasteType());
        row.setRemark(req.remark());
        row.setVersion(version);
        row.setValidFrom(now);
        history.insert(row);
    }

    private void ensurePlateAvailable(long tenant, String plateNumber, Long excludeVehicleId) {
        if (history.existsActivePlate(tenant, normalizePlate(plateNumber), excludeVehicleId)) {
            throw invalidParamException("车牌号已存在");
        }
    }

    private static String normalizePlate(String plateNumber) {
        return plateNumber == null ? null : plateNumber.strip();
    }

    @Override
    public PageResult<VehicleRespVO> page(VehiclePageReqVO req, boolean versions) {
        var scope = access.currentScope().orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN));
        if (scope.projects().isEmpty()) return PageResult.empty();
        var page = history.selectPage(req, Wrappers.<VehicleHistoryDO>lambdaQuery()
                .eq(VehicleHistoryDO::getTenantId, scope.tenantId()).in(VehicleHistoryDO::getProjectId, scope.projects())
                .eq(req.getVehicleId() != null, VehicleHistoryDO::getVehicleId, req.getVehicleId())
                .eq(req.getProjectId() != null, VehicleHistoryDO::getProjectId, req.getProjectId())
                .like(req.getPlateNumber() != null, VehicleHistoryDO::getPlateNumber, req.getPlateNumber())
                .isNull(!versions, VehicleHistoryDO::getValidTo).orderByDesc(VehicleHistoryDO::getId));
        if (page.getList().isEmpty()) return new PageResult<>(java.util.List.of(), page.getTotal());
        var ids = page.getList().stream().map(VehicleHistoryDO::getVehicleId).collect(Collectors.toSet());
        Map<Long, VehicleDO> rows = vehicles.selectList(Wrappers.<VehicleDO>lambdaQuery()
                .eq(VehicleDO::getTenantId, scope.tenantId()).in(VehicleDO::getId, ids))
                .stream().collect(Collectors.toMap(VehicleDO::getId, Function.identity()));
        Map<Long, String> projectNames = access.projectNames(page.getList().stream()
                .map(VehicleHistoryDO::getProjectId).collect(Collectors.toSet()));
        return new PageResult<>(page.getList().stream().map(h -> VehicleRespVO.from(rows.get(h.getVehicleId()), h,
                projectNames.get(h.getProjectId()))).toList(), page.getTotal());
    }

    @Override
    public List<VehicleSearchRespVO> search(String keyword, Long projectId) {
        String normalized = SanitationLookupRules.normalize(keyword);
        if (!SanitationLookupRules.valid(normalized)) {
            throw invalidParamException(SanitationLookupRules.INVALID_MESSAGE);
        }
        if (projectId != null && projectId <= 0) {
            throw invalidParamException("项目编号必须为正整数");
        }
        var scope = access.currentScope().orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN));
        Set<Long> projects = scope.projects();
        if (projectId != null) {
            access.requireProject(projectId);
            projects = Set.of(projectId);
        }
        if (projects.isEmpty()) {
            return List.of();
        }
        List<VehicleHistoryDO> rows = history.selectList(Wrappers.<VehicleHistoryDO>lambdaQuery()
                .eq(VehicleHistoryDO::getTenantId, scope.tenantId())
                .in(VehicleHistoryDO::getProjectId, projects)
                .isNull(VehicleHistoryDO::getValidTo)
                .like(VehicleHistoryDO::getPlateNumber, normalized)
                .orderByAsc(VehicleHistoryDO::getPlateNumber)
                .orderByDesc(VehicleHistoryDO::getId)
                .last("LIMIT " + SanitationLookupRules.MAX_RESULTS));
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, VehicleDO> vehiclesById = vehicles.selectList(Wrappers.<VehicleDO>lambdaQuery()
                        .eq(VehicleDO::getTenantId, scope.tenantId())
                        .in(VehicleDO::getId, rows.stream().map(VehicleHistoryDO::getVehicleId)
                                .collect(Collectors.toSet())))
                .stream().collect(Collectors.toMap(VehicleDO::getId, Function.identity()));
        Map<Long, String> projectNames = access.projectNames(rows.stream()
                .map(VehicleHistoryDO::getProjectId).collect(Collectors.toSet()));
        return rows.stream().map(row -> {
            var vehicle = vehiclesById.get(row.getVehicleId());
            return new VehicleSearchRespVO(row.getVehicleId(), vehicle == null ? null : vehicle.getVehicleCode(),
                    row.getPlateNumber(), row.getProjectId(), projectNames.get(row.getProjectId()),
                    row.getWasteType(), vehicle == null ? null : vehicle.getStatus());
        }).toList();
    }

    @Override
    public List<VehicleSearchRespVO> searchHistory(String keyword, Long projectId) {
        String normalized = SanitationLookupRules.normalize(keyword);
        if (!SanitationLookupRules.valid(normalized)) {
            throw invalidParamException(SanitationLookupRules.INVALID_MESSAGE);
        }
        if (projectId != null && projectId <= 0) {
            throw invalidParamException("项目编号必须为正整数");
        }
        var scope = access.currentScope().orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN));
        Set<Long> projects = scope.projects();
        if (projectId != null) {
            if (!projects.contains(projectId)) {
                throw exception(GlobalErrorCodeConstants.FORBIDDEN);
            }
            projects = Set.of(projectId);
        }
        if (projects.isEmpty()) {
            return List.of();
        }
        List<Long> projectIds = projects.stream().sorted().toList();
        List<VehicleHistoryDO> rows = history.searchDistinctHistory(scope.tenantId(), projectIds, normalized,
                SanitationLookupRules.MAX_RESULTS);
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, String> projectNames = access.projectNames(rows.stream()
                .map(VehicleHistoryDO::getProjectId).collect(Collectors.toSet()));
        return rows.stream().map(row -> new VehicleSearchRespVO(row.getVehicleId(), null,
                row.getPlateNumber(), row.getProjectId(), projectNames.get(row.getProjectId()), null, null)).toList();
    }
}
