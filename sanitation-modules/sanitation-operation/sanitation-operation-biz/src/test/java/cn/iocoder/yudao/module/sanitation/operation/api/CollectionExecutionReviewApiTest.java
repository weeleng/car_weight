package cn.iocoder.yudao.module.sanitation.operation.api;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionGenerationDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionRoutePointDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionRouteVersionDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionScheduleVersionDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionTaskDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionTaskPointDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionGenerationMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionRoutePointMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionRouteVersionMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionScheduleVersionMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionTaskMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionTaskPointMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CollectionExecutionReviewApiTest {
    private static final long TENANT = 2701L, PROJECT = 27101L, TASK = 28001L, VEHICLE = 27501L;
    private static final LocalDate DATE = LocalDate.of(2026, 12, 28);
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 28, 8, 0);

    @Mock private ProjectAccessApi access;
    @Mock private SecurityFrameworkService security;
    @Mock private CollectionTaskMapper tasks;
    @Mock private CollectionTaskPointMapper taskPoints;
    @Mock private CollectionGenerationMapper generations;
    @Mock private CollectionScheduleVersionMapper scheduleVersions;
    @Mock private CollectionRouteVersionMapper routeVersions;
    @Mock private CollectionRoutePointMapper routePoints;

    private CollectionExecutionReviewApiImpl api;

    @BeforeEach
    void setUp() {
        api = new CollectionExecutionReviewApiImpl(access, security, tasks, taskPoints, generations,
                scheduleVersions, routeVersions, routePoints);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(login(), null, List.of()));
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(true);
        TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(
                TransactionDefinition.ISOLATION_REPEATABLE_READ);
        when(access.requireTenant()).thenReturn(TENANT);
        when(security.hasPermission(anyString())).thenReturn(true);
        when(tasks.selectOne(any())).thenReturn(task());
        when(taskPoints.selectList(any())).thenReturn(List.of(point()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(null);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    void readsCurrentTaskAndDoesNotQueryOriginWithoutAllSourcePermissions() {
        allow(Set.of("sanitation:geofence:query", "sanitation:geofence:verify",
                "sanitation:track:query", "sanitation:collection:query"));

        CollectionExecutionReviewApi.TaskContext context = api.read(PROJECT, TASK, VEHICLE, 3);

        assertEquals("NOT_AUTHORIZED", context.origin().state());
        assertNull(context.origin().generation());
        assertEquals(1, context.currentPoints().size());
        assertEquals("主体快照", context.currentPoints().get(0).producerName());
        verify(generations, never()).selectByTask(anyLong(), anyLong(), anyLong());
        verify(scheduleVersions, never()).selectByVersionId(anyLong(), anyLong(), anyLong(), anyLong());
    }

    @Test
    void returnsFixedGenerationRouteAndScheduleWithoutReadingCurrentTemplates() {
        allow(Set.of("sanitation:geofence:query", "sanitation:geofence:verify",
                "sanitation:track:query", "sanitation:collection:query",
                "sanitation:collection:route-query", "sanitation:collection:schedule-query",
                "sanitation:collection:generation-query"));
        CollectionGenerationDO generation = generation();
        CollectionScheduleVersionDO schedule = schedule();
        CollectionRouteVersionDO route = route();
        CollectionRoutePointDO routePoint = routePoint();
        when(generations.selectByTask(TENANT, PROJECT, TASK)).thenReturn(generation);
        when(scheduleVersions.selectByVersionId(TENANT, PROJECT, 28801L, 28901L)).thenReturn(schedule);
        when(routeVersions.selectByVersionId(TENANT, PROJECT, 29001L, 29101L)).thenReturn(route);
        when(routePoints.selectList(any())).thenReturn(List.of(routePoint));

        CollectionExecutionReviewApi.TaskContext context = api.read(PROJECT, TASK, VEHICLE, 3);

        assertEquals("AVAILABLE", context.origin().state());
        assertEquals("28801", Long.toString(context.origin().generation().generationId()));
        assertEquals("29001", Long.toString(context.origin().route().routeId()));
        assertEquals("29101", Long.toString(context.origin().route().routeVersionId()));
        assertEquals("固定线路 v1", context.origin().route().name());
        assertEquals(1, context.origin().route().points().size());
        assertEquals("28901", Long.toString(context.origin().schedule().scheduleVersionId()));
        verify(scheduleVersions).selectByVersionId(TENANT, PROJECT, 28801L, 28901L);
        verify(routeVersions).selectByVersionId(TENANT, PROJECT, 29001L, 29101L);
    }

    @Test
    void manualTaskHasNoGenerationSourceWhenAllSourcePermissionsExist() {
        allow(Set.of("sanitation:geofence:query", "sanitation:geofence:verify",
                "sanitation:track:query", "sanitation:collection:query",
                "sanitation:collection:route-query", "sanitation:collection:schedule-query",
                "sanitation:collection:generation-query"));
        when(generations.selectByTask(TENANT, PROJECT, TASK)).thenReturn(null);

        assertEquals("NO_GENERATION_SOURCE", api.read(PROJECT, TASK, VEHICLE, 3).origin().state());
    }

    @Test
    void taskVersionAndVehicleMismatchAreBadRequestWhileMissingTaskIsForbidden() {
        ServiceException wrongVersion = assertThrows(ServiceException.class,
                () -> api.read(PROJECT, TASK, VEHICLE, 2));
        assertEquals(BAD_REQUEST.getCode(), wrongVersion.getCode());
        ServiceException wrongVehicle = assertThrows(ServiceException.class,
                () -> api.read(PROJECT, TASK, VEHICLE + 1, 3));
        assertEquals(BAD_REQUEST.getCode(), wrongVehicle.getCode());
        when(tasks.selectOne(any())).thenReturn(null);
        ServiceException missing = assertThrows(ServiceException.class,
                () -> api.read(PROJECT, TASK, VEHICLE, 3));
        assertEquals(FORBIDDEN.getCode(), missing.getCode());
    }

    @Test
    void requiresActualReadOnlyRepeatableReadTransaction() {
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
        assertThrows(IllegalStateException.class, () -> api.read(PROJECT, TASK, VEHICLE, 3));
    }

    private void allow(Set<String> allowed) {
        when(security.hasPermission(anyString()))
                .thenAnswer(invocation -> allowed.contains(invocation.getArgument(0)));
    }

    private static LoginUser login() {
        LoginUser user = new LoginUser();
        user.setId(77L);
        user.setTenantId(TENANT);
        user.setUserType(2);
        return user;
    }

    private static CollectionTaskDO task() {
        CollectionTaskDO task = new CollectionTaskDO();
        task.setId(TASK); task.setTenantId(TENANT); task.setProjectId(PROJECT); task.setVehicleId(VEHICLE);
        task.setVersion(3); task.setPlanId(28701L); task.setTaskName("固定任务"); task.setStatus(1);
        task.setWorkDate(DATE); task.setPlannedStart(START); task.setPlannedEnd(START.plusHours(2));
        task.setActualStart(START.plusMinutes(1)); task.setActualEnd(START.plusHours(2));
        return task;
    }

    private static CollectionTaskPointDO point() {
        CollectionTaskPointDO point = new CollectionTaskPointDO();
        point.setId(28011L); point.setTenantId(TENANT); point.setProjectId(PROJECT); point.setTaskId(TASK);
        point.setProducerId(27301L); point.setServicePointId(27401L); point.setProducerNameSnapshot("主体快照");
        point.setServicePointNameSnapshot("服务点快照"); point.setSequenceNo(1); point.setActive(1);
        point.setResultStatus(0); point.setResultAt(null);
        return point;
    }

    private static CollectionGenerationDO generation() {
        CollectionGenerationDO generation = new CollectionGenerationDO();
        generation.setId(28801L); generation.setTenantId(TENANT); generation.setProjectId(PROJECT);
        generation.setScheduleId(28801L); generation.setScheduleVersionId(28901L);
        generation.setRouteId(29001L); generation.setRouteVersionId(29101L);
        generation.setPlanId(28701L); generation.setTaskId(TASK); generation.setWorkDate(DATE);
        generation.setGeneratedAt(START.minusMinutes(5));
        return generation;
    }

    private static CollectionScheduleVersionDO schedule() {
        CollectionScheduleVersionDO schedule = new CollectionScheduleVersionDO();
        schedule.setId(28901L); schedule.setTenantId(TENANT); schedule.setProjectId(PROJECT);
        schedule.setScheduleId(28801L); schedule.setVersion(1); schedule.setScheduleName("固定班次 v1");
        schedule.setRouteId(29001L); schedule.setRouteVersionId(29101L); schedule.setVehicleId(VEHICLE);
        return schedule;
    }

    private static CollectionRouteVersionDO route() {
        CollectionRouteVersionDO route = new CollectionRouteVersionDO();
        route.setId(29101L); route.setTenantId(TENANT); route.setProjectId(PROJECT);
        route.setRouteId(29001L); route.setVersion(1); route.setRouteName("固定线路 v1");
        return route;
    }

    private static CollectionRoutePointDO routePoint() {
        CollectionRoutePointDO point = new CollectionRoutePointDO();
        point.setId(29201L); point.setTenantId(TENANT); point.setProjectId(PROJECT);
        point.setRouteId(29001L); point.setRouteVersionId(29101L); point.setProducerId(27301L);
        point.setServicePointId(27401L); point.setProducerNameSnapshot("主体快照");
        point.setServicePointNameSnapshot("服务点快照"); point.setSequenceNo(1);
        return point;
    }
}
