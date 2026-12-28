package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.module.sanitation.base.api.SpatialLocationReadApi;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.GeofenceVO.*;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.TrackVO;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.GeofenceVersionMapper.VersionRow;
import cn.iocoder.yudao.module.sanitation.gis.service.TrackQueryService;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceRules.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class GeofenceVerifyService {
    private static final String INTERPRETATION = "NOMINAL_POINT_RELATION";
    private static final String INSIDE = "INSIDE", OUTSIDE = "OUTSIDE", BOUNDARY = "BOUNDARY", UNKNOWN = "UNKNOWN";
    private static final String AREA_VERSION_NOT_EFFECTIVE = "AREA_VERSION_NOT_EFFECTIVE";
    private static final String AREA_DISABLED = "AREA_DISABLED";
    private static final String NO_VALID_POSITION = "NO_VALID_POSITION";
    private static final String STALE_POSITION = "STALE_POSITION";
    private static final String LOCATION_INACTIVE = "LOCATION_INACTIVE";
    private static final String LOCATION_UNREGISTERED = "LOCATION_UNREGISTERED";
    private static final String LOCATION_WITHDRAWN = "LOCATION_WITHDRAWN";
    private static final String INVALID_SOURCE_POINT = "INVALID_SOURCE_POINT";
    private static final String UNSUPPORTED_CRS = "UNSUPPORTED_CRS";
    private static final String CRS_MISMATCH = "CRS_MISMATCH";
    private static final String INSUFFICIENT_ACCURACY = "INSUFFICIENT_ACCURACY";
    private static final Pattern ACCURACY = Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]{1,6})?");

    private final GeofenceMapper geofences;
    private final GeofenceVersionMapper versions;
    private final GeofencePermissions permissions;
    private final TrackQueryService tracks;
    private final SpatialLocationReadApi locations;
    private final Clock clock;

    @Autowired
    public GeofenceVerifyService(GeofenceMapper geofences, GeofenceVersionMapper versions,
                                 GeofencePermissions permissions, TrackQueryService tracks,
                                 SpatialLocationReadApi locations) {
        this(geofences, versions, permissions, tracks, locations, Clock.systemUTC());
    }

    GeofenceVerifyService(GeofenceMapper geofences, GeofenceVersionMapper versions,
                          GeofencePermissions permissions, TrackQueryService tracks,
                          SpatialLocationReadApi locations, Clock clock) {
        this.geofences = geofences;
        this.versions = versions;
        this.permissions = permissions;
        this.tracks = tracks;
        this.locations = locations;
        this.clock = clock;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public VerificationResponse latest(VerifyLatestCommand input) {
        VerifyLatestCommand command = GeofenceRules.normalizeVerifyLatest(input);
        long tenant = permissions.requireVerifyTrack(command.key().projectId());
        LocalDateTime queriedAt = now();
        LoadedVersion area = loadVersion(tenant, command.key());
        TrackVO.Vehicle vehicle = tracks.latestVehicle(command.key().projectId(), command.vehicleId(), queriedAt);
        String areaTimeReason = areaTimeProblem(area.row(), queriedAt);
        PointData data = vehicle.position() == null ? null : sourcePoint(
                vehicle.position().longitude(), vehicle.position().latitude(), vehicle.position().accuracyM());
        VehiclePoint source = vehiclePoint(Long.toString(command.vehicleId()), vehicle.historyId(), vehicle.position(),
                vehicle.positionState(), data);
        Evaluation evaluation;
        String pointProblem = vehicle.position() == null
                || "NO_VALID_POSITION".equals(vehicle.positionState())
                ? null : latestPointProblem(area.row(), vehicle.position(), queriedAt);
        if (areaTimeReason != null) {
            evaluation = unknown(areaTimeReason);
        } else if (AREA_VERSION_NOT_EFFECTIVE.equals(pointProblem)) {
            evaluation = unknown(AREA_VERSION_NOT_EFFECTIVE);
        } else if (area.row().areaStatus() == AreaStatus.DISABLED.code()) {
            evaluation = unknown(AREA_DISABLED);
        } else if (vehicle.position() == null || "NO_VALID_POSITION".equals(vehicle.positionState())) {
            evaluation = unknown(NO_VALID_POSITION);
        } else if (pointProblem != null) {
            evaluation = unknown(pointProblem);
        } else if ("STALE".equals(vehicle.positionState())) {
            evaluation = unknown(STALE_POSITION);
        } else {
            evaluation = evaluateVehicle(area, data);
        }
        return response(queriedAt, command.key(), area.view(), "LATEST", List.of(item(evaluation, source)), null);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public VerificationResponse history(VerifyHistoryCommand input) {
        VerifyHistoryCommand command = GeofenceRules.normalizeVerifyHistory(input);
        long tenant = permissions.requireVerifyTrack(command.key().projectId());
        LocalDateTime queriedAt = now();
        if (command.to().isAfter(queriedAt)) throw exception(BAD_REQUEST);
        String inner = GeofenceRules.decodeCursor(command.cursor(), command.key(), command.vehicleId(),
                command.from(), command.to());
        LoadedVersion area = loadVersion(tenant, command.key());
        TrackVO.History history = tracks.history(command.key().projectId(), command.vehicleId(),
                GeofenceRules.utc(command.from()), GeofenceRules.utc(command.to()), inner, command.limit());
        List<VerificationItem> items = new ArrayList<>(history.list().size());
        for (TrackVO.Point point : history.list()) {
            PointData data = sourcePoint(point.longitude(), point.latitude(), point.accuracyM());
            VehiclePoint source = vehiclePoint(Long.toString(command.vehicleId()), point.historyId(), point,
                    "HISTORICAL", data);
            String problem = historyAreaProblem(area.row(), point.capturedAt());
            Evaluation evaluation = problem != null ? new Evaluation(UNKNOWN, problem, "UNQUALIFIED")
                    : evaluateVehicle(area, data);
            items.add(item(evaluation, source));
        }
        String next = history.nextCursor() == null ? null : GeofenceRules.encodeCursor(command.key(),
                command.vehicleId(), command.from(), command.to(), history.nextCursor());
        return response(queriedAt, command.key(), area.view(), "HISTORY", List.copyOf(items), next);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public VerificationResponse location(VerifyLocationCommand input) {
        VerifyLocationCommand command = GeofenceRules.normalizeVerifyLocation(input);
        long tenant = permissions.requireVerifyLocation(command.key().projectId(), command.type());
        LocalDateTime queriedAt = now();
        LoadedVersion area = loadVersion(tenant, command.key());
        SpatialLocationReadApi.Current current = locations.current(command.key().projectId(),
                SpatialLocationReadApi.ObjectType.valueOf(command.type().name()),
                command.producerId(), command.servicePointId());
        ObjectData data = sourceObject(current);
        ObjectPoint source = objectPoint(command, current, data);
        String areaProblem = areaProblem(area.row(), queriedAt);
        Evaluation evaluation = areaProblem != null ? new Evaluation(UNKNOWN, areaProblem, "UNQUALIFIED")
                : evaluateObject(area, current, data);
        return response(queriedAt, command.key(), area.view(), "LOCATION", List.of(item(evaluation, source)), null);
    }

    private LoadedVersion loadVersion(long tenant, VersionKey key) {
        if (geofences.selectScoped(tenant, key.projectId(), key.geofenceId()) == null) {
            throw exception(FORBIDDEN);
        }
        if (versions.countInvalidSequences(tenant, key.projectId(), List.of(key.geofenceId())) != 0) {
            throw new IllegalStateException("Geofence version sequence is incomplete");
        }
        VersionRow row = versions.getVersion(tenant, key.projectId(), key.geofenceId(), key.version());
        if (row == null) throw exception(FORBIDDEN);
        if (row.version() == null || row.version() != key.version()) {
            throw new IllegalStateException("Geofence version lookup disagreed with requested version");
        }
        GeofenceGeometry.Polygon polygon = GeofenceGeometry.decodeStored(row.polygonJson(), row.vertexCount());
        List<List<String>> coordinates = polygon.closedRing().stream()
                .map(point -> List.of(point.longitudeText(), point.latitudeText())).toList();
        VersionView view = new VersionView(Long.toString(row.versionId()), row.version(), row.areaName(),
                AreaStatus.fromCode(row.areaStatus()).name(), ActionType.fromCode(row.actionType()).name(),
                CoordinateSystem.fromCode(row.coordinateSystem()).name(), coordinates, row.vertexCount(),
                row.sourceProvider(), row.sourceReference(), row.reason(), Long.toString(row.actorUserId()),
                GeofenceRules.utc(row.effectiveFrom()), GeofenceRules.utc(row.effectiveTo()));
        return new LoadedVersion(row, view, polygon,
                CoordinateSystem.fromCode(row.coordinateSystem()));
    }

    private Evaluation evaluateVehicle(LoadedVersion area, PointData data) {
        if (data == null || !data.coordinatesValid()) return unknown(INVALID_SOURCE_POINT);
        if (data.accuracyFormatInvalid()) return unknown(INVALID_SOURCE_POINT);
        if (area.coordinateSystem() != CoordinateSystem.WGS84) return unknown(CRS_MISMATCH);
        if (data.accuracy() == null || data.accuracy().compareTo(BigDecimal.ZERO) <= 0
                || data.accuracy().compareTo(BigDecimal.valueOf(100)) > 0) {
            return unknown(INSUFFICIENT_ACCURACY);
        }
        GeofenceGeometry.Relation relation = GeofenceGeometry.relation(area.polygon(), data.coordinate());
        return new Evaluation(relation.name(), null, "REPORTED_ACCURACY");
    }

    private Evaluation evaluateObject(LoadedVersion area, SpatialLocationReadApi.Current current, ObjectData data) {
        if (!current.effective()) return unknown(LOCATION_INACTIVE);
        if ("UNREGISTERED".equals(current.state())) return unknown(LOCATION_UNREGISTERED);
        if ("WITHDRAWN".equals(current.state())) return unknown(LOCATION_WITHDRAWN);
        if (!"REGISTERED".equals(current.state())) return unknown(INVALID_SOURCE_POINT);
        if (data == null || !data.coordinatesValid() || data.accuracyFormatInvalid()) {
            return unknown(INVALID_SOURCE_POINT);
        }
        String crs = current.coordinateSystem();
        if (!"WGS84".equals(crs) && !"CGCS2000".equals(crs)) return unknown(UNSUPPORTED_CRS);
        if (!crs.equals(area.coordinateSystem().name())) return unknown(CRS_MISMATCH);
        if (data.accuracy() != null && data.accuracy().compareTo(BigDecimal.ZERO) <= 0) {
            return unknown(INVALID_SOURCE_POINT);
        }
        GeofenceGeometry.Relation relation = GeofenceGeometry.relation(area.polygon(), data.coordinate());
        String quality = data.accuracy() == null ? "DECLARED_ACCURACY_UNKNOWN" : "DECLARED_ACCURACY";
        return new Evaluation(relation.name(), null, quality);
    }

    private static Evaluation unknown(String reason) {
        return new Evaluation(UNKNOWN, reason, "UNQUALIFIED");
    }

    private static VerificationItem item(Evaluation evaluation, Source source) {
        return new VerificationItem(evaluation.result(), evaluation.reasonCode(), evaluation.quality(), source);
    }

    private static VerificationResponse response(LocalDateTime queriedAt, VersionKey key, VersionView area,
                                                 String mode, List<VerificationItem> items, String nextCursor) {
        int inside = 0, outside = 0, boundary = 0, unknown = 0;
        for (VerificationItem item : items) {
            switch (item.result()) {
                case INSIDE -> inside++;
                case OUTSIDE -> outside++;
                case BOUNDARY -> boundary++;
                default -> unknown++;
            }
        }
        return new VerificationResponse(GeofenceRules.utc(queriedAt), Long.toString(key.projectId()),
                Long.toString(key.geofenceId()), area, mode, INTERPRETATION, items,
                new Summary(inside, outside, boundary, unknown, items.size()), nextCursor);
    }

    private static String areaProblem(VersionRow row, LocalDateTime at) {
        String timeProblem = areaTimeProblem(row, at);
        if (timeProblem != null) return timeProblem;
        return row.areaStatus() == AreaStatus.DISABLED.code() ? AREA_DISABLED : null;
    }

    private static String areaTimeProblem(VersionRow row, LocalDateTime at) {
        return inAreaInterval(row, at) ? null : AREA_VERSION_NOT_EFFECTIVE;
    }

    private static String latestPointProblem(VersionRow row, TrackVO.Point point, LocalDateTime queriedAt) {
        if (point.capturedAt() == null || point.capturedAt().isBlank()) return NO_VALID_POSITION;
        LocalDateTime capturedAt = GeofenceRules.tryParseUtc(point.capturedAt());
        if (capturedAt == null) return INVALID_SOURCE_POINT;
        if (!inAreaInterval(row, capturedAt)) return AREA_VERSION_NOT_EFFECTIVE;
        if (capturedAt.isAfter(queriedAt)) return INVALID_SOURCE_POINT;
        return null;
    }

    private static String historyAreaProblem(VersionRow row, String capturedAt) {
        if (capturedAt == null || capturedAt.isBlank()) return INVALID_SOURCE_POINT;
        LocalDateTime time = GeofenceRules.tryParseUtc(capturedAt);
        if (time == null) return INVALID_SOURCE_POINT;
        if (!inAreaInterval(row, time)) {
            return AREA_VERSION_NOT_EFFECTIVE;
        }
        return row.areaStatus() == AreaStatus.DISABLED.code() ? AREA_DISABLED : null;
    }

    private static PointData sourcePoint(String longitude, String latitude, String accuracyText) {
        GeofenceGeometry.Coordinate coordinate = null;
        boolean valid = false;
        if (longitude != null && latitude != null) {
            try {
                coordinate = GeofenceGeometry.coordinate(longitude, latitude);
                valid = true;
            } catch (IllegalArgumentException invalid) {
                valid = false;
            }
        }
        boolean invalidAccuracy = false;
        BigDecimal accuracy = null;
        String accuracyDisplay = null;
        if (accuracyText != null) {
            try {
                if (!ACCURACY.matcher(accuracyText).matches()) throw new NumberFormatException();
                accuracy = new BigDecimal(accuracyText);
                accuracyDisplay = accuracy.toPlainString();
            } catch (NumberFormatException invalid) {
                invalidAccuracy = true;
            }
        }
        return new PointData(coordinate, valid, accuracy, invalidAccuracy,
                valid ? coordinate.longitudeText() : null, valid ? coordinate.latitudeText() : null,
                accuracyDisplay);
    }

    private static ObjectData sourceObject(SpatialLocationReadApi.Current current) {
        return sourceObject(current.longitude(), current.latitude(), current.accuracyM());
    }

    private static ObjectData sourceObject(String longitude, String latitude, String accuracyText) {
        PointData point = sourcePoint(longitude, latitude, accuracyText);
        return new ObjectData(point.coordinate(), point.coordinatesValid(), point.accuracy(),
                point.accuracyFormatInvalid(), point.longitudeText(), point.latitudeText(), point.accuracyDisplay());
    }

    private static VehiclePoint vehiclePoint(String vehicleId, String historyId, TrackVO.Point point,
                                             String state, PointData data) {
        boolean display = data != null && data.coordinatesValid() && !data.accuracyFormatInvalid();
        return new VehiclePoint("VEHICLE_POINT", vehicleId, historyId,
                point == null ? null : point.eventId(), point == null ? null : point.capturedAt(),
                point == null ? null : point.receivedAt(), point == null ? null : point.sourceKind(),
                state, display ? "WGS84" : null, display ? data.longitudeText() : null,
                display ? data.latitudeText() : null, display ? data.accuracyDisplay() : null);
    }

    private static ObjectPoint objectPoint(VerifyLocationCommand command,
                                           SpatialLocationReadApi.Current current, ObjectData data) {
        boolean display = current.effective() && "REGISTERED".equals(current.state())
                && data.coordinatesValid() && !data.accuracyFormatInvalid();
        return new ObjectPoint("OBJECT_POINT", command.type().name(), Long.toString(command.producerId()),
                command.servicePointId() == null ? null : Long.toString(command.servicePointId()),
                current.version(), current.versionId() == null ? null : Long.toString(current.versionId()),
                current.state(), current.effective(), current.actedAt(),
                display ? current.coordinateSystem() : null, display ? data.longitudeText() : null,
                display ? data.latitudeText() : null, display ? data.accuracyDisplay() : null);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }

    private static boolean inAreaInterval(VersionRow row, LocalDateTime at) {
        return at != null && !at.isBefore(row.effectiveFrom())
                && (row.effectiveTo() == null || at.isBefore(row.effectiveTo()));
    }

    private record LoadedVersion(VersionRow row, VersionView view, GeofenceGeometry.Polygon polygon,
                                 CoordinateSystem coordinateSystem) {}
    private record Evaluation(String result, String reasonCode, String quality) {}
    private record PointData(GeofenceGeometry.Coordinate coordinate, boolean coordinatesValid,
                             BigDecimal accuracy, boolean accuracyFormatInvalid, String longitudeText,
                             String latitudeText, String accuracyDisplay) {}
    private record ObjectData(GeofenceGeometry.Coordinate coordinate, boolean coordinatesValid,
                              BigDecimal accuracy, boolean accuracyFormatInvalid, String longitudeText,
                              String latitudeText, String accuracyDisplay) {}
}
