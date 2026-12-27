package cn.iocoder.yudao.module.sanitation.device.api;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.track.TrackVehicleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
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
    private final TrackVehicleMapper mapper;
    private final ProjectAccessApi access;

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
}
