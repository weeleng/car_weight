package cn.iocoder.yudao.module.sanitation.device.service.vehicle;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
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
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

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
        access.lockProject(req.projectId());
        long tenant = access.requireTenant();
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
        var current = requireCurrent(req, tenant);
        access.lockProject(current.getProjectId());
        var vehicle = vehicles.lock(current.getVehicleId(), tenant);
        requireUnchanged(current, tenant, vehicle);
        if (!vehicle.getVehicleCode().equals(req.vehicleCode())
                || Integer.valueOf(1).equals(req.status()) && hasDependencies(tenant, current, vehicles.databaseTime())) {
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
        var old = requireCurrent(req, tenant);
        LongStream.of(old.getProjectId(), req.projectId()).distinct().sorted().forEach(access::lockProject);
        var vehicle = vehicles.lock(old.getVehicleId(), tenant);
        requireUnchanged(old, tenant, vehicle);
        var now = vehicles.databaseTime();
        if (vehicle.getStatus() != 0 || req.expectedVersion() == null || !old.getVersion().equals(req.expectedVersion())
                || !now.isAfter(old.getValidFrom())
                || !old.getProjectId().equals(req.projectId()) && hasDependencies(tenant, old, now)) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        if (history.update(null, Wrappers.<VehicleHistoryDO>lambdaUpdate().eq(VehicleHistoryDO::getTenantId, tenant)
                .eq(VehicleHistoryDO::getId, old.getId()).isNull(VehicleHistoryDO::getValidTo)
                .set(VehicleHistoryDO::getValidTo, now)
                .set(VehicleHistoryDO::getUpdater, String.valueOf(cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId()))) != 1) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        insertHistory(req, tenant, old.getVehicleId(), Math.addExact(old.getVersion(), 1), now);
    }

    private VehicleHistoryDO requireCurrent(VehicleSaveReqVO req, long tenant) {
        if (req.id() == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        var current = current(tenant, req.id());
        if (current == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        access.requireProject(current.getProjectId());
        return current;
    }

    private void requireUnchanged(VehicleHistoryDO old, long tenant, VehicleDO vehicle) {
        var latest = current(tenant, old.getVehicleId());
        if (vehicle == null || latest == null || !latest.getId().equals(old.getId())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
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
        if (req.plateNumber() == null || req.plateNumber().isBlank() || req.wasteType() == null
                || !WASTE_TYPES.contains(req.wasteType())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
    }

    private void insertHistory(VehicleSaveReqVO req, long tenant, long vehicle, long version, LocalDateTime now) {
        var row = new VehicleHistoryDO();
        row.setTenantId(tenant);
        row.setVehicleId(vehicle);
        row.setProjectId(req.projectId());
        row.setPlateNumber(req.plateNumber());
        row.setWasteType(req.wasteType());
        row.setRemark(req.remark());
        row.setVersion(version);
        row.setValidFrom(now);
        history.insert(row);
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
        return new PageResult<>(page.getList().stream().map(h -> VehicleRespVO.from(rows.get(h.getVehicleId()), h)).toList(), page.getTotal());
    }
}
