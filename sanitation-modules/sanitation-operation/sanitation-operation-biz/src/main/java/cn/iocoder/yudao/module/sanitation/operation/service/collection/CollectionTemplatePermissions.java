package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class CollectionTemplatePermissions {
    public static final String ROUTE_QUERY = "sanitation:collection:route-query";
    public static final String ROUTE_MANAGE = "sanitation:collection:route-manage";
    public static final String SCHEDULE_QUERY = "sanitation:collection:schedule-query";
    public static final String SCHEDULE_MANAGE = "sanitation:collection:schedule-manage";
    public static final String GENERATION_QUERY = "sanitation:collection:generation-query";
    public static final String GENERATE = "sanitation:collection:generate";
    public static final String PLAN = "sanitation:collection:plan";
    public static final String DISPATCH = "sanitation:collection:dispatch";
    public static final String QUERY = "sanitation:collection:query";

    private final ProjectAccessApi access;
    private final SecurityFrameworkService security;

    public long requireTenant() {
        return access.requireTenant();
    }

    public long actor() {
        Long actor = SecurityFrameworkUtils.getLoginUserId();
        if (actor == null || actor <= 0) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        return actor;
    }

    public long requireRouteRead(long project) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        require(ROUTE_QUERY);
        return tenant;
    }

    public void requireRouteWriteBeforeLock() {
        access.requireTenant();
        actor();
        require(ROUTE_QUERY, ROUTE_MANAGE);
    }

    public void requireRouteWriteAfterLock(long project) {
        access.requireProject(project);
        access.requireAdministrator(project);
        require(ROUTE_QUERY, ROUTE_MANAGE);
    }

    public long requireScheduleRead(long project) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        require(SCHEDULE_QUERY, ROUTE_QUERY);
        return tenant;
    }

    public void requireScheduleWriteBeforeLock() {
        access.requireTenant();
        actor();
        require(SCHEDULE_QUERY, ROUTE_QUERY, SCHEDULE_MANAGE);
    }

    public void requireScheduleWriteAfterLock(long project) {
        access.requireProject(project);
        access.requireAdministrator(project);
        require(SCHEDULE_QUERY, ROUTE_QUERY, SCHEDULE_MANAGE);
    }

    public long requireGenerationQuery(long project) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        require(GENERATION_QUERY, QUERY);
        return tenant;
    }

    public void requireGenerationPreviewBeforeLock() {
        access.requireTenant();
        actor();
        require(ROUTE_QUERY, SCHEDULE_QUERY, GENERATION_QUERY, GENERATE, PLAN, DISPATCH, QUERY);
    }

    public void requireGenerationPreviewAfterLock(long project) {
        access.requireProject(project);
        access.requireAdministrator(project);
        require(ROUTE_QUERY, SCHEDULE_QUERY, GENERATION_QUERY, GENERATE, PLAN, DISPATCH, QUERY);
    }

    private void require(String... permissions) {
        for (String permission : permissions) {
            if (!security.hasPermission(permission)) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        }
    }
}
