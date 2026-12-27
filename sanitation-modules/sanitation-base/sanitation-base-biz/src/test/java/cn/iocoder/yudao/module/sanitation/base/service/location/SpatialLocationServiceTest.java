package cn.iocoder.yudao.module.sanitation.base.service.location;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.location.vo.SpatialLocationVO.LocationView;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.location.vo.SpatialLocationVO.VersionResult;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.location.ProducerLocationVersionDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.location.ProducerLocationVersionMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.location.ServicePointLocationVersionMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint.ServicePointMapper;
import cn.iocoder.yudao.module.sanitation.base.service.location.SpatialLocationRules.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpatialLocationServiceTest {
    private static final long TENANT = 10L;
    private static final long PROJECT = 10L;
    private static final long PRODUCER = 20L;
    private static final long SERVICE_POINT = 30L;
    private static final long ACTOR = 77L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 27, 10, 0);
    private static final String REQUEST = "11111111-1111-4111-8111-111111111111";

    @Mock private ProducerMapper producers;
    @Mock private ServicePointMapper servicePoints;
    @Mock private ProjectMapper projects;
    @Mock private ProjectAccessApi access;
    @Mock private SpatialLocationPermissions permissions;
    @Mock private ProducerLocationVersionMapper producerLocations;
    @Mock private ServicePointLocationVersionMapper servicePointLocations;
    @Mock private SecurityFrameworkService security;

    private SpatialLocationService service;
    private SpatialLocationService mapPickService;
    private ProducerDO producer;
    private ServicePointDO point;

    @BeforeEach
    void setUp() {
        service = new SpatialLocationService(producers, servicePoints, projects, access, permissions,
                producerLocations, servicePointLocations, false);
        mapPickService = new SpatialLocationService(producers, servicePoints, projects, access, permissions,
                producerLocations, servicePointLocations, true);
        producer = new ProducerDO();
        producer.setId(PRODUCER);
        producer.setTenantId(TENANT);
        producer.setProjectId(PROJECT);
        producer.setStatus(0);
        producer.setProducerName("G25 主体");
        producer.setAddress("G25 主体地址");
        point = new ServicePointDO();
        point.setId(SERVICE_POINT);
        point.setTenantId(TENANT);
        point.setProjectId(PROJECT);
        point.setProducerId(PRODUCER);
        point.setStatus(0);
        point.setPointName("G25 服务点");
        point.setAddress("G25 服务点地址");
        lenient().when(projects.databaseTime()).thenReturn(NOW);
        lenient().when(permissions.actor()).thenReturn(ACTOR);
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void saveAppendsInitialAndWithdrawAppendsWithoutUpdatingHistory() {
        SaveArgs command = save(0, SourceKind.MANUAL_COORD, CoordinateSystem.WGS84, "FIELD_SURVEY", "5.50");
        stubWrite(ObjectType.PRODUCER);
        when(producers.selectOne(any())).thenReturn(producer);
        when(producerLocations.insert(any(ProducerLocationVersionDO.class))).thenAnswer(invocation -> {
            ((ProducerLocationVersionDO) invocation.getArgument(0)).setId(501L);
            return 1;
        });

        VersionResult created = service.save(command);
        assertEquals("PRODUCER", created.type());
        assertEquals(1, created.version());
        assertEquals("REGISTERED", created.state());
        ArgumentCaptor<ProducerLocationVersionDO> inserted = ArgumentCaptor.forClass(ProducerLocationVersionDO.class);
        verify(producerLocations).insert(inserted.capture());
        ProducerLocationVersionDO row = inserted.getValue();
        assertEquals(501L, row.getId());
        assertEquals(1, row.getVersion());
        assertEquals(1, row.getPositionStatus());
        assertEquals("G25 主体", row.getObjectNameSnapshot());
        assertEquals("G25 主体地址", row.getAddressSnapshot());
        assertEquals(1, row.getCoordinateSystem());
        assertEquals("FIELD_SURVEY", row.getSourceProvider());
        assertEquals(new BigDecimal("5.50"), row.getAccuracyM());

        WithdrawArgs withdraw = new WithdrawArgs(PROJECT, ObjectType.PRODUCER, PRODUCER, null,
                1, "22222222-2222-4222-8222-222222222222", "withdraw");
        stubWrite(ObjectType.PRODUCER);
        when(producers.selectOne(any())).thenReturn(producer);
        ProducerLocationVersionDO latest = new ProducerLocationVersionDO();
        latest.setId(501L); latest.setTenantId(TENANT); latest.setProjectId(PROJECT); latest.setProducerId(PRODUCER);
        latest.setVersion(1); latest.setPositionStatus(1);
        when(producerLocations.latest(TENANT, PROJECT, PRODUCER)).thenReturn(latest);
        when(producerLocations.insert(any(ProducerLocationVersionDO.class))).thenAnswer(invocation -> {
            ((ProducerLocationVersionDO) invocation.getArgument(0)).setId(502L);
            return 1;
        });
        VersionResult withdrawn = service.withdraw(withdraw);
        assertEquals(2, withdrawn.version());
        assertEquals("WITHDRAWN", withdrawn.state());
        ArgumentCaptor<ProducerLocationVersionDO> second = ArgumentCaptor.forClass(ProducerLocationVersionDO.class);
        verify(producerLocations, org.mockito.Mockito.times(2)).insert(second.capture());
        ProducerLocationVersionDO withdrawal = second.getAllValues().get(1);
        assertEquals(2, withdrawal.getVersion());
        assertEquals(2, withdrawal.getPositionStatus());
        assertNull(withdrawal.getLongitude());
        assertNull(withdrawal.getLatitude());
        assertNull(withdrawal.getCoordinateSystem());
        verify(producerLocations, never()).updateById(any(ProducerLocationVersionDO.class));
        verify(producerLocations, never()).deleteById(anyLong());
    }

    @Test
    void replayReturnsOriginalAndConflictsOrPostLockRevocationFailClosed() {
        SaveArgs command = save(0, SourceKind.MANUAL_COORD, CoordinateSystem.WGS84, "FIELD_SURVEY", "5.50");
        stubWrite(ObjectType.PRODUCER);
        when(producers.selectOne(any())).thenReturn(producer);
        ProducerLocationVersionDO prior = new ProducerLocationVersionDO();
        prior.setId(601L); prior.setProjectId(PROJECT); prior.setProducerId(PRODUCER); prior.setVersion(1);
        prior.setPositionStatus(1); prior.setActorUserId(ACTOR);
        prior.setRequestSha256(SpatialLocationRules.digest(command, ACTOR));
        when(producerLocations.selectByRequest(TENANT, PROJECT, command.requestId())).thenReturn(prior);

        VersionResult replayed = service.save(command);
        assertEquals("601", replayed.versionId());
        verify(producerLocations, never()).insert(any(ProducerLocationVersionDO.class));

        prior.setActorUserId(ACTOR + 1);
        assertCode(BAD_REQUEST, () -> service.save(command));
        prior.setActorUserId(ACTOR);
        prior.setRequestSha256("x".repeat(64));
        assertCode(BAD_REQUEST, () -> service.save(command));

        when(permissions.requireWriteBeforeLock(PROJECT, ObjectType.PRODUCER)).thenReturn(TENANT);
        doThrow(new ServiceException(FORBIDDEN)).when(permissions)
                .requireWriteAfterLock(PROJECT, ObjectType.PRODUCER);
        org.mockito.Mockito.clearInvocations(producerLocations);
        assertCode(FORBIDDEN, () -> service.save(command));
        verify(producerLocations).flushAuthorizationCache();
        verify(producerLocations, never()).updateById(any(ProducerLocationVersionDO.class));
    }

    @Test
    void mapPickRequiresConfiguredGateButKeepsOriginalRuleValidation() {
        SaveArgs command = save(0, SourceKind.MAP_PICK, CoordinateSystem.CGCS2000, "TIANDITU", null);
        stubWrite(ObjectType.PRODUCER);
        when(producers.selectOne(any())).thenReturn(producer);
        assertCode(FORBIDDEN, () -> service.save(command));
        verify(producerLocations, never()).selectByRequest(anyLong(), anyLong(), anyString());
        verify(producerLocations, never()).insert(any(ProducerLocationVersionDO.class));

        stubWrite(ObjectType.PRODUCER);
        when(producers.selectOne(any())).thenReturn(producer);
        when(producerLocations.insert(any(ProducerLocationVersionDO.class))).thenAnswer(invocation -> {
            ((ProducerLocationVersionDO) invocation.getArgument(0)).setId(701L);
            return 1;
        });
        VersionResult result = mapPickService.save(command);
        assertEquals("REGISTERED", result.state());
        ArgumentCaptor<ProducerLocationVersionDO> inserted = ArgumentCaptor.forClass(ProducerLocationVersionDO.class);
        verify(producerLocations).insert(inserted.capture());
        assertEquals(2, inserted.getValue().getSourceKind());
        assertEquals("TIANDITU", inserted.getValue().getSourceProvider());
        assertNull(inserted.getValue().getAccuracyM());
    }

    @Test
    void readsUseStableViewsAndResolveFailsWholeRequestWithoutAllTargets() {
        when(permissions.requireRead(PROJECT, ObjectType.PRODUCER)).thenReturn(TENANT);
        when(producerLocations.count(TENANT, PROJECT, 0, null)).thenReturn(1L);
        when(producerLocations.page(TENANT, PROJECT, 0, null, 20, 0L)).thenReturn(List.of(
                producerRow(null, null, null, null)));
        var page = service.page(new PageArgs(PROJECT, ObjectType.PRODUCER, 0, null, 1, 20));
        assertEquals(1, page.getTotal());
        assertEquals("UNREGISTERED", page.getList().get(0).state());
        assertEquals(0, page.getList().get(0).version());
        assertNull(page.getList().get(0).latest());

        when(permissions.requireResolve(PROJECT, Set.of(ObjectType.PRODUCER, ObjectType.SERVICE_POINT)))
                .thenReturn(TENANT);
        when(producerLocations.resolve(eq(TENANT), eq(PROJECT), eq(List.of(PRODUCER))))
                .thenReturn(List.of(producerRow(901L, 1, 1, 1)));
        when(servicePointLocations.resolve(eq(TENANT), eq(PROJECT), eq(List.of(SERVICE_POINT))))
                .thenReturn(List.of(servicePointRow(902L, 1, 1, 2)));
        List<KeyArgs> keys = List.of(
                new KeyArgs(PROJECT, ObjectType.PRODUCER, PRODUCER, null),
                new KeyArgs(PROJECT, ObjectType.SERVICE_POINT, PRODUCER, SERVICE_POINT));
        List<LocationView> resolved = service.resolve(new ResolveArgs(PROJECT, keys));
        assertEquals(2, resolved.size());
        assertEquals("30", resolved.get(1).servicePointId());
        assertEquals("CGCS2000", resolved.get(1).latest().position().coordinateSystem());

        when(permissions.requireResolve(PROJECT, Set.of(ObjectType.SERVICE_POINT))).thenReturn(TENANT);
        when(servicePointLocations.resolve(TENANT, PROJECT, List.of(SERVICE_POINT))).thenReturn(List.of());
        assertCode(FORBIDDEN, () -> service.resolve(new ResolveArgs(PROJECT,
                List.of(new KeyArgs(PROJECT, ObjectType.SERVICE_POINT, PRODUCER, SERVICE_POINT)))));
    }

    @Test
    void permissionsCheckTypeReadsWritesAndResolveBeforeAndAfterLock() {
        SpatialLocationPermissions subject = new SpatialLocationPermissions(access, security);
        when(access.requireTenant()).thenReturn(TENANT);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(login(), null, List.of()));

        allow(security, Set.of(SpatialLocationPermissions.QUERY, SpatialLocationPermissions.PRODUCER_QUERY));
        assertCode(FORBIDDEN, () -> subject.requireRead(PROJECT, ObjectType.SERVICE_POINT));
        allow(security, Set.of(SpatialLocationPermissions.QUERY, SpatialLocationPermissions.PRODUCER_QUERY,
                SpatialLocationPermissions.SERVICE_POINT_QUERY));
        assertEquals(TENANT, subject.requireRead(PROJECT, ObjectType.SERVICE_POINT));
        assertEquals(TENANT, subject.requireResolve(PROJECT, Set.of(ObjectType.PRODUCER, ObjectType.SERVICE_POINT)));

        allow(security, Set.of(SpatialLocationPermissions.QUERY, SpatialLocationPermissions.MANAGE,
                SpatialLocationPermissions.PRODUCER_QUERY, SpatialLocationPermissions.PRODUCER_UPDATE));
        assertEquals(TENANT, subject.requireWriteBeforeLock(PROJECT, ObjectType.PRODUCER));
        assertCode(FORBIDDEN, () -> subject.requireResolve(PROJECT, Set.of(ObjectType.PRODUCER, ObjectType.SERVICE_POINT)));
        verify(access, never()).requireAdministrator(PROJECT);
        subject.requireWriteAfterLock(PROJECT, ObjectType.PRODUCER);
        verify(access).requireAdministrator(PROJECT);
    }

    private void stubWrite(ObjectType type) {
        when(permissions.requireWriteBeforeLock(PROJECT, type)).thenReturn(TENANT);
        when(permissions.requireWriteAfterLock(PROJECT, type)).thenReturn(TENANT);
    }

    private SaveArgs save(int expected, SourceKind kind, CoordinateSystem crs, String provider, String accuracy) {
        return new SaveArgs(PROJECT, ObjectType.PRODUCER, PRODUCER, null, expected, REQUEST, "reason", true,
                new BigDecimal("121.1234567"), new BigDecimal("31.1234567"), crs, kind,
                SourceProvider.valueOf(provider), "FIELD_SURVEY_REFERENCE",
                accuracy == null ? null : new BigDecimal(accuracy));
    }

    private static ProducerLocationVersionMapper.LocationRow producerRow(Long versionId, Integer version,
                                                                          Integer positionStatus, Integer crs) {
        if (versionId == null) {
            return new ProducerLocationVersionMapper.LocationRow(PROJECT, PRODUCER, "G25 主体", "G25 地址", 0,
                    null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        return new ProducerLocationVersionMapper.LocationRow(PROJECT, PRODUCER, "G25 主体", "G25 地址", 0,
                versionId, version, positionStatus, new BigDecimal("121.1234567"), new BigDecimal("31.1234567"),
                crs, 1, "FIELD_SURVEY", "ref", new BigDecimal("5.00"), "G25 主体", "G25 地址",
                ACTOR, NOW, "snapshot");
    }

    private static ServicePointLocationVersionMapper.LocationRow servicePointRow(Long versionId, Integer version,
                                                                                  Integer positionStatus, Integer crs) {
        return new ServicePointLocationVersionMapper.LocationRow(PROJECT, PRODUCER, SERVICE_POINT, "G25 点", "G25 地址",
                0, 0, versionId, version, positionStatus, new BigDecimal("121.1234567"), new BigDecimal("31.1234567"),
                crs, 1, "FIELD_SURVEY", "ref", new BigDecimal("5.00"), "G25 点", "G25 地址", ACTOR, NOW, "snapshot");
    }

    private static LoginUser login() {
        LoginUser user = new LoginUser();
        user.setId(ACTOR);
        user.setTenantId(TENANT);
        user.setUserType(2);
        return user;
    }

    private static void allow(SecurityFrameworkService security, Set<String> permissions) {
        when(security.hasPermission(anyString())).thenAnswer(invocation -> permissions.contains(invocation.getArgument(0)));
    }

    private static void assertCode(cn.iocoder.yudao.framework.common.exception.ErrorCode code, Runnable action) {
        ServiceException error = assertThrows(ServiceException.class, action::run);
        assertEquals(code.getCode(), error.getCode());
    }
}
