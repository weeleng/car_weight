package cn.iocoder.yudao.module.sanitation.base.service.location;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class SpatialLocationPermissions {
    public static final String QUERY = "sanitation:spatial:query";
    public static final String MANAGE = "sanitation:spatial:manage";
    public static final String PRODUCER_QUERY = "sanitation:producer:query";
    public static final String PRODUCER_UPDATE = "sanitation:producer:update";
    public static final String SERVICE_POINT_QUERY = "sanitation:service-point:query";
    public static final String SERVICE_POINT_UPDATE = "sanitation:service-point:update";

    private final ProjectAccessApi access;
    private final SecurityFrameworkService security;

    public long actor() {
        Long actor = SecurityFrameworkUtils.getLoginUserId();
        if (actor == null || actor <= 0) throw exception(FORBIDDEN);
        return actor;
    }

    public long requireRead(long project, SpatialLocationRules.ObjectType type) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        require(QUERY);
        requireTypeRead(type);
        return tenant;
    }

    public long requireResolve(long project, Set<SpatialLocationRules.ObjectType> types) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        require(QUERY);
        if (types.contains(SpatialLocationRules.ObjectType.PRODUCER)
                || types.contains(SpatialLocationRules.ObjectType.SERVICE_POINT)) require(PRODUCER_QUERY);
        if (types.contains(SpatialLocationRules.ObjectType.SERVICE_POINT)) require(SERVICE_POINT_QUERY);
        return tenant;
    }

    public long requireWriteBeforeLock(long project, SpatialLocationRules.ObjectType type) {
        long tenant = access.requireTenant();
        actor();
        access.requireProject(project);
        require(QUERY, MANAGE);
        requireTypeRead(type);
        requireTypeUpdate(type);
        return tenant;
    }

    public long requireWriteAfterLock(long project, SpatialLocationRules.ObjectType type) {
        long tenant = access.requireTenant();
        actor();
        access.requireProject(project);
        access.requireAdministrator(project);
        require(QUERY, MANAGE);
        requireTypeRead(type);
        requireTypeUpdate(type);
        return tenant;
    }

    private void requireTypeRead(SpatialLocationRules.ObjectType type) {
        if (type == SpatialLocationRules.ObjectType.PRODUCER) {
            require(PRODUCER_QUERY);
        } else if (type == SpatialLocationRules.ObjectType.SERVICE_POINT) {
            require(PRODUCER_QUERY, SERVICE_POINT_QUERY);
        } else {
            throw exception(FORBIDDEN);
        }
    }

    private void requireTypeUpdate(SpatialLocationRules.ObjectType type) {
        if (type == SpatialLocationRules.ObjectType.PRODUCER) {
            require(PRODUCER_UPDATE);
        } else if (type == SpatialLocationRules.ObjectType.SERVICE_POINT) {
            require(SERVICE_POINT_UPDATE);
        } else {
            throw exception(FORBIDDEN);
        }
    }

    private void require(String... permissions) {
        for (String permission : permissions) {
            if (!security.hasPermission(permission)) throw exception(FORBIDDEN);
        }
    }
}
