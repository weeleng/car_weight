package cn.iocoder.yudao.module.sanitation.event.service.exceptioncase;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

public final class OperationExceptionPermissions {
    public static final String QUERY = "sanitation:exception:query";
    public static final String CREATE = "sanitation:exception:create";
    public static final String HANDLE = "sanitation:exception:handle";
    public static final String CLOSE = "sanitation:exception:close";

    private static final String WEIGHING_QUERY = "sanitation:weighing:query";
    private static final String WEIGHING_REVIEW_QUERY = "sanitation:weighing-review:query";
    private static final String COLLECTION_QUERY = "sanitation:collection:query";
    private static final String DELIVERY_QUERY = "sanitation:delivery:query";

    private OperationExceptionPermissions() {}

    public static void requireQuery(SecurityFrameworkService security) {
        if (!has(security, QUERY)) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
    }

    public static void requireCreate(SecurityFrameworkService security) {
        requireQuery(security);
        if (!has(security, CREATE)) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
    }

    public static void requireAction(SecurityFrameworkService security, OperationExceptionRules.Action action) {
        requireQuery(security);
        if (action == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        String permission = switch (action) {
            case START, NOTE, RESOLVE, RESUME -> HANDLE;
            case CLOSE, DISMISS -> CLOSE;
        };
        if (!has(security, permission)) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
    }

    public static void requireSourceQuery(SecurityFrameworkService security, String sourceType) {
        boolean allowed = switch (sourceType == null ? "" : sourceType) {
            case "MANUAL" -> true;
            case "TASK", "TASK_POINT" -> has(security, COLLECTION_QUERY);
            case "WEIGHING" -> has(security, WEIGHING_QUERY) && has(security, WEIGHING_REVIEW_QUERY);
            case "DELIVERY" -> has(security, DELIVERY_QUERY) && has(security, WEIGHING_QUERY)
                    && has(security, WEIGHING_REVIEW_QUERY);
            default -> throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        };
        if (!allowed) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
    }

    private static boolean has(SecurityFrameworkService security, String permission) {
        return security != null && security.hasPermission(permission);
    }
}
