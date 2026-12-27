package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class GeofencePermissions {
    public static final String QUERY = "sanitation:geofence:query";
    public static final String MANAGE = "sanitation:geofence:manage";
    public static final String VERIFY = "sanitation:geofence:verify";
    public static final String TRACK_QUERY = "sanitation:track:query";
    public static final String SPATIAL_QUERY = "sanitation:spatial:query";
    public static final String PRODUCER_QUERY = "sanitation:producer:query";
    public static final String SERVICE_POINT_QUERY = "sanitation:service-point:query";

    private final ProjectAccessApi access;
    private final SecurityFrameworkService security;

    public long actor() {
        Long actor = SecurityFrameworkUtils.getLoginUserId();
        if (actor == null || actor <= 0) throw exception(FORBIDDEN);
        return actor;
    }

    public long requireQuery(long project) {
        long tenant = access.requireTenant();
        actor();
        access.requireProject(project);
        require(QUERY);
        return tenant;
    }

    public long requireWriteBeforeLock(long project) {
        long tenant = access.requireTenant();
        actor();
        access.requireProject(project);
        require(QUERY, MANAGE);
        return tenant;
    }

    public long requireWriteAfterLock(long project) {
        long tenant = access.requireTenant();
        actor();
        access.requireProject(project);
        access.requireAdministrator(project);
        require(QUERY, MANAGE);
        return tenant;
    }

    public long requireVerifyTrack(long project) {
        long tenant = access.requireTenant();
        actor();
        access.requireProject(project);
        require(QUERY, VERIFY, TRACK_QUERY);
        return tenant;
    }

    public long requireVerifyLocation(long project, GeofenceRules.ObjectType type) {
        long tenant = access.requireTenant();
        actor();
        access.requireProject(project);
        require(QUERY, VERIFY, SPATIAL_QUERY, PRODUCER_QUERY);
        if (type == GeofenceRules.ObjectType.SERVICE_POINT) {
            require(SERVICE_POINT_QUERY);
        } else if (type != GeofenceRules.ObjectType.PRODUCER) {
            throw exception(FORBIDDEN);
        }
        return tenant;
    }

    private void require(String... permissions) {
        for (String permission : permissions) {
            if (!security.hasPermission(permission)) throw exception(FORBIDDEN);
        }
    }
}
