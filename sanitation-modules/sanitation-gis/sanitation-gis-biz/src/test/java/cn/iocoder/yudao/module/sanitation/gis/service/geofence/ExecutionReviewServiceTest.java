package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.device.api.TrackVehicleApi;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.ExecutionReviewVO.ExecutionReviewResponse;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.GeofenceDO;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.TrackPointDO;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper.VersionRow;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.TrackInboxMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.TrackPointMapper;
import cn.iocoder.yudao.module.sanitation.operation.api.CollectionExecutionReviewApi;
import cn.iocoder.yudao.module.sanitation.operation.api.CollectionExecutionReviewApi.Origin;
import cn.iocoder.yudao.module.sanitation.operation.api.CollectionExecutionReviewApi.TaskContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ExecutionReviewServiceTest {
    private static final long TENANT = 2701L, PROJECT = 27101L, VEHICLE = 27501L, AREA = 29701L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 28, 10, 0);
    private static final LocalDateTime FROM = NOW.minusMinutes(10);
    private static final LocalDateTime TO = NOW;
    private static final String POLYGON = GeofenceGeometry.polygon(List.of(
            GeofenceGeometry.coordinate("100.0000000", "20.0000000"),
            GeofenceGeometry.coordinate("100.0100000", "20.0000000"),
            GeofenceGeometry.coordinate("100.0100000", "20.0100000"),
            GeofenceGeometry.coordinate("100.0000000", "20.0100000"))).canonicalJson();

    @Mock private GeofencePermissions permissions;
    @Mock private SecurityFrameworkService security;
    @Mock private TrackVehicleApi vehicles;
    @Mock private TrackPointMapper points;
    @Mock private TrackInboxMapper inbox;
    @Mock private GeofenceMapper geofences;
    @Mock private GeofenceVersionMapper versions;
    @Mock private CollectionExecutionReviewApi operation;

    private ExecutionReviewService service;

    @BeforeEach
    void setUp() {
        service = new ExecutionReviewService(permissions, security, vehicles, points, inbox,
                geofences, versions, operation, Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        when(permissions.requireVerifyTrack(PROJECT)).thenReturn(TENANT);
        when(vehicles.historyWindows(TENANT, PROJECT, VEHICLE, FROM, TO))
                .thenReturn(List.of(new TrackVehicleApi.HistoryWindow(701L, FROM.minusHours(1), null)));
        when(geofences.selectScoped(TENANT, PROJECT, AREA)).thenReturn(new GeofenceDO());
        when(versions.countInvalidSequences(TENANT, PROJECT, List.of(AREA))).thenReturn(0L);
        when(versions.windowVersions(TENANT, PROJECT, AREA, FROM, TO, 129))
                .thenReturn(List.of(row(1L, 1, FROM.minusHours(1), null)));
        when(inbox.scopedRejections(TENANT, PROJECT, VEHICLE, FROM, TO, NOW, 5001))
                .thenReturn(List.of());
    }

    @Test
    void returnsVehicleReviewWithoutTaskLookup() {
        when(points.history(TENANT, PROJECT, VEHICLE, FROM, TO, null, null, 5001))
                .thenReturn(List.of(point(9001L, FROM.plusMinutes(1), "100.0200000", "20.0050000", "5")));

        ExecutionReviewResponse response = service.review(new GeofenceRules.ExecutionReviewCommand(
                GeofenceRules.ExecutionMode.VEHICLE, PROJECT, VEHICLE, AREA, FROM, TO,
                GeofenceRules.ExecutionTimeBasis.EXPLICIT, null, null));

        assertEquals("VEHICLE", response.mode());
        assertEquals("EXPLICIT", response.timeBasis());
        assertEquals(1, response.observations().size());
        assertEquals("OUTSIDE", response.observations().get(0).relation());
        assertEquals(0, response.candidates().size());
        assertEquals("G27-NOMINAL-CONTINUITY-V1", response.ruleVersion());
        assertEquals("NOMINAL_OBSERVATIONS_ONLY", response.interpretation());
        assertTrue(response.completeForSnapshot());
        assertEquals(null, response.task());
        verify(operation, never()).read(anyLong(), anyLong(), anyLong(), anyInt());
    }

    @Test
    void taskModeChecksCollectionPermissionBeforeTaskLookup() {
        when(security.hasPermission("sanitation:collection:query")).thenReturn(false);
        ServiceException error = assertThrows(ServiceException.class, () -> service.review(
                new GeofenceRules.ExecutionReviewCommand(GeofenceRules.ExecutionMode.TASK,
                        PROJECT, VEHICLE, AREA, FROM, TO, GeofenceRules.ExecutionTimeBasis.PLANNED,
                        28001L, 3)));
        assertEquals(FORBIDDEN.getCode(), error.getCode());
        verify(operation, never()).read(anyLong(), anyLong(), anyLong(), anyInt());
    }

    @Test
    void taskModeMapsTaskSnapshotAndRejectsMismatchedTimeBasis() {
        when(security.hasPermission("sanitation:collection:query")).thenReturn(true);
        TaskContext task = new TaskContext(28001L, 3, PROJECT, VEHICLE, "29001", "任务", 1,
                java.time.LocalDate.of(2026, 12, 28), FROM, TO, FROM.plusMinutes(1), TO,
                List.of(), new Origin("NOT_AUTHORIZED", null, null, null));
        when(operation.read(PROJECT, 28001L, VEHICLE, 3)).thenReturn(task);
        when(points.history(TENANT, PROJECT, VEHICLE, FROM, TO, null, null, 5001)).thenReturn(List.of());

        ExecutionReviewResponse response = service.review(new GeofenceRules.ExecutionReviewCommand(
                GeofenceRules.ExecutionMode.TASK, PROJECT, VEHICLE, AREA, FROM, TO,
                GeofenceRules.ExecutionTimeBasis.PLANNED, 28001L, 3));
        assertNotNull(response.task());
        assertEquals("NOT_AUTHORIZED", response.task().origin().state());
        assertEquals("PLANNED", response.timeBasis());

        ServiceException invalid = assertThrows(ServiceException.class, () -> service.review(
                new GeofenceRules.ExecutionReviewCommand(GeofenceRules.ExecutionMode.TASK,
                        PROJECT, VEHICLE, AREA, FROM, TO, GeofenceRules.ExecutionTimeBasis.ACTUAL,
                        28001L, 3)));
        assertEquals(BAD_REQUEST.getCode(), invalid.getCode());
    }

    @Test
    void rejectsFutureWindowAndOversizedPointRead() {
        ServiceException future = assertThrows(ServiceException.class, () -> service.review(
                new GeofenceRules.ExecutionReviewCommand(GeofenceRules.ExecutionMode.VEHICLE,
                        PROJECT, VEHICLE, AREA, FROM, NOW.plus(1, ChronoUnit.MILLIS), GeofenceRules.ExecutionTimeBasis.EXPLICIT,
                        null, null)));
        assertEquals(BAD_REQUEST.getCode(), future.getCode());

        List<TrackPointDO> rows = Collections.nCopies(5001, point(9001L, FROM.plusSeconds(1),
                "100.0200000", "20.0050000", "5"));
        when(points.history(TENANT, PROJECT, VEHICLE, FROM, TO, null, null, 5001)).thenReturn(rows);
        ServiceException limited = assertThrows(ServiceException.class, () -> service.review(
                new GeofenceRules.ExecutionReviewCommand(GeofenceRules.ExecutionMode.VEHICLE,
                        PROJECT, VEHICLE, AREA, FROM, TO, GeofenceRules.ExecutionTimeBasis.EXPLICIT,
                        null, null)));
        assertEquals(BAD_REQUEST.getCode(), limited.getCode());
        assertTrue(limited.getMessage().startsWith("LIMIT_EXCEEDED:"));
    }

    @Test
    void rejectsHistoryVersionAndRejectionRowsAtTheReadLimit() {
        when(vehicles.historyWindows(TENANT, PROJECT, VEHICLE, FROM, TO))
                .thenReturn(Collections.nCopies(129,
                        new TrackVehicleApi.HistoryWindow(701L, FROM.minusHours(1), null)));
        ServiceException histories = assertThrows(ServiceException.class, () -> service.review(
                new GeofenceRules.ExecutionReviewCommand(GeofenceRules.ExecutionMode.VEHICLE,
                        PROJECT, VEHICLE, AREA, FROM, TO, GeofenceRules.ExecutionTimeBasis.EXPLICIT,
                        null, null)));
        assertEquals(BAD_REQUEST.getCode(), histories.getCode());
        assertTrue(histories.getMessage().startsWith("LIMIT_EXCEEDED:"));

        when(vehicles.historyWindows(TENANT, PROJECT, VEHICLE, FROM, TO))
                .thenReturn(List.of(new TrackVehicleApi.HistoryWindow(701L, FROM.minusHours(1), null)));
        when(versions.windowVersions(TENANT, PROJECT, AREA, FROM, TO, 129))
                .thenReturn(Collections.nCopies(129, row(1L, 1, FROM.minusHours(1), null)));
        ServiceException versionsError = assertThrows(ServiceException.class, () -> service.review(
                new GeofenceRules.ExecutionReviewCommand(GeofenceRules.ExecutionMode.VEHICLE,
                        PROJECT, VEHICLE, AREA, FROM, TO, GeofenceRules.ExecutionTimeBasis.EXPLICIT,
                        null, null)));
        assertEquals(BAD_REQUEST.getCode(), versionsError.getCode());
        assertTrue(versionsError.getMessage().startsWith("LIMIT_EXCEEDED:"));

        when(versions.windowVersions(TENANT, PROJECT, AREA, FROM, TO, 129))
                .thenReturn(List.of(row(1L, 1, FROM.minusHours(1), null)));
        when(inbox.scopedRejections(TENANT, PROJECT, VEHICLE, FROM, TO, NOW, 5001))
                .thenReturn(Collections.nCopies(5001,
                        new TrackInboxMapper.Rejection(FROM.plusSeconds(1), "INVALID_FIX")));
        when(points.history(TENANT, PROJECT, VEHICLE, FROM, TO, null, null, 5001))
                .thenReturn(List.of());
        ServiceException rejections = assertThrows(ServiceException.class, () -> service.review(
                new GeofenceRules.ExecutionReviewCommand(GeofenceRules.ExecutionMode.VEHICLE,
                        PROJECT, VEHICLE, AREA, FROM, TO, GeofenceRules.ExecutionTimeBasis.EXPLICIT,
                        null, null)));
        assertEquals(BAD_REQUEST.getCode(), rejections.getCode());
        assertTrue(rejections.getMessage().startsWith("LIMIT_EXCEEDED:"));
    }

    @Test
    void strictHttpJsonAndDirectCommandsRejectAmbiguityAndIllegalShapes() {
        String valid = "{\"mode\":\"VEHICLE\",\"projectId\":\"27101\",\"vehicleId\":\"27501\","
                + "\"geofenceId\":\"29701\",\"from\":\"2026-12-28T09:50:00.000Z\","
                + "\"to\":\"2026-12-28T10:00:00.000Z\",\"timeBasis\":\"EXPLICIT\"}";
        assertNotNull(GeofenceRules.parseExecutionReview(valid));
        for (String invalid : List.of(
                valid.replace("\"mode\":\"VEHICLE\"", "\"mode\":\"VEHICLE\",\"mode\":\"TASK\""),
                valid.substring(0, valid.length() - 1) + ",\"tenantId\":\"2701\"}",
                valid + " {}",
                valid.replace("\"projectId\":\"27101\"", "\"projectId\":27101"),
                valid.replace("\"vehicleId\":\"27501\"", "\"vehicleId\":null"),
                valid.replace("2026-12-28T09:50:00.000Z", "2026-12-28T09:50:00+08:00"),
                valid.replace("2026-12-28T09:50:00.000Z", "2026-12-28T09:50:00.0001Z"),
                valid.replace("\"timeBasis\":\"EXPLICIT\"", "\"taskId\":\"28001\",\"timeBasis\":\"EXPLICIT\""),
                valid.replace("\"timeBasis\":\"EXPLICIT\"", "\"timeBasis\":\"PLANNED\""))) {
            ServiceException error = assertThrows(ServiceException.class,
                    () -> GeofenceRules.parseExecutionReview(invalid));
            assertEquals(BAD_REQUEST.getCode(), error.getCode());
        }

        assertEquals(BAD_REQUEST.getCode(), assertThrows(ServiceException.class, () ->
                GeofenceRules.normalizeExecutionReview(null)).getCode());
        assertEquals(BAD_REQUEST.getCode(), assertThrows(ServiceException.class, () ->
                GeofenceRules.normalizeExecutionReview(new GeofenceRules.ExecutionReviewCommand(
                        GeofenceRules.ExecutionMode.VEHICLE, 0, VEHICLE, AREA, FROM, TO,
                        GeofenceRules.ExecutionTimeBasis.EXPLICIT, null, null))).getCode());
        assertEquals(BAD_REQUEST.getCode(), assertThrows(ServiceException.class, () ->
                GeofenceRules.normalizeExecutionReview(new GeofenceRules.ExecutionReviewCommand(
                        GeofenceRules.ExecutionMode.VEHICLE, PROJECT, VEHICLE, AREA,
                        FROM.plusNanos(1_000), TO, GeofenceRules.ExecutionTimeBasis.EXPLICIT,
                        null, null))).getCode());
        assertEquals(BAD_REQUEST.getCode(), assertThrows(ServiceException.class, () ->
                GeofenceRules.normalizeExecutionReview(new GeofenceRules.ExecutionReviewCommand(
                        GeofenceRules.ExecutionMode.VEHICLE, PROJECT, VEHICLE, AREA, FROM,
                        FROM.plusHours(24).plusSeconds(1), GeofenceRules.ExecutionTimeBasis.EXPLICIT,
                        null, null))).getCode());
        assertEquals(BAD_REQUEST.getCode(), assertThrows(ServiceException.class, () ->
                GeofenceRules.normalizeExecutionReview(new GeofenceRules.ExecutionReviewCommand(
                        GeofenceRules.ExecutionMode.TASK, PROJECT, VEHICLE, AREA, FROM, TO,
                        GeofenceRules.ExecutionTimeBasis.EXPLICIT, null, 1))).getCode());
    }

    @Test
    void rejectsPointWithWrongProjectScopeBeforeAlgorithmRuns() {
        TrackPointDO wrong = point(9001L, FROM.plusSeconds(1), "100.0200000", "20.0050000", "5");
        wrong.setProjectId(PROJECT + 1);
        when(points.history(TENANT, PROJECT, VEHICLE, FROM, TO, null, null, 5001)).thenReturn(List.of(wrong));
        assertThrows(IllegalStateException.class, () -> service.review(
                new GeofenceRules.ExecutionReviewCommand(GeofenceRules.ExecutionMode.VEHICLE,
                        PROJECT, VEHICLE, AREA, FROM, TO, GeofenceRules.ExecutionTimeBasis.EXPLICIT,
                        null, null)));
    }

    private static VersionRow row(long id, int version, LocalDateTime from, LocalDateTime to) {
        return new VersionRow(id, version, "区域", 1, 1, 1, 4, POLYGON,
                "FIELD_SURVEY", "项目资料", "G27", 1L, from, to);
    }

    private static TrackPointDO point(long eventId, LocalDateTime at, String lon, String lat, String accuracy) {
        TrackPointDO row = new TrackPointDO();
        row.setTenantId(TENANT);
        row.setProjectId(PROJECT);
        row.setVehicleId(VEHICLE);
        row.setSourceEventId(eventId);
        row.setVehicleHistoryId(701L);
        row.setDeviceId(901L);
        row.setInstallationId(902L);
        row.setTerminalId(903L);
        row.setSourceGrantId(904L);
        row.setSourceKind(0);
        row.setCoordinateSystem(0);
        row.setCapturedAt(at);
        row.setReceivedAt(at);
        row.setLongitude(new BigDecimal(lon));
        row.setLatitude(new BigDecimal(lat));
        row.setAccuracyM(new BigDecimal(accuracy));
        return row;
    }
}
