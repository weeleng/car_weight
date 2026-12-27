package cn.iocoder.yudao.module.sanitation.gis.service;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.api.TrackVehicleApi;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.TrackPointDO;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.TrackInboxMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.TrackPointMapper;
import cn.iocoder.yudao.module.sanitation.operation.api.TrackWeighingApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpatialTrackQueryTest {
    private static final long TENANT = 2501L;
    private static final long PROJECT = 25201L;
    private static final long VEHICLE = 25301L;
    private static final long HISTORY = 25401L;

    @Mock private ProjectAccessApi access;
    @Mock private SecurityFrameworkService security;
    @Mock private TrackVehicleApi vehicles;
    @Mock private TrackWeighingApi weighing;
    @Mock private TrackPointMapper points;
    @Mock private TrackInboxMapper inbox;

    private TrackQueryService query;

    @BeforeEach
    void setUp() {
        query = new TrackQueryService(access, security, vehicles, weighing, points, inbox);
    }

    @Test
    void kitchenQueryUsesDedicatedVehicleApiAndMapsOriginalLatestFields() {
        when(access.requireTenant()).thenReturn(TENANT);
        when(security.hasPermission("sanitation:spatial:query")).thenReturn(true);
        when(security.hasPermission("sanitation:track:query")).thenReturn(true);
        when(vehicles.currentKitchen(eq(TENANT), eq(PROJECT), any(LocalDateTime.class), eq(20), eq(0L)))
                .thenReturn(new TrackVehicleApi.Page(1, List.of(
                        new TrackVehicleApi.Vehicle(VEHICLE, HISTORY, "G25-K01",
                                LocalDateTime.of(2026, 1, 1, 0, 0)))));
        when(points.latest(TENANT, PROJECT, List.of(HISTORY))).thenReturn(List.of());
        when(inbox.diagnostics(TENANT, PROJECT, List.of(VEHICLE))).thenReturn(List.of());

        var latest = query.latestKitchen(PROJECT, 1, 20);
        assertEquals(1, latest.total());
        assertEquals(1, latest.list().size());
        assertEquals("G25-K01", latest.list().get(0).plate());
        assertEquals("NO_VALID_POSITION", latest.list().get(0).positionState());
        assertEquals(VEHICLE + "", latest.list().get(0).vehicleId());
        verify(access).requireProject(PROJECT);
        verify(vehicles).currentKitchen(eq(TENANT), eq(PROJECT), any(LocalDateTime.class), eq(20), eq(0L));
        verify(vehicles, never()).current(anyLong(), anyLong(), any(), anyInt(), anyLong());
    }

    @Test
    void kitchenQueryMapsFreshWgs84PositionWithoutChangingTrackSemantics() {
        when(access.requireTenant()).thenReturn(TENANT);
        when(security.hasPermission("sanitation:spatial:query")).thenReturn(true);
        when(security.hasPermission("sanitation:track:query")).thenReturn(true);
        LocalDateTime captured = LocalDateTime.now(ZoneOffset.UTC).minusSeconds(5);
        TrackPointDO point = new TrackPointDO();
        point.setSourceEventId(99L);
        point.setVehicleHistoryId(HISTORY);
        point.setSourceKind(0);
        point.setCapturedAt(captured);
        point.setReceivedAt(captured.plusSeconds(1));
        point.setLongitude(new BigDecimal("121.1234567"));
        point.setLatitude(new BigDecimal("31.1234567"));
        point.setAccuracyM(new BigDecimal("5.00"));
        when(vehicles.currentKitchen(eq(TENANT), eq(PROJECT), any(LocalDateTime.class), eq(10), eq(10L)))
                .thenReturn(new TrackVehicleApi.Page(1, List.of(
                        new TrackVehicleApi.Vehicle(VEHICLE, HISTORY, "G25-K01", captured.minusDays(1)))));
        when(points.latest(TENANT, PROJECT, List.of(HISTORY))).thenReturn(List.of(point));
        when(inbox.diagnostics(TENANT, PROJECT, List.of(VEHICLE))).thenReturn(List.of());

        var latest = query.latestKitchen(PROJECT, 2, 10);
        assertNotNull(latest.list().get(0).position());
        assertEquals("FRESH", latest.list().get(0).positionState());
        assertEquals("121.1234567", latest.list().get(0).position().longitude());
        assertEquals("31.1234567", latest.list().get(0).position().latitude());
        assertEquals("5.00", latest.list().get(0).position().accuracyM());
    }

    @Test
    void kitchenQueryFailsClosedOnMissingPermissionAndInvalidPage() {
        when(access.requireTenant()).thenReturn(TENANT);
        when(security.hasPermission("sanitation:spatial:query")).thenReturn(true);
        when(security.hasPermission("sanitation:track:query")).thenReturn(false);
        ServiceException denied = assertThrows(ServiceException.class, () -> query.latestKitchen(PROJECT, 1, 20));
        assertEquals(FORBIDDEN.getCode(), denied.getCode());
        verify(vehicles, never()).currentKitchen(anyLong(), anyLong(), any(), anyInt(), anyLong());

        when(security.hasPermission("sanitation:track:query")).thenReturn(true);
        ServiceException bad = assertThrows(ServiceException.class, () -> query.latestKitchen(PROJECT, 0, 20));
        assertEquals(BAD_REQUEST.getCode(), bad.getCode());
        verify(vehicles, never()).currentKitchen(anyLong(), anyLong(), any(), anyInt(), anyLong());
    }

    @Test
    void originalLatestStillUsesOriginalVehicleApiAndNoSpatialMenuGate() {
        when(access.requireTenant()).thenReturn(TENANT);
        when(vehicles.current(eq(TENANT), eq(PROJECT), any(LocalDateTime.class), eq(20), eq(0L)))
                .thenReturn(new TrackVehicleApi.Page(0, List.of()));
        var latest = query.latest(PROJECT, 1, 20);
        assertEquals(0, latest.total());
        verify(vehicles).current(eq(TENANT), eq(PROJECT), any(LocalDateTime.class), eq(20), eq(0L));
        verify(vehicles, never()).currentKitchen(anyLong(), anyLong(), any(), anyInt(), anyLong());
        verifyNoInteractions(security);
    }
}
