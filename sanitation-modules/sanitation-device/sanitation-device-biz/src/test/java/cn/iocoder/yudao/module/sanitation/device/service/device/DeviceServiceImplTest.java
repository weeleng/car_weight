package cn.iocoder.yudao.module.sanitation.device.service.device;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.device.vo.DevicePageReqVO;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.device.vo.DeviceSaveReqVO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.device.DeviceDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.deviceinstallation.DeviceInstallationDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory.VehicleHistoryDO;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.device.DeviceMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.deviceinstallation.DeviceInstallationMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.SourceGrantMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.TerminalMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehicle.VehicleMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehiclehistory.VehicleHistoryMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceServiceImplTest {
    private static final long TENANT = 7L;
    private static final long PROJECT = 11L;

    @Mock
    private ProjectAccessApi access;
    @Mock
    private DeviceMapper devices;
    @Mock
    private DeviceInstallationMapper installations;
    @Mock
    private VehicleMapper vehicles;
    @Mock
    private VehicleHistoryMapper vehicleHistory;
    @Mock
    private TerminalMapper terminals;
    @Mock
    private SourceGrantMapper grants;

    private DeviceServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, DeviceDO.class);
        TableInfoHelper.initTableInfo(assistant, DeviceInstallationDO.class);
        TableInfoHelper.initTableInfo(assistant, VehicleHistoryDO.class);
    }

    @BeforeEach
    void setUp() {
        service = new DeviceServiceImpl(access, devices, installations, vehicles, vehicleHistory, terminals, grants);
    }

    @Test
    void createRejectsDuplicateDeviceCode() {
        when(access.requireTenant()).thenReturn(TENANT);
        when(devices.selectCount(any())).thenReturn(1L);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> service.create(req("DEV-1", "ISS", "UID-1")));

        assertEquals(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), exception.getCode());
        assertEquals("设备编码已存在", exception.getMessage());
        verify(devices, never()).insert(any(DeviceDO.class));
    }

    @Test
    void createRejectsDuplicateIssuerAndDeviceUidPair() {
        when(access.requireTenant()).thenReturn(TENANT);
        when(devices.selectCount(any())).thenReturn(0L, 1L);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> service.create(req("DEV-2", "ISS", "UID-2")));

        assertEquals(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), exception.getCode());
        assertEquals("设备UID已存在", exception.getMessage());
        verify(devices, never()).insert(any(DeviceDO.class));
    }

    @Test
    void pageAddsProjectNameAndCurrentVehiclePlateWithoutRemovingIds() {
        DeviceDO device = device();
        DeviceInstallationDO install = installation();
        VehicleHistoryDO currentVehicle = new VehicleHistoryDO();
        currentVehicle.setTenantId(TENANT);
        currentVehicle.setProjectId(PROJECT);
        currentVehicle.setVehicleId(12L);
        currentVehicle.setPlateNumber("苏A12345");
        currentVehicle.setValidFrom(LocalDateTime.now().minusDays(1));
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(TENANT, Set.of(PROJECT))));
        when(devices.selectPage(any(DevicePageReqVO.class), any()))
                .thenReturn(new PageResult<>(List.of(device), 1L));
        when(installations.selectOne(any())).thenReturn(install);
        when(access.projectNames(any())).thenReturn(Map.of(PROJECT, "绿洁项目"));
        when(vehicleHistory.selectList(any())).thenReturn(List.of(currentVehicle));

        var page = service.page(new DevicePageReqVO(), false);

        assertEquals(1, page.getList().size());
        assertEquals(PROJECT, page.getList().get(0).projectId());
        assertEquals("绿洁项目", page.getList().get(0).projectName());
        assertEquals(12L, page.getList().get(0).vehicleId());
        assertEquals("苏A12345", page.getList().get(0).vehiclePlateNumber());
    }

    @Test
    void historyPageResolvesEndedInstallationPlateAtInstallStartWithinSameProject() {
        DeviceInstallationDO oldInstall = installation();
        oldInstall.setId(31L);
        oldInstall.setValidTo(oldInstall.getValidFrom().plusHours(2));
        DeviceInstallationDO noMatch = installation();
        noMatch.setId(32L);
        noMatch.setDeviceId(21L);
        noMatch.setVehicleId(13L);
        noMatch.setValidTo(noMatch.getValidFrom().plusHours(2));
        DeviceDO firstDevice = device();
        DeviceDO secondDevice = device();
        secondDevice.setId(21L);
        secondDevice.setDeviceCode("DEV-21");
        var matched = historyRow(PROJECT, 12L, "苏AOLD", oldInstall.getValidFrom().minusHours(1),
                oldInstall.getValidFrom().plusHours(1));
        var moved = historyRow(12L, 12L, "苏BNEW", oldInstall.getValidFrom().plusHours(1), null);
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(TENANT, Set.of(PROJECT))));
        when(installations.selectPage(any(DevicePageReqVO.class), any()))
                .thenReturn(new PageResult<>(List.of(oldInstall, noMatch), 2L));
        when(devices.selectOne(any())).thenReturn(firstDevice, secondDevice);
        when(access.projectNames(any())).thenReturn(Map.of(PROJECT, "绿洁项目"));
        when(vehicleHistory.selectList(any())).thenReturn(List.of(matched, moved));

        var page = service.page(new DevicePageReqVO(), true);

        assertEquals(2, page.getList().size());
        assertEquals("苏AOLD", page.getList().get(0).vehiclePlateNumber());
        assertEquals(12L, page.getList().get(0).vehicleId());
        assertNull(page.getList().get(1).vehiclePlateNumber());
        assertEquals(13L, page.getList().get(1).vehicleId());
        verify(vehicleHistory, times(1)).selectList(any());
    }

    @Test
    void currentDeviceDoesNotUseVehiclePlateFromAnotherProject() {
        DeviceDO device = device();
        DeviceInstallationDO install = installation();
        var otherProjectCurrent = historyRow(12L, 12L, "苏BNEW", LocalDateTime.now().minusDays(2), null);
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(TENANT, Set.of(PROJECT))));
        when(devices.selectPage(any(DevicePageReqVO.class), any()))
                .thenReturn(new PageResult<>(List.of(device), 1L));
        when(installations.selectOne(any())).thenReturn(install);
        when(access.projectNames(any())).thenReturn(Map.of(PROJECT, "绿洁项目"));
        when(vehicleHistory.selectList(any())).thenReturn(List.of(otherProjectCurrent));

        var page = service.page(new DevicePageReqVO(), false);

        assertEquals(12L, page.getList().get(0).vehicleId());
        assertNull(page.getList().get(0).vehiclePlateNumber());
    }

    @Test
    void historyPageReturnsNullWhenHistoricalVehicleMatchIsAmbiguous() {
        DeviceInstallationDO install = installation();
        install.setValidTo(install.getValidFrom().plusHours(2));
        var first = historyRow(PROJECT, 12L, "苏A11111", install.getValidFrom().minusHours(1), null);
        var second = historyRow(PROJECT, 12L, "苏A22222", install.getValidFrom().minusMinutes(1), null);
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(TENANT, Set.of(PROJECT))));
        when(installations.selectPage(any(DevicePageReqVO.class), any()))
                .thenReturn(new PageResult<>(List.of(install), 1L));
        when(devices.selectOne(any())).thenReturn(device());
        when(access.projectNames(any())).thenReturn(Map.of(PROJECT, "绿洁项目"));
        when(vehicleHistory.selectList(any())).thenReturn(List.of(first, second));

        var page = service.page(new DevicePageReqVO(), true);

        assertEquals(12L, page.getList().get(0).vehicleId());
        assertNull(page.getList().get(0).vehiclePlateNumber());
    }

    @Test
    void historyPageDoesNotUseVehicleHistoryFromAnotherProject() {
        DeviceInstallationDO install = installation();
        install.setValidTo(install.getValidFrom().plusHours(2));
        var otherProject = historyRow(12L, 12L, "苏BOTHER", install.getValidFrom().minusHours(1), null);
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(TENANT, Set.of(PROJECT))));
        when(installations.selectPage(any(DevicePageReqVO.class), any()))
                .thenReturn(new PageResult<>(List.of(install), 1L));
        when(devices.selectOne(any())).thenReturn(device());
        when(access.projectNames(any())).thenReturn(Map.of(PROJECT, "绿洁项目"));
        when(vehicleHistory.selectList(any())).thenReturn(List.of(otherProject));

        var page = service.page(new DevicePageReqVO(), true);

        assertEquals(12L, page.getList().get(0).vehicleId());
        assertNull(page.getList().get(0).vehiclePlateNumber());
    }

    @Test
    void pageKeepsUninstalledStockDeviceWithoutNullPointer() {
        DeviceDO stock = device();
        stock.setId(21L);
        stock.setDeviceCode("STOCK-21");
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(TENANT, Set.of(PROJECT))));
        when(devices.selectPage(any(DevicePageReqVO.class), any()))
                .thenReturn(new PageResult<>(List.of(stock), 1L));

        var page = service.page(new DevicePageReqVO(), false);

        assertEquals(1, page.getList().size());
        assertEquals(21L, page.getList().get(0).id());
        assertNull(page.getList().get(0).projectId());
        assertNull(page.getList().get(0).projectName());
        assertNull(page.getList().get(0).vehicleId());
        assertNull(page.getList().get(0).vehiclePlateNumber());
    }

    private static DeviceSaveReqVO req(String code, String issuer, String uid) {
        return new DeviceSaveReqVO(null, PROJECT, null, null, null, null, null,
                code, "车载终端", issuer, uid, null, null, null, null);
    }

    private static DeviceDO device() {
        DeviceDO row = new DeviceDO();
        row.setId(20L);
        row.setTenantId(TENANT);
        row.setDeviceCode("DEV-20");
        row.setDeviceName("演示终端");
        row.setIssuer("ISS".getBytes(StandardCharsets.US_ASCII));
        row.setDeviceUid("UID-20".getBytes(StandardCharsets.US_ASCII));
        row.setStatus(0);
        return row;
    }

    private static DeviceInstallationDO installation() {
        DeviceInstallationDO row = new DeviceInstallationDO();
        row.setId(30L);
        row.setTenantId(TENANT);
        row.setDeviceId(20L);
        row.setProjectId(PROJECT);
        row.setVehicleId(12L);
        row.setVersion(1L);
        row.setValidFrom(LocalDateTime.now().minusDays(1));
        return row;
    }

    private static VehicleHistoryDO historyRow(long project, long vehicle, String plate,
                                               LocalDateTime from, LocalDateTime to) {
        VehicleHistoryDO row = new VehicleHistoryDO();
        row.setTenantId(TENANT);
        row.setProjectId(project);
        row.setVehicleId(vehicle);
        row.setPlateNumber(plate);
        row.setValidFrom(from);
        row.setValidTo(to);
        return row;
    }
}
