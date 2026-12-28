package cn.iocoder.yudao.module.sanitation.device.api;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.track.TrackVehicleMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TrackVehicleHistoryApiTest {
    private static final long TENANT = 2701L, PROJECT = 27101L, VEHICLE = 27501L;
    private static final LocalDateTime FROM = LocalDateTime.of(2026, 12, 28, 0, 0);
    private static final LocalDateTime TO = FROM.plusHours(1);

    @Mock private TrackVehicleMapper mapper;
    @Mock private ProjectAccessApi access;
    @Mock private SecurityFrameworkService security;

    private TrackVehicleApiImpl api;

    @BeforeEach
    void setUp() {
        api = new TrackVehicleApiImpl(mapper, access, security);
        TenantContextHolder.setTenantId(TENANT);
        TenantContextHolder.setIgnore(false);
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(true);
        TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(
                TransactionDefinition.ISOLATION_REPEATABLE_READ);
        when(security.hasPermission(anyString())).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
        TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(null);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    void returnsAllIntersectingRowsAtFixedLimit129WithoutTruncatingAt128() {
        List<TrackVehicleApi.HistoryWindow> rows = new ArrayList<>();
        for (int i = 0; i < 129; i++)
            rows.add(new TrackVehicleApi.HistoryWindow(701L + i, FROM.minusHours(1), TO.plusHours(1)));
        when(mapper.historyWindows(TENANT, PROJECT, VEHICLE, FROM, TO, 129)).thenReturn(rows);

        List<TrackVehicleApi.HistoryWindow> result = api.historyWindows(TENANT, PROJECT, VEHICLE, FROM, TO);

        assertEquals(129, result.size());
        verify(mapper).historyWindows(TENANT, PROJECT, VEHICLE, FROM, TO, 129);
    }

    @Test
    void emptyHistoryIsForbiddenAndRequiresAllThreePermissions() {
        when(mapper.historyWindows(TENANT, PROJECT, VEHICLE, FROM, TO, 129)).thenReturn(List.of());
        ServiceException empty = assertThrows(ServiceException.class,
                () -> api.historyWindows(TENANT, PROJECT, VEHICLE, FROM, TO));
        assertEquals(FORBIDDEN.getCode(), empty.getCode());
        org.mockito.Mockito.clearInvocations(mapper);

        when(security.hasPermission("sanitation:geofence:verify")).thenReturn(false);
        ServiceException denied = assertThrows(ServiceException.class,
                () -> api.historyWindows(TENANT, PROJECT, VEHICLE, FROM, TO));
        assertEquals(FORBIDDEN.getCode(), denied.getCode());
        verify(mapper, never()).historyWindows(anyLong(), anyLong(), anyLong(), any(), any(), anyInt());
    }

    @Test
    void rejectsNonReadOnlyOrNonRepeatableReadContextAndInvalidWindow() {
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
        assertThrows(IllegalStateException.class, () -> api.historyWindows(TENANT, PROJECT, VEHICLE, FROM, TO));
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(true);
        assertThrows(IllegalArgumentException.class,
                () -> api.historyWindows(TENANT, PROJECT, VEHICLE, TO, FROM));
    }

    @Test
    void oldCurrentByIdContractRemainsReadable() {
        TrackVehicleApi.Vehicle row = new TrackVehicleApi.Vehicle(VEHICLE, 701L, "沪A", FROM);
        when(mapper.currentById(TENANT, PROJECT, FROM, VEHICLE)).thenReturn(List.of(row));
        when(mapper.hasHistory(TENANT, PROJECT, VEHICLE, FROM, TO)).thenReturn(true);
        assertEquals(701L, api.currentById(TENANT, PROJECT, VEHICLE, FROM).orElseThrow().historyId());
        assertFalse(api.currentById(TENANT, PROJECT, VEHICLE, FROM).isEmpty());
        assertTrue(api.hasHistory(TENANT, PROJECT, VEHICLE, FROM, TO));
    }
}
