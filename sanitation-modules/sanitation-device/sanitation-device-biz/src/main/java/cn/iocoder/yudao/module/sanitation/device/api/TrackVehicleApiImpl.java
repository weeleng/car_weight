package cn.iocoder.yudao.module.sanitation.device.api;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.track.TrackVehicleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.TransactionDefinition;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class TrackVehicleApiImpl implements TrackVehicleApi {
    private static final String GEOFENCE_QUERY = "sanitation:geofence:query";
    private static final String GEOFENCE_VERIFY = "sanitation:geofence:verify";
    private static final String TRACK_QUERY = "sanitation:track:query";
    private static final int HISTORY_WINDOW_LIMIT = 129;

    private final TrackVehicleMapper mapper;
    private final ProjectAccessApi access;
    private final SecurityFrameworkService security;

    @Override
    public Optional<Installation> resolve(long tenant, long project, long vehicle, String issuer, String deviceUid,
                                          long terminal, long grant, LocalDateTime capturedAt) {
        requireTenant(tenant);
        var rows=mapper.resolve(tenant,project,vehicle,issuer.getBytes(StandardCharsets.US_ASCII),
                deviceUid.getBytes(StandardCharsets.US_ASCII),terminal,grant,capturedAt);
        if (rows.size()>1) throw new IllegalStateException("Ambiguous historical TRACK installation or vehicle");
        return rows.stream().findFirst();
    }

    @Override
    public Page current(long tenant,long project,LocalDateTime now,int limit,long offset) {
        requireTenant(tenant);
        access.requireProject(project);
        if (limit<1 || limit>100 || offset<0) throw new IllegalArgumentException("Invalid vehicle page");
        return new Page(mapper.countCurrent(tenant,project,now),mapper.current(tenant,project,now,limit,offset));
    }

    @Override
    public Page currentKitchen(long tenant, long project, LocalDateTime now, int limit, long offset) {
        requireTenant(tenant);
        access.requireProject(project);
        if (limit < 1 || limit > 100 || offset < 0) throw new IllegalArgumentException("Invalid vehicle page");
        return new Page(mapper.countCurrentKitchen(tenant, project, now),
                mapper.currentKitchen(tenant, project, now, limit, offset));
    }

    @Override
    public boolean hasHistory(long tenant,long project,long vehicle,LocalDateTime from,LocalDateTime to) {
        requireTenant(tenant);
        access.requireProject(project);
        return mapper.hasHistory(tenant,project,vehicle,from,to);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY, readOnly = true,
            isolation = Isolation.REPEATABLE_READ)
    public List<HistoryWindow> historyWindows(long tenant, long project, long vehicle,
                                              LocalDateTime from, LocalDateTime to) {
        requireReadOnlyRepeatableRead();
        requireTenant(tenant);
        access.requireProject(project);
        if (!security.hasPermission(GEOFENCE_QUERY) || !security.hasPermission(GEOFENCE_VERIFY)
                || !security.hasPermission(TRACK_QUERY)) {
            throw exception(FORBIDDEN);
        }
        if (project <= 0 || vehicle <= 0 || from == null || to == null || !from.isBefore(to)) {
            throw new IllegalArgumentException("Invalid history window request");
        }
        List<HistoryWindow> rows = mapper.historyWindows(
                tenant, project, vehicle, from, to, HISTORY_WINDOW_LIMIT);
        if (rows.isEmpty()) throw exception(FORBIDDEN);
        return List.copyOf(rows);
    }

    @Override
    public Optional<Vehicle> currentById(long tenant, long project, long vehicle, LocalDateTime at) {
        requireTenant(tenant);
        access.requireProject(project);
        if (vehicle <= 0 || at == null) throw new IllegalArgumentException("Invalid current vehicle request");
        List<Vehicle> rows = mapper.currentById(tenant, project, at, vehicle);
        if (rows.size() > 1) throw new IllegalStateException("Ambiguous current vehicle history");
        return rows.stream().findFirst();
    }

    private static void requireTenant(long tenant) {
        if (TenantContextHolder.isIgnore() || !Objects.equals(TenantContextHolder.getTenantId(),tenant)) {
            throw exception(FORBIDDEN);
        }
    }

    private static void requireReadOnlyRepeatableRead() {
        Integer isolation = TransactionSynchronizationManager.getCurrentTransactionIsolationLevel();
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !TransactionSynchronizationManager.isCurrentTransactionReadOnly()
                || !Integer.valueOf(TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(isolation)) {
            throw new IllegalStateException("G27 requires a read-only REPEATABLE_READ transaction");
        }
    }
}
