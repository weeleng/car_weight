package cn.iocoder.yudao.module.sanitation.base.api;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.location.vo.SpatialLocationVO.LocationView;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.location.vo.SpatialLocationVO.PositionView;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.location.vo.SpatialLocationVO.VersionView;
import cn.iocoder.yudao.module.sanitation.base.service.location.SpatialLocationRules;
import cn.iocoder.yudao.module.sanitation.base.service.location.SpatialLocationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpatialLocationReadApiTest {
    private static final long PROJECT = 101L, PRODUCER = 301L, POINT = 401L;

    @Mock private SpatialLocationService locations;

    @Test
    void mapsRegisteredCurrentVersionWithoutExposingInternalTypes() {
        SpatialLocationRules.KeyArgs key = new SpatialLocationRules.KeyArgs(
                PROJECT, SpatialLocationRules.ObjectType.PRODUCER, PRODUCER, null);
        VersionView version = new VersionView("901", 1, "REGISTERED",
                new PositionView("100.0050000", "20.0050000", "WGS84", "MANUAL_COORD",
                        "FIELD_SURVEY", "项目资料", "5.00"),
                "主体", "地址", "77", "2026-12-27T00:00:00Z", "登记");
        LocationView view = new LocationView("101", "PRODUCER", "301", null, "主体", "地址",
                0, null, true, "REGISTERED", 1, version);
        when(locations.get(key)).thenReturn(view);

        SpatialLocationReadApi.Current current = new SpatialLocationReadApiImpl(locations)
                .current(PROJECT, SpatialLocationReadApi.ObjectType.PRODUCER, PRODUCER, null);

        assertTrue(current.effective());
        assertEquals("REGISTERED", current.state());
        assertEquals(1, current.version());
        assertEquals(901L, current.versionId());
        assertEquals("WGS84", current.coordinateSystem());
        assertEquals("100.0050000", current.longitude());
        assertEquals("5.00", current.accuracyM());
    }

    @Test
    void activeUnregisteredAndInactiveParentAreDistinguishedByArchiveState() {
        SpatialLocationRules.KeyArgs key = new SpatialLocationRules.KeyArgs(
                PROJECT, SpatialLocationRules.ObjectType.SERVICE_POINT, PRODUCER, POINT);
        LocationView unregistered = new LocationView("101", "SERVICE_POINT", "301", "401",
                "点位", "地址", 0, 0, false, "UNREGISTERED", 0, null);
        when(locations.get(key)).thenReturn(unregistered);
        SpatialLocationReadApiImpl api = new SpatialLocationReadApiImpl(locations);
        SpatialLocationReadApi.Current active = api.current(PROJECT,
                SpatialLocationReadApi.ObjectType.SERVICE_POINT, PRODUCER, POINT);
        assertTrue(active.effective());
        assertEquals("UNREGISTERED", active.state());
        assertEquals(0, active.version());
        assertEquals(null, active.versionId());

        LocationView inactiveParent = new LocationView("101", "SERVICE_POINT", "301", "401",
                "点位", "地址", 0, 1, false, "REGISTERED", 1,
                new VersionView("902", 1, "REGISTERED", new PositionView("100.0050000", "20.0050000",
                        "WGS84", "MANUAL_COORD", "FIELD_SURVEY", "项目资料", null),
                        "点位", "地址", "77", "2026-12-27T00:00:00Z", "登记"));
        when(locations.get(key)).thenReturn(inactiveParent);
        SpatialLocationReadApi.Current inactive = api.current(PROJECT,
                SpatialLocationReadApi.ObjectType.SERVICE_POINT, PRODUCER, POINT);
        assertFalse(inactive.effective());
        assertEquals("REGISTERED", inactive.state());
    }

    @Test
    void propagatesSourceAuthorizationFailure() {
        SpatialLocationRules.KeyArgs key = new SpatialLocationRules.KeyArgs(
                PROJECT, SpatialLocationRules.ObjectType.PRODUCER, PRODUCER, null);
        when(locations.get(key)).thenThrow(new ServiceException(FORBIDDEN));
        assertThrows(ServiceException.class, () -> new SpatialLocationReadApiImpl(locations)
                .current(PROJECT, SpatialLocationReadApi.ObjectType.PRODUCER, PRODUCER, null));
    }
}
