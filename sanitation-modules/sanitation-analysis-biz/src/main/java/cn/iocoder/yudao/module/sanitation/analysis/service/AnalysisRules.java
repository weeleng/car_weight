package cn.iocoder.yudao.module.sanitation.analysis.service;

import cn.iocoder.yudao.module.sanitation.analysis.service.AnalysisPermissions.Section;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

public final class AnalysisRules {
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    public static final String TIMEZONE = "Asia/Shanghai";
    public static final String WEIGHING_TIME_BASIS = "TRUSTED_OCCURRED_AT[from,cutoff)";
    public static final String WEIGHING_QUALITY_TIME_BASIS =
            "TRUSTED_OCCURRED_AT|UNTRUSTED_RECEIVED_AT[from,cutoff), not additive";
    public static final String TASK_TIME_BASIS = "WORK_DATE_FULL_MONTH";
    public static final String DELIVERY_BATCH_TIME_BASIS = "WORK_DATE_FULL_MONTH";
    public static final String DELIVERY_FACT_TIME_BASIS = "ACCEPTED_BUSINESS_TIME[from,cutoff)";
    public static final String BILLING_TIME_BASIS = "SERVICE_MONTH_FULL_MONTH";

    private static final String PROJECT_PATTERN = "[1-9][0-9]{0,18}";
    private static final String MONTH_PATTERN = "[1-9][0-9]{3}-(?:0[1-9]|1[0-2])";

    private AnalysisRules() {}

    public record Window(Instant from, Instant to, Instant cutoff, Instant queriedAt) {}

    public record Plan(long projectId, YearMonth month, Window window, List<Section> sections) {
        public Plan {
            sections = List.copyOf(sections);
        }
    }

    public static Plan plan(String projectId, String month, List<String> sections, Instant now) {
        if (now == null) throw invalidParamException("缺少查询时间");
        long parsedProject = projectId(projectId);
        YearMonth parsedMonth = month(month, now);
        List<Section> parsedSections = sections(sections);
        return new Plan(parsedProject, parsedMonth, window(parsedMonth, now), parsedSections);
    }

    public static long projectId(String value) {
        if (value == null || !value.matches(PROJECT_PATTERN)) throw invalidParamException("无效项目编号");
        try {
            long parsed = Long.parseLong(value);
            if (parsed <= 0) throw invalidParamException("无效项目编号");
            return parsed;
        } catch (NumberFormatException error) {
            throw invalidParamException("无效项目编号");
        }
    }

    public static YearMonth month(String value, Instant now) {
        if (value == null || !value.matches(MONTH_PATTERN)) throw invalidParamException("无效年月");
        YearMonth parsed;
        try {
            parsed = YearMonth.parse(value);
        } catch (java.time.DateTimeException error) {
            throw invalidParamException("无效年月");
        }
        if (now == null || parsed.isAfter(YearMonth.from(now.atZone(BUSINESS_ZONE)))) {
            throw invalidParamException("不支持未来年月");
        }
        return parsed;
    }

    public static List<Section> sections(List<String> values) {
        if (values == null || values.isEmpty()) throw invalidParamException("sections 不能为空");
        List<Section> result = new ArrayList<>(values.size());
        Set<Section> seen = new HashSet<>();
        for (String value : values) {
            if (value == null || value.isBlank()) throw invalidParamException("sections 含空值");
            Section section;
            try {
                section = Section.valueOf(value);
            } catch (IllegalArgumentException error) {
                throw invalidParamException("未知板块");
            }
            if (!seen.add(section)) throw invalidParamException("sections 不能重复");
            result.add(section);
        }
        return List.copyOf(result);
    }

    public static Window window(YearMonth month, Instant now) {
        if (month == null || now == null) throw invalidParamException("无效统计窗口");
        Instant queriedAt = now.truncatedTo(ChronoUnit.MILLIS);
        YearMonth current = YearMonth.from(queriedAt.atZone(BUSINESS_ZONE));
        if (month.isAfter(current)) throw invalidParamException("不支持未来年月");
        Instant from = month.atDay(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant to = month.plusMonths(1).atDay(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant cutoff = to.isBefore(queriedAt) ? to : queriedAt;
        if (cutoff.isBefore(from)) cutoff = from;
        return new Window(from, to, cutoff, queriedAt);
    }

    public static String iso(Instant value) {
        return value == null ? null : value.truncatedTo(ChronoUnit.MILLIS).toString();
    }

    public static String count(Long value) {
        if (value == null) throw new IllegalStateException("Missing count");
        return Long.toString(value);
    }

    public static String weight(BigDecimal value) {
        return value == null ? null : value.setScale(3, RoundingMode.UNNECESSARY).toPlainString();
    }

    public static String money(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }

    public static String percent(long numerator, long denominator) {
        if (denominator == 0) return null;
        if (numerator < 0 || denominator < 0) throw new IllegalArgumentException("Invalid rate");
        return BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP).toPlainString();
    }

    /** Prevent spreadsheet formula injection in untrusted text while preserving the original text after the quote. */
    public static String safeText(String value) {
        if (value == null) return null;
        String leading = value.stripLeading();
        boolean dangerous = (!leading.isEmpty() && "=+-@".indexOf(leading.charAt(0)) >= 0)
                || value.indexOf('\t') >= 0 || value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0;
        return dangerous ? "'" + value : value;
    }
}
