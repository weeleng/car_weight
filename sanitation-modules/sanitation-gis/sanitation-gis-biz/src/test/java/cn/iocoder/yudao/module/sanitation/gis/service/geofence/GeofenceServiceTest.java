package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.GeofenceVO.VersionResult;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.GeofenceDO;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.GeofenceVersionDO;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceGeometry.Coordinate;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceRules.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeofenceServiceTest {
    private static final long TENANT = 10L, PROJECT = 101L, GEOFENCE = 501L, ACTOR = 77L;
    private static final String REQUEST = "11111111-1111-4111-8111-111111111111";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 28, 0, 0);

    @Mock private GeofenceMapper geofences;
    @Mock private GeofenceVersionMapper versions;
    @Mock private ProjectAccessApi access;
    @Mock private GeofencePermissions permissions;

    private GeofenceService service;

    @BeforeEach
    void setUp() {
        service = new GeofenceService(geofences, versions, access, permissions);
        lenient().when(permissions.requireWriteBeforeLock(PROJECT)).thenReturn(TENANT);
        lenient().when(permissions.requireWriteAfterLock(PROJECT)).thenReturn(TENANT);
        lenient().when(permissions.actor()).thenReturn(ACTOR);
        lenient().when(geofences.databaseTime()).thenReturn(NOW);
    }

    @Test
    void createLocksFlushesReauthorizesAndAppendsMasterAndFirstVersion() {
        when(versions.selectByRequest(TENANT, PROJECT, REQUEST)).thenReturn(null);
        when(geofences.selectByCode(TENANT, PROJECT, "AREA_01")).thenReturn(null);
        when(geofences.insert(any(GeofenceDO.class))).thenAnswer(invocation -> {
            ((GeofenceDO) invocation.getArgument(0)).setId(GEOFENCE);
            return 1;
        });
        when(versions.insert(any(GeofenceVersionDO.class))).thenAnswer(invocation -> {
            ((GeofenceVersionDO) invocation.getArgument(0)).setId(601L);
            return 1;
        });
        CreateCommand command = command();

        VersionResult result = service.create(command);

        assertEquals("501", result.geofenceId());
        assertEquals(1, result.version());
        assertEquals("ENABLED", result.areaStatus());
        ArgumentCaptor<GeofenceVersionDO> captured = ArgumentCaptor.forClass(GeofenceVersionDO.class);
        verify(versions).insert(captured.capture());
        GeofenceVersionDO row = captured.getValue();
        assertEquals(1, row.getVersion());
        assertEquals(1, row.getActionType());
        assertEquals(1, row.getAreaStatus());
        assertEquals("AREA_01", command.code());
        assertEquals(4, row.getVertexCount());
        assertEquals(GeofenceRules.digest(command, ACTOR), row.getRequestSha256());
        assertEquals(REQUEST, row.getRequestId());
        InOrder order = inOrder(permissions, access, geofences, versions);
        order.verify(permissions).requireWriteBeforeLock(PROJECT);
        order.verify(access).lockProject(PROJECT);
        order.verify(geofences).flushSessionCache();
        order.verify(permissions).requireWriteAfterLock(PROJECT);
        order.verify(geofences).insert(any(GeofenceDO.class));
        order.verify(versions).insert(any(GeofenceVersionDO.class));
    }

    @Test
    void matchingCreateReplayReturnsOriginalVersionWithoutWrites() {
        CreateCommand command = command();
        GeofenceVersionDO prior = version(1, 1, 1, NOW);
        prior.setRequestSha256(GeofenceRules.digest(command, ACTOR));
        when(versions.selectByRequest(TENANT, PROJECT, REQUEST)).thenReturn(prior);

        VersionResult result = service.create(command);

        assertEquals("601", result.versionId());
        assertEquals(1, result.version());
        verify(geofences, never()).insert(any(GeofenceDO.class));
        verify(versions, never()).insert(any(GeofenceVersionDO.class));
    }

    @Test
    void reusedRequestForDifferentActionOrContentIsRejectedAndZeroWrite() {
        CreateCommand command = command();
        GeofenceVersionDO prior = version(1, 2, 1, NOW);
        prior.setActionType(2);
        prior.setRequestSha256(GeofenceRules.digest(command, ACTOR));
        when(versions.selectByRequest(TENANT, PROJECT, REQUEST)).thenReturn(prior);

        ServiceException error = assertThrows(ServiceException.class, () -> service.create(command));
        assertEquals(BAD_REQUEST.getCode(), error.getCode());
        verify(geofences, never()).insert(any(GeofenceDO.class));
        verify(versions, never()).insert(any(GeofenceVersionDO.class));
    }

    @Test
    void lockRevocationRejectsBeforeAnyPrivilegedWrite() {
        when(permissions.requireWriteAfterLock(PROJECT)).thenThrow(new ServiceException(FORBIDDEN));

        assertThrows(ServiceException.class, () -> service.create(command()));

        verify(access).lockProject(PROJECT);
        verify(geofences, never()).insert(any(GeofenceDO.class));
        verify(versions, never()).insert(any(GeofenceVersionDO.class));
    }

    @Test
    void reviseDisableEnableAreStrictlyAppendOnlyAndTimeRegressionsFail() {
        GeofenceDO master = new GeofenceDO();
        master.setId(GEOFENCE);
        master.setProjectId(PROJECT);
        master.setGeofenceCode("AREA_01");
        master.setAreaType(1);
        when(geofences.selectScoped(TENANT, PROJECT, GEOFENCE)).thenReturn(master);
        when(versions.selectByRequest(eq(TENANT), eq(PROJECT), any())).thenReturn(null);
        when(versions.countInvalidSequences(TENANT, PROJECT, List.of(GEOFENCE))).thenReturn(0L);
        when(versions.insert(any(GeofenceVersionDO.class))).thenAnswer(invocation -> {
            ((GeofenceVersionDO) invocation.getArgument(0)).setId(602L);
            return 1;
        });
        GeofenceVersionDO v1 = version(1, 1, 1, NOW.minusMinutes(2));
        when(versions.latest(TENANT, PROJECT, GEOFENCE)).thenReturn(v1);

        VersionResult revised = service.revise(new ReviseCommand(PROJECT, GEOFENCE, 1,
                "22222222-2222-4222-8222-222222222222", "revise", shape("100.005")));
        assertEquals(2, revised.version());
        GeofenceVersionDO v2 = version(2, 2, 1, NOW.minusMinutes(1));
        when(versions.latest(TENANT, PROJECT, GEOFENCE)).thenReturn(v2);

        VersionResult disabled = service.changeStatus(new StatusCommand(PROJECT, GEOFENCE, 2,
                "33333333-3333-4333-8333-333333333333", "disable", ActionType.DISABLE));
        assertEquals(3, disabled.version());
        assertEquals("DISABLED", disabled.areaStatus());
        GeofenceVersionDO v3 = version(3, 3, 2, NOW.minusSeconds(30));
        when(versions.latest(TENANT, PROJECT, GEOFENCE)).thenReturn(v3);

        VersionResult enabled = service.changeStatus(new StatusCommand(PROJECT, GEOFENCE, 3,
                "44444444-4444-4444-8444-444444444444", "enable", ActionType.ENABLE));
        assertEquals(4, enabled.version());
        assertEquals("ENABLED", enabled.areaStatus());

        when(versions.latest(TENANT, PROJECT, GEOFENCE)).thenReturn(version(4, 4, 1, NOW));
        assertThrows(ServiceException.class, () -> service.revise(new ReviseCommand(PROJECT, GEOFENCE, 4,
                "55555555-5555-4555-8555-555555555555", "regressed clock", shape("100.006"))));
    }

    private static CreateCommand command() {
        return new CreateCommand(PROJECT, "AREA_01", AreaType.SERVICE_AREA, 0, REQUEST, "G26", shape("100.01"));
    }

    private static Shape shape(String east) {
        List<Coordinate> coordinates = List.of(
                GeofenceGeometry.coordinate("100", "20"),
                GeofenceGeometry.coordinate(east, "20"),
                GeofenceGeometry.coordinate(east, "20.01"),
                GeofenceGeometry.coordinate("100", "20.01"));
        return new Shape("服务区域", CoordinateSystem.WGS84, GeofenceGeometry.polygon(coordinates),
                SourceProvider.FIELD_SURVEY, "项目资料");
    }

    private static GeofenceVersionDO version(int id, int version, int status, LocalDateTime effective) {
        GeofenceVersionDO row = new GeofenceVersionDO();
        row.setId(601L); row.setProjectId(PROJECT); row.setGeofenceId(GEOFENCE); row.setVersion(version);
        row.setAreaName("服务区域"); row.setAreaStatus(status); row.setActionType(1);
        row.setCoordinateSystem(1); row.setVertexCount(4);
        row.setPolygonJson(shape("100.01").polygon().canonicalJson());
        row.setSourceProvider("FIELD_SURVEY"); row.setSourceReference("项目资料"); row.setReason("test");
        row.setEffectiveFrom(effective); row.setActorUserId(ACTOR); row.setRequestId(REQUEST);
        row.setRequestSha256("x".repeat(64));
        return row;
    }
}
