package cn.iocoder.yudao.module.sanitation.gis.service;

import cn.iocoder.yudao.module.sanitation.device.api.TrackVehicleApi;
import cn.iocoder.yudao.module.sanitation.device.api.TrackVehicleApi.Installation;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.TrackOriginalApi.TrackOriginal;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.*;
import cn.iocoder.yudao.module.sanitation.gis.dal.mysql.*;
import cn.iocoder.yudao.module.sanitation.gis.model.TrackPointCandidate;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HexFormat;

import static cn.iocoder.yudao.module.sanitation.gis.model.TrackPointCandidate.Rejection.UNRESOLVED_HISTORY;

@Service
@RequiredArgsConstructor
public class TrackPersistenceService {
    enum Result { COMMITTED, REFUSE }
    private final TrackVehicleApi vehicles;
    private final TrackInboxMapper inbox;
    private final TrackPointMapper points;
    private final VehicleLatestPositionMapper positions;

    @Transactional(isolation=Isolation.READ_COMMITTED,rollbackFor=Exception.class)
    public Result apply(TrackOriginal original,int kind,TrackPointCandidate candidate) {
        var previous=findInbox(original);
        if (previous!=null) return sameCommit(previous,original,kind);
        var captured=utc(candidate.capturedAt());
        var row=inboxRow(original,kind,captured);
        if (candidate.rejection()!=null) return refusePoint(row,candidate.rejection());
        var resolved=vehicles.resolve(original.tenantId(),original.projectId(),original.vehicleId(),
                original.issuer(),original.deviceUid(),original.terminalId(),original.sourceGrantId(),captured);
        if (resolved.isEmpty()) return refusePoint(row,UNRESOLVED_HISTORY);
        var point=point(original,kind,candidate,resolved.orElseThrow(),captured);
        requireOne(points.insert(point));
        var key=new VehicleLatestPositionDO();
        key.setTenantId(point.getTenantId());
        key.setProjectId(point.getProjectId());
        key.setVehicleId(point.getVehicleId());
        key.setVehicleHistoryId(point.getVehicleHistoryId());
        key.setSourceKind(kind);
        key.setPointId(point.getId());
        positions.createOrKeep(key);
        var locked=positions.lock(key);
        if (locked==null) throw new IllegalStateException("Missing TRACK pointer during projection");
        var current=points.selectById(locked.getPointId());
        if (current==null) throw new IllegalStateException("Missing valid POINT for TRACK pointer");
        if (TrackPointRules.POSITION_ORDER.compare(point,current)>0) requireOne(positions.move(locked,point.getId()));
        row.setOutcome(1);
        requireOne(inbox.insert(row));
        return Result.COMMITTED;
    }

    @Transactional(readOnly=true,isolation=Isolation.READ_COMMITTED)
    public Result committedAfterRace(TrackOriginal original,int kind) {
        var row=findInbox(original);
        if (row==null) throw new IllegalStateException("Duplicate TRACK key without committed inbox");
        return sameCommit(row,original,kind);
    }

    private TrackInboxDO findInbox(TrackOriginal original) {
        return inbox.selectOne(Wrappers.<TrackInboxDO>lambdaQuery()
                .eq(TrackInboxDO::getTenantId,original.tenantId()).eq(TrackInboxDO::getSourceEventId,original.eventId()));
    }

    private Result sameCommit(TrackInboxDO row,TrackOriginal original,int kind) {
        if (row.getProjectId()!=original.projectId() || row.getVehicleId()!=original.vehicleId()
                || row.getSourceKind()!=kind || !Arrays.equals(row.getSourceSha256(),hash(original))) {
            return Result.REFUSE;
        }
        var point=points.selectOne(Wrappers.<TrackPointDO>lambdaQuery()
                .eq(TrackPointDO::getTenantId,original.tenantId()).eq(TrackPointDO::getSourceEventId,original.eventId()));
        if (row.getOutcome()==2) return point==null ? Result.COMMITTED : Result.REFUSE;
        return row.getOutcome()==1 && point!=null && point.getProjectId()==original.projectId()
                && point.getVehicleId()==original.vehicleId() && point.getSourceKind()==kind
                && Arrays.equals(point.getSourceSha256(),row.getSourceSha256()) ? Result.COMMITTED : Result.REFUSE;
    }

    private Result refusePoint(TrackInboxDO row,TrackPointCandidate.Rejection reason) {
        row.setOutcome(2);
        row.setReasonCode(reason.name());
        requireOne(inbox.insert(row));
        return Result.COMMITTED;
    }

    private static TrackInboxDO inboxRow(TrackOriginal o,int kind,LocalDateTime captured) {
        var row=new TrackInboxDO();
        row.setTenantId(o.tenantId()); row.setProjectId(o.projectId()); row.setVehicleId(o.vehicleId());
        row.setSourceEventId(o.eventId()); row.setSourceKind(kind);
        row.setSourceSha256(hash(o)); row.setReceivedAt(utc(o.receivedAt())); row.setCapturedAt(captured);
        return row;
    }

    private static TrackPointDO point(TrackOriginal o,int kind,TrackPointCandidate c,Installation h,LocalDateTime captured) {
        var row=new TrackPointDO();
        row.setTenantId(o.tenantId()); row.setProjectId(o.projectId()); row.setVehicleId(o.vehicleId());
        row.setSourceEventId(o.eventId()); row.setSourceKind(kind); row.setSourceSha256(hash(o));
        row.setTerminalId(o.terminalId()); row.setSourceGrantId(o.sourceGrantId());
        row.setVehicleHistoryId(h.historyId()); row.setDeviceId(h.deviceId()); row.setInstallationId(h.installationId());
        row.setPlateNumberSnapshot(h.plate()); row.setWasteTypeSnapshot(h.waste());
        row.setReceivedAt(utc(o.receivedAt())); row.setCapturedAt(captured);
        row.setLongitude(c.longitude()); row.setLatitude(c.latitude()); row.setCoordinateSystem(0);
        row.setSpeedKmh(c.speed()); row.setHeadingDeg(c.heading()); row.setAccuracyM(c.accuracy());
        return row;
    }

    private static LocalDateTime utc(java.time.Instant time) {
        return time==null ? null : LocalDateTime.ofInstant(time,ZoneOffset.UTC);
    }

    private static byte[] hash(TrackOriginal o) { return HexFormat.of().parseHex(o.sha256()); }

    private static void requireOne(int rows) {
        if (rows!=1) throw new IllegalStateException("TRACK projection write did not affect one row");
    }
}
