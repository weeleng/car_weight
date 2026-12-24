package cn.iocoder.yudao.module.sanitation.analysis.service;

import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.billing.api.AnalysisBillingApi;
import cn.iocoder.yudao.module.sanitation.operation.api.AnalysisOperationApi;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

/** Centralized permission mapping for the four independent analysis sections. */
public final class AnalysisPermissions {
    public enum Section {
        WEIGHING, TASK, DELIVERY, BILLING
    }

    public static final String QUERY = "sanitation:analysis:query";
    public static final String EXPORT = "sanitation:analysis:export";

    private AnalysisPermissions() {}

    public static List<String> queryPermissions(Section section) {
        return switch (section) {
            case WEIGHING -> List.of(AnalysisOperationApi.WEIGHING_QUERY);
            case TASK -> List.of(AnalysisOperationApi.TASK_QUERY);
            case DELIVERY -> List.of(AnalysisOperationApi.DELIVERY_QUERY,
                    AnalysisOperationApi.WEIGHING_QUERY, AnalysisOperationApi.WEIGHING_REVIEW_QUERY);
            case BILLING -> List.of(AnalysisBillingApi.BILLING_QUERY);
        };
    }

    public static List<String> exportPermissions(Section section) {
        return switch (section) {
            case WEIGHING -> List.of(AnalysisOperationApi.WEIGHING_EXPORT);
            case TASK -> List.of(AnalysisOperationApi.TASK_EXPORT);
            case DELIVERY -> List.of(AnalysisOperationApi.DELIVERY_EXPORT);
            case BILLING -> List.of(AnalysisBillingApi.BILLING_EXPORT);
        };
    }

    public static List<String> required(boolean export, List<Section> sections) {
        Set<String> permissions = new LinkedHashSet<>();
        permissions.add(QUERY);
        if (export) permissions.add(EXPORT);
        for (Section section : sections) {
            permissions.addAll(queryPermissions(section));
            if (export) permissions.addAll(exportPermissions(section));
        }
        return List.copyOf(permissions);
    }

    public static void require(SecurityFrameworkService security, boolean export, List<Section> sections) {
        List<String> missing = new ArrayList<>();
        for (String permission : required(export, sections)) {
            if (security == null || !security.hasPermission(permission)) missing.add(permission);
        }
        if (!missing.isEmpty()) throw exception(FORBIDDEN);
    }
}
