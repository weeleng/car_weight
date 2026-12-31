package cn.iocoder.yudao.module.sanitation.device.service.device;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.device.vo.*;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.device.DeviceDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.deviceinstallation.DeviceInstallationDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.terminal.SourceGrantDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.terminal.TerminalDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory.VehicleHistoryDO;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.device.DeviceMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.deviceinstallation.DeviceInstallationMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.SourceGrantMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.TerminalMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehicle.VehicleMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehiclehistory.VehicleHistoryMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

@Service
public class DeviceServiceImpl implements DeviceService {
    private final ProjectAccessApi access;
    private final DeviceMapper devices;
    private final DeviceInstallationMapper installations;
    private final VehicleMapper vehicles;
    private final VehicleHistoryMapper vehicleHistory;
    private final TerminalMapper terminals;
    private final SourceGrantMapper grants;

    public DeviceServiceImpl(ProjectAccessApi access, DeviceMapper devices, DeviceInstallationMapper installations,
                             VehicleMapper vehicles, VehicleHistoryMapper vehicleHistory, TerminalMapper terminals,
                             SourceGrantMapper grants) {
        this.access = access;
        this.devices = devices;
        this.installations = installations;
        this.vehicles = vehicles;
        this.vehicleHistory = vehicleHistory;
        this.terminals = terminals;
        this.grants = grants;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public long create(DeviceSaveReqVO input) {
        access.lockProject(input.projectId());
        if (input.id() != null || input.deviceCode() == null || input.deviceCode().isBlank()
                || input.deviceName() == null || input.deviceName().isBlank() || input.issuer() == null
                || input.deviceUid() == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        long tenant = access.requireTenant();
        requireUniqueDevice(tenant, input.deviceCode(), input.issuer(), input.deviceUid(), null);
        var row = new DeviceDO();
        row.setTenantId(tenant);
        row.setDeviceCode(input.deviceCode().strip());
        row.setDeviceName(input.deviceName());
        row.setIssuer(input.issuer().getBytes(StandardCharsets.US_ASCII));
        row.setDeviceUid(input.deviceUid().getBytes(StandardCharsets.US_ASCII));
        row.setManufacturer(input.manufacturer());
        row.setModel(input.model());
        row.setRemark(input.remark());
        row.setStatus(input.status() == null ? 0 : input.status());
        try {
            devices.insert(row);
        } catch (DuplicateKeyException conflict) {
            throw invalidParamException("设备编码或设备UID已存在");
        }
        return row.getId();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(DeviceSaveReqVO input) {
        access.lockProject(input.projectId());
        long tenant = access.requireTenant();
        if (input.id() == null || input.deviceName() == null || input.deviceName().isBlank()) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        var row = devices.selectOne(device(tenant, input.id()).last("FOR UPDATE"));
        var latest = latest(tenant, input.id());
        requireStockOrProject(row, latest, input.projectId());
        requireUniqueDevice(tenant, input.deviceCode(), input.issuer(), input.deviceUid(), input.id());
        if (Integer.valueOf(1).equals(input.status()) && latest != null && latest.getValidTo() == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        devices.update(null, Wrappers.<DeviceDO>lambdaUpdate().eq(DeviceDO::getTenantId, tenant)
                .eq(DeviceDO::getId, row.getId()).set(DeviceDO::getDeviceName, input.deviceName())
                .set(DeviceDO::getManufacturer, input.manufacturer()).set(DeviceDO::getModel, input.model())
                .set(DeviceDO::getRemark, input.remark()).set(input.status() != null, DeviceDO::getStatus, input.status()));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public long install(DeviceSaveReqVO input) {
        if (input.vehicleId() == null || input.terminalId() == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        return change(input, true);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void uninstall(DeviceSaveReqVO input) {
        if (input.replaceDeviceId() != null || input.replaceExpectedVersion() != null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        change(input, false);
    }

    private long change(DeviceSaveReqVO input, boolean install) {
        if (input.id() == null || input.expectedVersion() == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        long tenant = access.requireTenant();
        access.requireProject(input.projectId());
        var prior = latest(tenant, input.id());
        var device = devices.selectOne(device(tenant, input.id()));
        boolean open = prior != null && prior.getValidTo() == null;
        if (prior == null) {
            requireStockOrProject(device, null, input.projectId());
        } else {
            access.requireProject(prior.getProjectId());
            if (device == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        }
        if (!install && (!open || !prior.getProjectId().equals(input.projectId()))) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        var replacement = replacementPlan(input, tenant);
        long targetTerminal = install ? input.terminalId() : prior.getTerminalId();
        long oldTerminal = open ? prior.getTerminalId() : targetTerminal;
        var locked = new LinkedHashMap<Long, TerminalDO>();
        long retireTerminal = replacement == null ? targetTerminal : replacement.installation().getTerminalId();
        LongStream.of(oldTerminal, targetTerminal, retireTerminal).distinct().sorted().forEach(id -> {
            var terminal = terminals.lockById(id);
            if (terminal == null || !Objects.equals(tenant, terminal.getTenantId())) {
                throw exception(GlobalErrorCodeConstants.FORBIDDEN);
            }
            locked.put(id, terminal);
        });
        var sourceRows = Wrappers.<SourceGrantDO>lambdaQuery().eq(SourceGrantDO::getTenantId, tenant)
                .and(q -> {
                    q.eq(SourceGrantDO::getIssuer, device.getIssuer()).eq(SourceGrantDO::getDeviceUid, device.getDeviceUid());
                    if (replacement != null) {
                        q.or(other -> other.eq(SourceGrantDO::getIssuer, replacement.device().getIssuer())
                                .eq(SourceGrantDO::getDeviceUid, replacement.device().getDeviceUid()));
                    }
                });
        grants.selectList(sourceRows.orderByAsc(SourceGrantDO::getId).last("FOR UPDATE"));
        long sourceProject = prior == null ? input.projectId() : prior.getProjectId();
        LongStream.of(sourceProject, input.projectId()).distinct().sorted().forEach(access::lockProject);
        if (install) {
            var vehicle = vehicles.lock(input.vehicleId(), tenant);
            var assignment = vehicleHistory.selectOne(Wrappers.<VehicleHistoryDO>lambdaQuery()
                    .eq(VehicleHistoryDO::getTenantId, tenant).eq(VehicleHistoryDO::getVehicleId, input.vehicleId())
                    .isNull(VehicleHistoryDO::getValidTo));
            if (vehicle == null || vehicle.getStatus() != 0 || assignment == null
                    || !assignment.getProjectId().equals(input.projectId())) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        long retireId = replacement == null ? input.id() : replacement.device().getId();
        var lockedDevices = new LinkedHashMap<Long, DeviceDO>();
        LongStream.of(input.id(), retireId).distinct().sorted().forEach(id ->
                lockedDevices.put(id, devices.selectOne(device(tenant, id).last("FOR UPDATE"))));
        var selected = lockedDevices.get(input.id());
        var latest = latest(tenant, input.id());
        if (selected == null || (install && selected.getStatus() != 0) || !Objects.equals(id(prior), id(latest))
                || input.expectedVersion() != (latest == null ? 0L : latest.getVersion())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        var now = vehicles.databaseTime();
        if (open) close(tenant, latest, selected, now);
        if (replacement != null) {
            var retired = latest(tenant, retireId);
            if (lockedDevices.get(retireId) == null || retired == null
                    || !retired.getId().equals(replacement.installation().getId()) || retired.getValidTo() != null) {
                throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
            }
            close(tenant, retired, lockedDevices.get(retireId), now);
        }
        if (!install) return 0;
        if (latest != null && latest.getValidTo() != null && now.isBefore(latest.getValidTo())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        var terminal = locked.get(targetTerminal);
        if (!Boolean.TRUE.equals(terminal.getEnabled()) || !terminal.getExpiresAt().isAfter(now)
                || grants.exists(source(tenant, selected).eq(SourceGrantDO::getEnabled, true)
                        .gt(SourceGrantDO::getExpiresAt, now))) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        var oldGrant = grants.selectOne(source(tenant, selected)
                .orderByDesc(SourceGrantDO::getGrantVersion).last("LIMIT 1"));
        var grant = new SourceGrantDO();
        grant.setTenantId(tenant);
        grant.setTerminalId(targetTerminal);
        grant.setProjectId(input.projectId());
        grant.setVehicleId(input.vehicleId());
        grant.setIssuer(selected.getIssuer());
        grant.setDeviceUid(selected.getDeviceUid());
        grant.setGrantVersion(oldGrant == null ? 1 : Math.addExact(oldGrant.getGrantVersion(), 1));
        grant.setExpiresAt(terminal.getExpiresAt());
        grant.setEnabled(true);
        grants.insert(grant);
        var next = new DeviceInstallationDO();
        next.setTenantId(tenant);
        next.setDeviceId(selected.getId());
        next.setProjectId(input.projectId());
        next.setVehicleId(input.vehicleId());
        next.setTerminalId(targetTerminal);
        next.setSourceGrantId(grant.getId());
        next.setVersion(latest == null ? 1 : Math.addExact(latest.getVersion(), 1));
        next.setValidFrom(now);
        next.setRemark(input.remark());
        installations.insert(next);
        return next.getId();
    }

    private record Replacement(DeviceDO device, DeviceInstallationDO installation) {}

    private Replacement replacementPlan(DeviceSaveReqVO input, long tenant) {
        if (input.replaceDeviceId() == null && input.replaceExpectedVersion() == null) return null;
        if (input.replaceDeviceId() == null || input.replaceExpectedVersion() == null
                || input.replaceDeviceId().equals(input.id())) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        var retire = devices.selectOne(device(tenant, input.replaceDeviceId()));
        var installation = latest(tenant, input.replaceDeviceId());
        if (retire == null || installation == null || installation.getValidTo() != null
                || !installation.getVersion().equals(input.replaceExpectedVersion())
                || !installation.getProjectId().equals(input.projectId())
                || !installation.getVehicleId().equals(input.vehicleId())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        return new Replacement(retire, installation);
    }

    private void close(long tenant, DeviceInstallationDO old, DeviceDO device, LocalDateTime now) {
        var oldGrant = grants.selectOne(source(tenant, device).eq(SourceGrantDO::getId, old.getSourceGrantId())
                .eq(SourceGrantDO::getTerminalId, old.getTerminalId()).eq(SourceGrantDO::getProjectId, old.getProjectId())
                .eq(SourceGrantDO::getVehicleId, old.getVehicleId()));
        if (oldGrant == null || !now.isAfter(old.getValidFrom())) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        if (Boolean.TRUE.equals(oldGrant.getEnabled()) && grants.update(null, Wrappers.<SourceGrantDO>lambdaUpdate()
                .eq(SourceGrantDO::getTenantId, tenant).eq(SourceGrantDO::getId, oldGrant.getId())
                .set(SourceGrantDO::getEnabled, false)) != 1) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        if (installations.update(null, Wrappers.<DeviceInstallationDO>lambdaUpdate()
                .eq(DeviceInstallationDO::getTenantId, tenant).eq(DeviceInstallationDO::getId, old.getId())
                .isNull(DeviceInstallationDO::getValidTo).set(DeviceInstallationDO::getValidTo, now)
                .set(DeviceInstallationDO::getUpdater, String.valueOf(SecurityFrameworkUtils.getLoginUserId()))) != 1) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
    }

    private void requireStockOrProject(DeviceDO row, DeviceInstallationDO latest, long project) {
        if (row == null || (latest != null ? latest.getProjectId() != project
                : !Objects.equals(row.getCreator(), String.valueOf(SecurityFrameworkUtils.getLoginUserId())))) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        }
    }

    private static Long id(DeviceInstallationDO row) {
        return row == null ? null : row.getId();
    }

    private DeviceInstallationDO latest(long tenant, long deviceId) {
        return installations.selectOne(Wrappers.<DeviceInstallationDO>lambdaQuery()
                .eq(DeviceInstallationDO::getTenantId, tenant).eq(DeviceInstallationDO::getDeviceId, deviceId)
                .orderByDesc(DeviceInstallationDO::getVersion).last("LIMIT 1"));
    }

    private LambdaQueryWrapper<DeviceDO> device(long tenant, long id) {
        return Wrappers.<DeviceDO>lambdaQuery().eq(DeviceDO::getTenantId, tenant).eq(DeviceDO::getId, id);
    }

    private LambdaQueryWrapper<SourceGrantDO> source(long tenant, DeviceDO row) {
        return Wrappers.<SourceGrantDO>lambdaQuery().eq(SourceGrantDO::getTenantId, tenant)
                .eq(SourceGrantDO::getIssuer, row.getIssuer()).eq(SourceGrantDO::getDeviceUid, row.getDeviceUid());
    }

    private void requireUniqueDevice(long tenant, String deviceCode, String issuer, String deviceUid, Long excludeId) {
        if (deviceCode != null && !deviceCode.isBlank() && devices.selectCount(Wrappers.<DeviceDO>lambdaQuery()
                .eq(DeviceDO::getTenantId, tenant)
                .eq(DeviceDO::getDeviceCode, deviceCode.strip())
                .ne(excludeId != null, DeviceDO::getId, excludeId)) > 0) {
            throw invalidParamException("设备编码已存在");
        }
        if (issuer != null && deviceUid != null && devices.selectCount(Wrappers.<DeviceDO>lambdaQuery()
                .eq(DeviceDO::getTenantId, tenant)
                .eq(DeviceDO::getIssuer, issuer.getBytes(StandardCharsets.US_ASCII))
                .eq(DeviceDO::getDeviceUid, deviceUid.getBytes(StandardCharsets.US_ASCII))
                .ne(excludeId != null, DeviceDO::getId, excludeId)) > 0) {
            throw invalidParamException("设备UID已存在");
        }
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<DeviceRespVO> page(DevicePageReqVO input, boolean history) {
        var scope = access.currentScope().orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN));
        if (scope.projects().isEmpty()) return PageResult.empty();
        if (history) {
            var found = installations.selectPage(input, Wrappers.<DeviceInstallationDO>lambdaQuery()
                    .eq(DeviceInstallationDO::getTenantId, scope.tenantId())
                    .in(DeviceInstallationDO::getProjectId, scope.projects())
                    .eq(input.getProjectId() != null, DeviceInstallationDO::getProjectId, input.getProjectId())
                    .eq(input.getDeviceId() != null, DeviceInstallationDO::getDeviceId, input.getDeviceId())
                    .orderByDesc(DeviceInstallationDO::getId));
            Map<Long, String> projectNames = access.projectNames(found.getList().stream()
                    .map(DeviceInstallationDO::getProjectId).collect(Collectors.toSet()));
            Map<Long, String> plateNumbers = plateNumbers(scope.tenantId(), scope.projects(), found.getList());
            return new PageResult<>(found.getList().stream().map(i ->
                    DeviceRespVO.from(devices.selectOne(device(scope.tenantId(), i.getDeviceId())), i,
                            projectNames.get(i.getProjectId()), plateNumbers.get(i.getId()))).toList(),
                    found.getTotal());
        }
        var query = Wrappers.<DeviceDO>lambdaQuery().eq(DeviceDO::getTenantId, scope.tenantId())
                .eq(input.getDeviceId() != null, DeviceDO::getId, input.getDeviceId());
        // Correlate against the latest authorized install. Creator-only stock has no project relationship yet.
        var authorized = scope.projects().stream().filter(p -> input.getProjectId() == null || p.equals(input.getProjectId())).toList();
        if (authorized.isEmpty()) return PageResult.empty();
        query.and(q -> {
            var keySql = "SELECT last_install.device_id FROM sanitation_device_installation last_install "
                    + "WHERE last_install.tenant_id={0} AND last_install.deleted=0 "
                    + "AND NOT EXISTS (SELECT 1 FROM sanitation_device_installation later WHERE later.tenant_id=last_install.tenant_id "
                    + "AND later.device_id=last_install.device_id AND later.version>last_install.version) AND last_install.project_id IN ";
            var placeholders = java.util.stream.IntStream.rangeClosed(1, authorized.size())
                    .mapToObj(i -> "{" + i + "}").collect(java.util.stream.Collectors.joining(",", "(", ")"));
            var args = new java.util.ArrayList<Object>();
            args.add(scope.tenantId());
            args.addAll(authorized);
            q.apply("id IN (" + keySql + placeholders + ")", args.toArray());
            if (input.getProjectId() == null) q.or().eq(DeviceDO::getCreator, String.valueOf(SecurityFrameworkUtils.getLoginUserId()))
                    .apply("NOT EXISTS (SELECT 1 FROM sanitation_device_installation i "
                            + "WHERE i.tenant_id={0} AND i.device_id=sanitation_device.id)", scope.tenantId());
        });
        var result = devices.selectPage(input, query.orderByDesc(DeviceDO::getId));
        Map<Long, DeviceInstallationDO> latestByDevice = new LinkedHashMap<>();
        result.getList().forEach(row -> latestByDevice.put(row.getId(), latest(scope.tenantId(), row.getId())));
        List<DeviceInstallationDO> installed = latestByDevice.values().stream().filter(Objects::nonNull).toList();
        Set<Long> projectIds = installed.stream()
                .map(DeviceInstallationDO::getProjectId).collect(Collectors.toSet());
        Map<Long, String> projectNames = projectIds.isEmpty() ? Map.of() : access.projectNames(projectIds);
        Map<Long, String> plateNumbers = plateNumbers(scope.tenantId(), Set.copyOf(authorized), installed);
        List<DeviceRespVO> rows = result.getList().stream().map(row -> {
            var install = latestByDevice.get(row.getId());
            return DeviceRespVO.from(row, install,
                    install == null ? null : projectNames.get(install.getProjectId()),
                    install == null ? null : plateNumbers.get(install.getId()));
        }).toList();
        return new PageResult<>(rows, result.getTotal());
    }

    private record VehicleKey(long projectId, long vehicleId) {
    }

    private Map<Long, String> plateNumbers(long tenant, Set<Long> authorizedProjects,
                                           Collection<DeviceInstallationDO> source) {
        if (source.isEmpty()) return Map.of();
        Set<Long> currentVehicles = new HashSet<>();
        Set<Long> currentProjects = new HashSet<>();
        Set<Long> historicalVehicles = new HashSet<>();
        Set<Long> historicalProjects = new HashSet<>();
        LocalDateTime minTarget = null;
        LocalDateTime maxTarget = null;
        List<DeviceInstallationDO> eligible = new ArrayList<>();
        for (DeviceInstallationDO install : source) {
            if (install == null || install.getValidFrom() == null
                    || !authorizedProjects.contains(install.getProjectId())) continue;
            eligible.add(install);
            if (install.getValidTo() == null) {
                currentVehicles.add(install.getVehicleId());
                currentProjects.add(install.getProjectId());
            } else {
                historicalVehicles.add(install.getVehicleId());
                historicalProjects.add(install.getProjectId());
                if (minTarget == null || install.getValidFrom().isBefore(minTarget)) {
                    minTarget = install.getValidFrom();
                }
                if (maxTarget == null || install.getValidFrom().isAfter(maxTarget)) {
                    maxTarget = install.getValidFrom();
                }
            }
        }
        if (eligible.isEmpty()) return Map.of();

        Map<VehicleKey, VehicleHistoryDO> current = new HashMap<>();
        if (!currentVehicles.isEmpty()) {
            Map<VehicleKey, List<VehicleHistoryDO>> grouped = new HashMap<>();
            vehicleHistory.selectList(Wrappers.<VehicleHistoryDO>lambdaQuery()
                            .eq(VehicleHistoryDO::getTenantId, tenant)
                            .in(VehicleHistoryDO::getVehicleId, currentVehicles)
                            .in(VehicleHistoryDO::getProjectId, currentProjects)
                            .isNull(VehicleHistoryDO::getValidTo))
                    .forEach(row -> grouped.computeIfAbsent(
                            new VehicleKey(row.getProjectId(), row.getVehicleId()), key -> new ArrayList<>()).add(row));
            grouped.forEach((key, rows) -> {
                if (rows.size() == 1) current.put(key, rows.get(0));
            });
        }

        Map<VehicleKey, List<VehicleHistoryDO>> historical = new HashMap<>();
        if (!historicalVehicles.isEmpty()) {
            LocalDateTime lowerTarget = minTarget;
            LocalDateTime upperTarget = maxTarget;
            vehicleHistory.selectList(Wrappers.<VehicleHistoryDO>lambdaQuery()
                            .eq(VehicleHistoryDO::getTenantId, tenant)
                            .in(VehicleHistoryDO::getVehicleId, historicalVehicles)
                            .in(VehicleHistoryDO::getProjectId, historicalProjects)
                            .le(VehicleHistoryDO::getValidFrom, upperTarget)
                            .and(query -> query.isNull(VehicleHistoryDO::getValidTo)
                                    .or().gt(VehicleHistoryDO::getValidTo, lowerTarget)))
                    .forEach(row -> historical.computeIfAbsent(
                            new VehicleKey(row.getProjectId(), row.getVehicleId()), key -> new ArrayList<>()).add(row));
        }

        Map<Long, String> result = new LinkedHashMap<>();
        for (DeviceInstallationDO install : eligible) {
            VehicleKey key = new VehicleKey(install.getProjectId(), install.getVehicleId());
            String plate = null;
            if (install.getValidTo() == null) {
                var row = current.get(key);
                if (row != null) plate = row.getPlateNumber();
            } else {
                List<VehicleHistoryDO> matches = historical.getOrDefault(key, List.of()).stream()
                        .filter(row -> !install.getValidFrom().isBefore(row.getValidFrom())
                                && (row.getValidTo() == null || install.getValidFrom().isBefore(row.getValidTo())))
                        .toList();
                if (matches.size() == 1) plate = matches.get(0).getPlateNumber();
            }
            if (plate != null) result.put(install.getId(), plate);
        }
        return result;
    }
}
