package cn.iocoder.yudao.module.sanitation.billing.service.settlement;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class BillingSettlementPermissions {
    public static final String QUERY = "sanitation:billing:query";
    public static final String CUSTOMER_QUERY = "sanitation:billing:customer-query";
    public static final String GRANT_QUERY = "sanitation:billing:grant-query";
    public static final String GRANT_MANAGE = "sanitation:billing:grant-manage";
    public static final String RECEIPT = "sanitation:billing:receipt";
    public static final String INVOICE = "sanitation:billing:invoice";
    public static final String CORRECT = "sanitation:billing:correct";

    private final ProjectAccessApi access;
    private final SecurityFrameworkService security;

    public long requireCustomer() {
        long tenant = access.requireTenant();
        requirePermission(CUSTOMER_QUERY);
        return tenant;
    }

    public long requireProjectQuery(long project) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        requirePermission(QUERY);
        return tenant;
    }

    public long requireSettlementWrite(long project, int action) {
        long tenant = access.requireTenant();
        access.requireAdministrator(project);
        requirePermission(QUERY);
        requirePermission(action == BillingSettlementRules.ACTION_MARK_PAID
                || action == BillingSettlementRules.ACTION_RESET_PAID ? RECEIPT : INVOICE);
        if (action == BillingSettlementRules.ACTION_RESET_PAID
                || action == BillingSettlementRules.ACTION_RESET_INVOICED) {
            requirePermission(CORRECT);
        }
        return tenant;
    }

    public long requireGrantRead(long project) {
        long tenant = access.requireTenant();
        access.requireAdministrator(project);
        requirePermission(GRANT_QUERY);
        return tenant;
    }

    public long requireGrantWrite(long project) {
        long tenant = access.requireTenant();
        access.requireAdministrator(project);
        requirePermission(GRANT_QUERY);
        requirePermission(GRANT_MANAGE);
        return tenant;
    }

    public long actor() {
        Long actor = SecurityFrameworkUtils.getLoginUserId();
        if (actor == null || actor <= 0) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        return actor;
    }

    private void requirePermission(String permission) {
        if (!security.hasPermission(permission)) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
    }
}
