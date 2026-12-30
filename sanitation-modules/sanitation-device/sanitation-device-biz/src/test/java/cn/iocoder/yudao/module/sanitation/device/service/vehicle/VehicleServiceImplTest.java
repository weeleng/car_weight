package cn.iocoder.yudao.module.sanitation.device.service.vehicle;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle.vo.VehiclePageReqVO;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle.vo.VehicleSaveReqVO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehicle.VehicleDO;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory.VehicleHistoryDO;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.deviceinstallation.DeviceInstallationMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal.SourceGrantMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehicle.VehicleMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehiclehistory.VehicleHistoryMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehicleServiceImplTest {
    private static final long TENANT = 7L;
    private static final long PROJECT = 11L;
    private static final long VEHICLE = 10L;

    @Mock
    private ProjectAccessApi access;
    @Mock
    private VehicleMapper vehicles;
    @Mock
    private VehicleHistoryMapper history;
    @Mock
    private DeviceInstallationMapper installations;
    @Mock
    private SourceGrantMapper grants;

    private VehicleServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, VehicleDO.class);
        TableInfoHelper.initTableInfo(assistant, VehicleHistoryDO.class);
    }

    @BeforeEach
    void setUp() {
        service = new VehicleServiceImpl(access, vehicles, history, installations, grants);
    }

    @Test
    void createRejectsExistingActivePlateBeforeInserting() {
        when(access.requireTenant()).thenReturn(TENANT);
        when(history.existsActivePlate(TENANT, "苏A12345", null)).thenReturn(true);

        ServiceException exception = assertThrows(ServiceException.class, () -> service.create(
                new VehicleSaveReqVO(null, "V-1", PROJECT, " 苏A12345 ", "KITCHEN", null, null, null)));

        assertEquals(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), exception.getCode());
        assertEquals("车牌号已存在", exception.getMessage());
        verify(vehicles, never()).insert(any(VehicleDO.class));
        verify(history, never()).insert(any(VehicleHistoryDO.class));
        InOrder order = inOrder(access, history);
        order.verify(access).requireTenant();
        order.verify(access).lockCurrentTenant();
        order.verify(access).lockProject(PROJECT);
        order.verify(history).existsActivePlate(TENANT, "苏A12345", null);
    }

    @Test
    void assignRejectsDuplicatePlateAndExcludesCurrentVehicleFromCheck() {
        stubCurrentVehicle();
        when(history.existsActivePlate(TENANT, "苏B22222", VEHICLE)).thenReturn(true);

        assertThrows(ServiceException.class, () -> service.assign(
                new VehicleSaveReqVO(VEHICLE, "V-10", PROJECT, "苏B22222", "KITCHEN", 1L, 0, null)));

        verify(history).existsActivePlate(TENANT, "苏B22222", VEHICLE);
        verify(history, never()).update(any(VehicleHistoryDO.class), any());
        verify(history, never()).insert(any(VehicleHistoryDO.class));
        InOrder order = inOrder(access, vehicles, history);
        order.verify(access).lockCurrentTenant();
        order.verify(access).lockProject(PROJECT);
        order.verify(vehicles).lock(VEHICLE, TENANT);
        order.verify(history).existsActivePlate(TENANT, "苏B22222", VEHICLE);
    }

    @Test
    void updateRejectsDuplicatePlateButExcludesTheEditedVehicle() {
        stubCurrentVehicle();
        when(history.existsActivePlate(TENANT, "苏C33333", VEHICLE)).thenReturn(true);

        assertThrows(ServiceException.class, () -> service.update(
                new VehicleSaveReqVO(VEHICLE, "V-10", PROJECT, "苏C33333", "KITCHEN", 1L, 0, null)));

        verify(history).existsActivePlate(TENANT, "苏C33333", VEHICLE);
        verify(vehicles, never()).update(any(VehicleDO.class), any());
        InOrder order = inOrder(access, vehicles, history);
        order.verify(access).lockCurrentTenant();
        order.verify(access).lockProject(PROJECT);
        order.verify(vehicles).lock(VEHICLE, TENANT);
        order.verify(history).existsActivePlate(TENANT, "苏C33333", VEHICLE);
    }

    @Test
    void updatePassesWhenOnlyTheCurrentVehicleOwnsThePlate() {
        stubCurrentVehicle();
        when(history.existsActivePlate(TENANT, "苏A12345", VEHICLE)).thenReturn(false);

        service.update(new VehicleSaveReqVO(VEHICLE, "V-10", PROJECT, "苏A12345", "KITCHEN", 1L, 0, null));

        verify(history).existsActivePlate(TENANT, "苏A12345", VEHICLE);
        verify(vehicles).update(isNull(), any());
    }

    @Test
    void pageAddsAuthorizedProjectNameWithoutRemovingIds() {
        VehicleHistoryDO row = history();
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(TENANT, Set.of(PROJECT))));
        when(history.selectPage(any(VehiclePageReqVO.class), any()))
                .thenReturn(new PageResult<>(List.of(row), 1L));
        when(vehicles.selectList(any())).thenReturn(List.of(vehicle()));
        when(access.projectNames(any())).thenReturn(Map.of(PROJECT, "绿洁项目"));

        var page = service.page(new VehiclePageReqVO(), false);

        assertEquals(1, page.getList().size());
        assertEquals(PROJECT, page.getList().get(0).projectId());
        assertEquals("绿洁项目", page.getList().get(0).projectName());
    }

    @Test
    void searchReturnsPlateAndProjectForAuthorizedScope() {
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(TENANT, Set.of(PROJECT))));
        when(history.selectList(any())).thenReturn(List.of(history()));
        when(vehicles.selectList(any())).thenReturn(List.of(vehicle()));
        when(access.projectNames(any())).thenReturn(Map.of(PROJECT, "绿洁项目"));

        var result = service.search("苏A", PROJECT);

        assertEquals(1, result.size());
        assertEquals(VEHICLE, result.get(0).id());
        assertEquals("苏A12345", result.get(0).plateNumber());
        assertEquals("绿洁项目", result.get(0).projectName());
        assertEquals(0, result.get(0).status());
        verify(access).requireProject(PROJECT);
    }

    @Test
    void searchRejectsOneCharacterBeforeQuerying() {
        assertThrows(ServiceException.class, () -> service.search("A", null));
        verify(history, never()).selectList(any());
        verify(vehicles, never()).selectList(any());
        verify(access, never()).currentScope();
    }

    @Test
    void historySearchMapsMatchedHistoryWithoutReadingCurrentVehicleState() {
        VehicleHistoryDO matched = history();
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(TENANT, Set.of(PROJECT))));
        when(history.searchDistinctHistory(TENANT, List.of(PROJECT), "苏A", 10)).thenReturn(List.of(matched));
        when(access.projectNames(any())).thenReturn(Map.of(PROJECT, "绿洁项目"));

        var result = service.searchHistory(" 苏A ", null);

        assertEquals(1, result.size());
        assertEquals(VEHICLE, result.get(0).id());
        assertEquals("苏A12345", result.get(0).plateNumber());
        assertEquals(PROJECT, result.get(0).projectId());
        assertEquals("绿洁项目", result.get(0).projectName());
        assertNull(result.get(0).vehicleCode());
        assertNull(result.get(0).wasteType());
        assertNull(result.get(0).status());
        verify(vehicles, never()).selectList(any());
    }

    @Test
    void historySearchRejectsUnauthorizedProjectAndShortKeyword() {
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(TENANT, Set.of(PROJECT))));
        ServiceException unauthorized = assertThrows(ServiceException.class,
                () -> service.searchHistory("苏A", 99L));
        assertEquals(GlobalErrorCodeConstants.FORBIDDEN.getCode(), unauthorized.getCode());
        verifyNoInteractions(history, vehicles);

        service = new VehicleServiceImpl(access, vehicles, history, installations, grants);
        assertThrows(ServiceException.class, () -> service.searchHistory("A", null));
        verify(history, never()).searchDistinctHistory(anyLong(), any(), anyString(), anyInt());
    }

    private void stubCurrentVehicle() {
        when(access.requireTenant()).thenReturn(TENANT);
        when(history.selectOne(any())).thenReturn(history());
        when(vehicles.lock(VEHICLE, TENANT)).thenReturn(vehicle());
    }

    private static VehicleHistoryDO history() {
        VehicleHistoryDO row = new VehicleHistoryDO();
        row.setId(101L);
        row.setTenantId(TENANT);
        row.setVehicleId(VEHICLE);
        row.setProjectId(PROJECT);
        row.setVersion(1L);
        row.setPlateNumber("苏A12345");
        row.setWasteType("KITCHEN");
        row.setValidFrom(LocalDateTime.now().minusHours(1));
        return row;
    }

    private static VehicleDO vehicle() {
        VehicleDO row = new VehicleDO();
        row.setId(VEHICLE);
        row.setTenantId(TENANT);
        row.setVehicleCode("V-10");
        row.setStatus(0);
        return row;
    }
}
