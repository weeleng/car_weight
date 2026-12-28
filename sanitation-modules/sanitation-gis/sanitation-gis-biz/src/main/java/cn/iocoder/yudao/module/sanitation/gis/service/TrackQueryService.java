package cn.iocoder.yudao.module.sanitation.gis.service;

import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.device.api.TrackVehicleApi;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.TrackVO.*;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.TrackPointDO;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.TrackInboxMapper;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.TrackPointMapper;
import cn.iocoder.yudao.module.sanitation.operation.api.TrackWeighingApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
public class TrackQueryService {
    private static final String SPATIAL_QUERY = "sanitation:spatial:query";
    private static final String TRACK_QUERY = "sanitation:track:query";
    private final ProjectAccessApi access;
    private final SecurityFrameworkService security;
    private final TrackVehicleApi vehicles;
    private final TrackWeighingApi weighing;
    private final TrackPointMapper points;
    private final TrackInboxMapper inbox;

    public Latest latest(long project,int page,int size) {
        long tenant=authorize(project);
        if (page<1 || size<1 || size>100) throw exception(BAD_REQUEST);
        var now=now();
        var matching=vehicles.current(tenant,project,now,size,(long)(page-1)*size);
        return buildLatest(tenant, project, now, matching);
    }

    public Latest latestKitchen(long project, int page, int size) {
        long tenant = authorizeKitchen(project);
        if (page < 1 || size < 1 || size > 100) throw exception(BAD_REQUEST);
        var now = now();
        var matching = vehicles.currentKitchen(tenant, project, now, size, (long) (page - 1) * size);
        return buildLatest(tenant, project, now, matching);
    }

    public Vehicle latestVehicle(long project, long vehicle, LocalDateTime at) {
        long tenant = authorizeTrack(project);
        if (vehicle <= 0 || at == null) throw exception(BAD_REQUEST);
        var current = vehicles.currentById(tenant, project, vehicle, at)
                .orElseThrow(() -> exception(FORBIDDEN));
        var result = buildLatest(tenant, project, at, new TrackVehicleApi.Page(1, List.of(current)));
        if (result.list().size() != 1) throw new IllegalStateException("Missing exact current vehicle");
        return result.list().get(0);
    }

    private Latest buildLatest(long tenant, long project, LocalDateTime now, TrackVehicleApi.Page matching) {
        if (matching.vehicles().isEmpty()) return new Latest(utc(now),List.of(),matching.total());
        var ids=matching.vehicles().stream().map(TrackVehicleApi.Vehicle::historyId).toList();
        var positions=points.latest(tenant,project,ids).stream()
                .collect(Collectors.groupingBy(TrackPointDO::getVehicleHistoryId));
        var vehicleIds=matching.vehicles().stream().map(TrackVehicleApi.Vehicle::vehicleId).toList();
        if (new HashSet<>(vehicleIds).size()!=vehicleIds.size()) throw new IllegalStateException("Ambiguous current vehicle history");
        var diagnostics=inbox.diagnostics(tenant,project,vehicleIds).stream()
                .collect(Collectors.toMap(TrackInboxMapper.Diagnostic::vehicleId,d -> d));
        var rows=matching.vehicles().stream().map(v -> {
            var choice=TrackPointRules.latest(positions.getOrDefault(v.historyId(),List.of()),now);
            var rejected=diagnostics.get(v.vehicleId());
            return new Vehicle(Long.toString(v.vehicleId()),Long.toString(v.historyId()),v.plate(),choice.state().name(),
                    choice.point()==null?null:view(choice.point()),
                    rejected==null?null:new Diagnostic(rejected.sourceKind(),utc(rejected.capturedAt()),
                            utc(rejected.receivedAt()),rejected.reasonCode()));
        }).toList();
        return new Latest(utc(now),rows,matching.total());
    }

    public History history(long project,long vehicle,String from,String to,String token,int limit) {
        long tenant=authorize(project);
        LocalDateTime start=parse(from), end=parse(to);
        if (!start.isBefore(end) || end.isAfter(start.plusHours(24)) || limit<1 || limit>500) throw exception(BAD_REQUEST);
        if (!vehicles.hasHistory(tenant,project,vehicle,start,end)) throw exception(FORBIDDEN);
        String scope=tenant+"|"+project+"|"+vehicle+"|"+utc(start)+"|"+utc(end)+"|";
        Cursor cursor=readCursor(scope,token,start,end);
        var rows=points.history(tenant,project,vehicle,start,end,cursor==null?null:cursor.time(),
                cursor==null?null:cursor.event(),limit+1);
        boolean more=rows.size()>limit;
        var selected=more?rows.subList(0,limit):rows;
        var last=more?selected.get(selected.size()-1):null;
        String next=last==null?null:Base64.getUrlEncoder().withoutPadding().encodeToString(
                (scope+utc(last.getCapturedAt())+"|"+last.getSourceEventId()).getBytes(StandardCharsets.US_ASCII));
        return new History(selected.stream().map(TrackQueryService::view).toList(),next);
    }

    public WeighingLocation location(long project,long weighingId) {
        long tenant=authorize(project);
        var row=weighing.find(tenant,project,weighingId).orElseThrow(() -> exception(FORBIDDEN));
        var queried=now();
        boolean verified="VERIFIED_DEVICE_TIME".equals(row.timeQuality()) && row.occurredAt()!=null
                && !row.occurredAt().isAfter(queried);
        String status="UNAVAILABLE",reason="UNTRUSTED_WEIGHING_TIME";
        TrackPointDO source=null;
        if (verified) {
            if ("WGS84".equals(row.coordinateSystem()) && TrackPointRules.coordinates(row.longitude(),row.latitude())) {
                status="ORIGINAL_REPORTED";
                reason=null;
            } else {
                if (row.historyId()!=null) {
                    source=points.nearby(tenant,project,row.vehicleId(),row.historyId(),
                            row.occurredAt().minusSeconds(TrackPointRules.WEIGHING_SECONDS),row.occurredAt());
                }
                if (source!=null) {
                    status="AUXILIARY_NEARBY";
                    reason=null;
                } else if ((row.longitude()!=null || row.latitude()!=null) && !"WGS84".equals(row.coordinateSystem())) {
                    status="UNKNOWN_CRS";
                    reason="UNVERIFIED_ORIGINAL_COORDINATE_SYSTEM";
                } else {
                    reason=row.historyId()==null?"NO_TRUSTED_WEIGHING_HISTORY":"NO_NEARBY_POINT";
                }
            }
        }
        return new WeighingLocation(status,reason,utc(queried),utc(row.occurredAt()),number(row.longitude()),
                number(row.latitude()),row.coordinateSystem(),source==null?null:view(source),
                source==null?null:Duration.between(source.getCapturedAt(),row.occurredAt()).toMillis());
    }

    private long authorize(long project) {
        long tenant=access.requireTenant();
        access.requireProject(project);
        return tenant;
    }

    private long authorizeKitchen(long project) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        if (!security.hasPermission(SPATIAL_QUERY) || !security.hasPermission(TRACK_QUERY)) {
            throw exception(FORBIDDEN);
        }
        return tenant;
    }

    private long authorizeTrack(long project) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        if (!security.hasPermission(TRACK_QUERY)) throw exception(FORBIDDEN);
        return tenant;
    }

    private record Cursor(LocalDateTime time,long event) {}

    private static Cursor readCursor(String scope,String input,LocalDateTime from,LocalDateTime to) {
        if (input==null) return null;
        try {
            if (input.isEmpty() || input.length()>320 || !input.matches("[A-Za-z0-9_-]+"))
                throw new IllegalArgumentException("Malformed cursor");
            byte[] data=Base64.getUrlDecoder().decode(input);
            if (!input.equals(Base64.getUrlEncoder().withoutPadding().encodeToString(data))) throw new IllegalArgumentException();
            String decoded=new String(data,StandardCharsets.US_ASCII);
            if (!decoded.startsWith(scope)) throw new IllegalArgumentException();
            var key=decoded.substring(scope.length()).split("\\|",-1);
            if (key.length!=2 || !key[1].matches("[1-9][0-9]{0,18}")) throw new IllegalArgumentException();
            var after=parse(key[0]);
            if (after.isBefore(from) || !after.isBefore(to)) throw new IllegalArgumentException();
            return new Cursor(after,Long.parseLong(key[1]));
        } catch (IllegalArgumentException invalid) {
            throw exception(BAD_REQUEST);
        }
    }

    private static LocalDateTime parse(String text) {
        try {
            return LocalDateTime.ofInstant(TrackPointRules.parseUtc(text),ZoneOffset.UTC);
        } catch (IllegalArgumentException | DateTimeException error) {
            throw exception(BAD_REQUEST);
        }
    }

    private static Point view(TrackPointDO point) {
        return new Point(point.getSourceEventId().toString(),point.getVehicleHistoryId().toString(),utc(point.getCapturedAt()),
                utc(point.getReceivedAt()),point.getSourceKind(),number(point.getLongitude()),number(point.getLatitude()),
                number(point.getSpeedKmh()),number(point.getHeadingDeg()),number(point.getAccuracyM()));
    }

    private static LocalDateTime now() { return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS); }
    private static String utc(LocalDateTime value) { return value==null?null:value.toInstant(ZoneOffset.UTC).toString(); }
    private static String number(BigDecimal value) { return value==null?null:value.toPlainString(); }
}
