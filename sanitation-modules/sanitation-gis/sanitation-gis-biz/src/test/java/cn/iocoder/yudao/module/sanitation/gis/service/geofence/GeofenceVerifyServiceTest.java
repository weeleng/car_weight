package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.module.sanitation.base.api.SpatialLocationReadApi;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.GeofenceVO.*;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.TrackVO;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.GeofenceDO;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper.VersionRow;
import cn.iocoder.yudao.module.sanitation.gis.service.TrackQueryService;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceRules.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.Clock;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeofenceVerifyServiceTest {
    private static final long TENANT = 10L, PROJECT = 101L, GEOFENCE = 202L, VEHICLE = 501L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 28, 0, 0, 0);
    private static final String POLYGON = GeofenceGeometry.polygon(List.of(
            GeofenceGeometry.coordinate("100", "20"),
            GeofenceGeometry.coordinate("100.01", "20"),
            GeofenceGeometry.coordinate("100.01", "20.01"),
            GeofenceGeometry.coordinate("100", "20.01"))).canonicalJson();

    @Mock private GeofenceMapper geofences;
    @Mock private GeofenceVersionMapper versions;
    @Mock private GeofencePermissions permissions;
    @Mock private TrackQueryService tracks;
    @Mock private SpatialLocationReadApi locations;

    private GeofenceVerifyService service;
    private LocalDateTime base;

    @BeforeEach
    void setUp() {
        service = new GeofenceVerifyService(geofences, versions, permissions, tracks, locations,
                Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        base = NOW.minusMinutes(10);
        when(geofences.selectScoped(TENANT, PROJECT, GEOFENCE)).thenReturn(new GeofenceDO());
        when(versions.countInvalidSequences(TENANT, PROJECT, List.of(GEOFENCE))).thenReturn(0L);
    }

    @Test
    void latestUsesExactVehiclePointAndReportsNominalRelation() {
        VersionRow row = row(1, 1, 1, base, null);
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(row);
        when(permissions.requireVerifyTrack(PROJECT)).thenReturn(TENANT);
        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(
                new TrackVO.Vehicle("501", "601", "沪A", "FRESH", point("100.005", "20.005"), null));

        VerificationResponse response = service.latest(new VerifyLatestCommand(new VersionKey(PROJECT, GEOFENCE, 3), VEHICLE));

        assertEquals("LATEST", response.mode());
        assertEquals("INSIDE", response.items().get(0).result());
        assertEquals("REPORTED_ACCURACY", response.items().get(0).quality());
        assertEquals(1, response.summary().inside());
        VehiclePoint source = (VehiclePoint) response.items().get(0).source();
        assertEquals("FRESH", source.positionState());
        assertEquals("WGS84", source.coordinateSystem());
        assertEquals("100.0050000", source.longitude());
    }

    @Test
    void latestRejectsCrsMismatchAndStaleWithoutUsingPositionAsAuthority() {
        VersionRow cgcs = row(1, 2, 1, base, null);
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(cgcs);
        when(permissions.requireVerifyTrack(PROJECT)).thenReturn(TENANT);
        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(
                new TrackVO.Vehicle("501", "601", "沪A", "FRESH", point("100.005", "20.005"), null));
        VerificationResponse mismatch = service.latest(new VerifyLatestCommand(new VersionKey(PROJECT, GEOFENCE, 3), VEHICLE));
        assertEquals("UNKNOWN", mismatch.items().get(0).result());
        assertEquals("CRS_MISMATCH", mismatch.items().get(0).reasonCode());

        VersionRow wgs = row(1, 1, 1, base, null);
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(wgs);
        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(
                new TrackVO.Vehicle("501", "601", "沪A", "STALE", point("100.005", "20.005"), null));
        VerificationResponse stale = service.latest(new VerifyLatestCommand(new VersionKey(PROJECT, GEOFENCE, 3), VEHICLE));
        assertEquals("STALE_POSITION", stale.items().get(0).reasonCode());
        assertEquals("UNQUALIFIED", stale.items().get(0).quality());
    }

    @Test
    void latestRequiresCapturedAtAndQueriedAtToMatchTheSelectedVersion() {
        when(permissions.requireVerifyTrack(PROJECT)).thenReturn(TENANT);
        VersionRow row = row(1, 1, 1, base, null);
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(row);

        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("FRESH",
                pointAt("100.005", "20.005", base.minus(1, ChronoUnit.MILLIS))));
        assertEquals("AREA_VERSION_NOT_EFFECTIVE", latestReason());

        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("FRESH",
                pointAt("100.005", "20.005", base)));
        assertEquals("INSIDE", latestResult());

        VersionRow ending = row(1, 1, 1, base, NOW.plusMinutes(1));
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(ending);
        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("FRESH",
                pointAt("100.005", "20.005", NOW.plusMinutes(1))));
        assertEquals("AREA_VERSION_NOT_EFFECTIVE", latestReason());

        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(row);
        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("FRESH",
                pointAt("100.005", "20.005", NOW.plusSeconds(1))));
        assertEquals("INVALID_SOURCE_POINT", latestReason());

        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("FRESH",
                new TrackVO.Point("9001", "601", null, null, 0, "100.005", "20.005",
                        "0.00", "0.00", "5.00")));
        assertEquals("NO_VALID_POSITION", latestReason());

        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("FRESH",
                new TrackVO.Point("9001", "601", "not-a-time", "not-a-time", 0, "100.005", "20.005",
                        "0.00", "0.00", "5.00")));
        assertEquals("INVALID_SOURCE_POINT", latestReason());

        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("STALE",
                pointAt("100.005", "20.005", base.plusSeconds(1))));
        assertEquals("STALE_POSITION", latestReason());

        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("NO_VALID_POSITION", null));
        assertEquals("NO_VALID_POSITION", latestReason());

        VersionRow disabled = row(1, 1, 2, base, null);
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(disabled);
        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("FRESH",
                pointAt("100.005", "20.005", base.plusSeconds(1))));
        assertEquals("AREA_DISABLED", latestReason());
    }

    @Test
    void latestUsesTheExactRevisionBoundaryForCapturedAt() {
        when(permissions.requireVerifyTrack(PROJECT)).thenReturn(TENANT);
        LocalDateTime revisionAt = NOW.minusMinutes(1);
        VersionRow version1 = row(1, 1, 1, NOW.minusMinutes(10), revisionAt);
        VersionRow version2 = row(2, 1, 1, revisionAt, null);

        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(version2);
        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("FRESH",
                pointAt("100.005", "20.005", revisionAt.minus(1, ChronoUnit.MILLIS))));
        assertEquals("AREA_VERSION_NOT_EFFECTIVE", latestReason());
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(version1);
        assertEquals("AREA_VERSION_NOT_EFFECTIVE", latestReason());

        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(vehicle("FRESH",
                pointAt("100.005", "20.005", revisionAt)));
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(version1);
        assertEquals("AREA_VERSION_NOT_EFFECTIVE", latestReason());
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(version2);
        assertEquals("INSIDE", latestResult());

        VersionRow disabled = row(2, 1, 2, revisionAt, null);
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(disabled);
        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any()))
                .thenReturn(vehicle("NO_VALID_POSITION", null));
        assertEquals("AREA_DISABLED", latestReason());
    }

    @Test
    void historyEvaluatesEachPointAgainstSelectedVersionAndWrapsCursor() {
        VersionRow row = row(1, 1, 1, base.minusMinutes(1), null);
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(row);
        when(permissions.requireVerifyTrack(PROJECT)).thenReturn(TENANT);
        TrackVO.Point point = new TrackVO.Point("9001", "601", GeofenceRules.utc(base.minusSeconds(30)),
                GeofenceRules.utc(base.minusSeconds(29)), 0, "100.005", "20.005", "0.00", "0.00", "5.00");
        when(tracks.history(eq(PROJECT), eq(VEHICLE), any(), any(), eq(null), eq(100)))
                .thenReturn(new TrackVO.History(List.of(point), "YWJj"));
        LocalDateTime from = base.minusMinutes(2), to = base;

        VerificationResponse response = service.history(new VerifyHistoryCommand(
                new VersionKey(PROJECT, GEOFENCE, 3), VEHICLE, from, to, null, 100));

        assertEquals("HISTORY", response.mode());
        assertEquals("HISTORICAL", ((VehiclePoint) response.items().get(0).source()).positionState());
        assertEquals("INSIDE", response.items().get(0).result());
        assertTrue(response.nextCursor() != null && !response.nextCursor().isEmpty());
        assertEquals("YWJj", GeofenceRules.decodeCursor(response.nextCursor(),
                new VersionKey(PROJECT, GEOFENCE, 3), VEHICLE, from, to));
    }

    @Test
    void locationDistinguishesDeclaredUnknownUnregisteredWithdrawnAndInactive() {
        VersionRow row = row(1, 1, 1, base, null);
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(row);
        when(permissions.requireVerifyLocation(PROJECT, ObjectType.PRODUCER)).thenReturn(TENANT);
        when(locations.current(PROJECT, SpatialLocationReadApi.ObjectType.PRODUCER, 301L, null))
                .thenReturn(new SpatialLocationReadApi.Current(PROJECT, SpatialLocationReadApi.ObjectType.PRODUCER,
                        301L, null, true, "REGISTERED", 1, 901L, "2026-12-27T00:00:00Z",
                        "WGS84", "100.005", "20.005", null));

        VerificationResponse response = service.location(new VerifyLocationCommand(
                new VersionKey(PROJECT, GEOFENCE, 3), ObjectType.PRODUCER, 301L, null));
        assertEquals("INSIDE", response.items().get(0).result());
        assertEquals("DECLARED_ACCURACY_UNKNOWN", response.items().get(0).quality());

        when(locations.current(PROJECT, SpatialLocationReadApi.ObjectType.PRODUCER, 301L, null))
                .thenReturn(new SpatialLocationReadApi.Current(PROJECT, SpatialLocationReadApi.ObjectType.PRODUCER,
                        301L, null, true, "UNREGISTERED", 0, null, null, null, null, null, null));
        VerificationResponse unregistered = service.location(new VerifyLocationCommand(
                new VersionKey(PROJECT, GEOFENCE, 3), ObjectType.PRODUCER, 301L, null));
        assertEquals("LOCATION_UNREGISTERED", unregistered.items().get(0).reasonCode());
        assertNull(((ObjectPoint) unregistered.items().get(0).source()).longitude());

        when(locations.current(PROJECT, SpatialLocationReadApi.ObjectType.PRODUCER, 301L, null))
                .thenReturn(new SpatialLocationReadApi.Current(PROJECT, SpatialLocationReadApi.ObjectType.PRODUCER,
                        301L, null, false, "REGISTERED", 1, 901L, "2026-12-27T00:00:00Z",
                        "WGS84", "100.005", "20.005", "5.00"));
        VerificationResponse inactive = service.location(new VerifyLocationCommand(
                new VersionKey(PROJECT, GEOFENCE, 3), ObjectType.PRODUCER, 301L, null));
        assertEquals("LOCATION_INACTIVE", inactive.items().get(0).reasonCode());
        assertNull(((ObjectPoint) inactive.items().get(0).source()).longitude());
    }

    @Test
    void disabledAreaIsReportedBeforePointQuality() {
        VersionRow disabled = row(3, 1, 2, base, null);
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(disabled);
        when(permissions.requireVerifyTrack(PROJECT)).thenReturn(TENANT);
        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(
                new TrackVO.Vehicle("501", "601", "沪A", "FRESH", point("100.005", "20.005"), null));
        VerificationResponse response = service.latest(new VerifyLatestCommand(
                new VersionKey(PROJECT, GEOFENCE, 3), VEHICLE));
        assertEquals("AREA_DISABLED", response.items().get(0).reasonCode());
    }

    @Test
    void invalidSourcePointAndUnsupportedObjectCrsFailClosed() {
        VersionRow row = row(1, 1, 1, base, null);
        when(versions.getVersion(TENANT, PROJECT, GEOFENCE, 3)).thenReturn(row);
        when(permissions.requireVerifyTrack(PROJECT)).thenReturn(TENANT);
        String captured = GeofenceRules.utc(base.plusSeconds(1));
        TrackVO.Point invalid = new TrackVO.Point("9002", "601", captured, captured,
                0, "bad", "20.005", "0.00", "0.00", "5.00");
        when(tracks.latestVehicle(eq(PROJECT), eq(VEHICLE), any())).thenReturn(
                new TrackVO.Vehicle("501", "601", "沪A", "FRESH", invalid, null));
        VerificationResponse vehicle = service.latest(new VerifyLatestCommand(
                new VersionKey(PROJECT, GEOFENCE, 3), VEHICLE));
        assertEquals("INVALID_SOURCE_POINT", vehicle.items().get(0).reasonCode());
        assertNull(((VehiclePoint) vehicle.items().get(0).source()).longitude());

        when(permissions.requireVerifyLocation(PROJECT, ObjectType.PRODUCER)).thenReturn(TENANT);
        when(locations.current(PROJECT, SpatialLocationReadApi.ObjectType.PRODUCER, 301L, null))
                .thenReturn(new SpatialLocationReadApi.Current(PROJECT, SpatialLocationReadApi.ObjectType.PRODUCER,
                        301L, null, true, "REGISTERED", 1, 901L, "2026-12-27T00:00:00Z",
                        "GCJ02", "100.005", "20.005", "5.00"));
        VerificationResponse object = service.location(new VerifyLocationCommand(
                new VersionKey(PROJECT, GEOFENCE, 3), ObjectType.PRODUCER, 301L, null));
        assertEquals("UNSUPPORTED_CRS", object.items().get(0).reasonCode());
    }

    private static VersionRow row(int versionId, int coordinateSystem, int status,
                                  LocalDateTime from, LocalDateTime to) {
        return new VersionRow(601L, 3, "服务区", status, 1, coordinateSystem, 4, POLYGON,
                "FIELD_SURVEY", "项目资料", "G26", 77L, from, to);
    }

    private TrackVO.Point point(String longitude, String latitude) {
        return pointAt(longitude, latitude, base.plusSeconds(1));
    }

    private String latestReason() {
        return service.latest(new VerifyLatestCommand(new VersionKey(PROJECT, GEOFENCE, 3), VEHICLE))
                .items().get(0).reasonCode();
    }

    private String latestResult() {
        return service.latest(new VerifyLatestCommand(new VersionKey(PROJECT, GEOFENCE, 3), VEHICLE))
                .items().get(0).result();
    }

    private static TrackVO.Vehicle vehicle(String state, TrackVO.Point point) {
        return new TrackVO.Vehicle("501", "601", "沪A", state, point, null);
    }

    private static TrackVO.Point pointAt(String longitude, String latitude, LocalDateTime capturedAt) {
        String captured = GeofenceRules.utc(capturedAt);
        return new TrackVO.Point("9001", "601", captured, captured,
                0, longitude, latitude, "0.00", "0.00", "5.00");
    }
}
