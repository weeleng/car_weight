package cn.iocoder.yudao.module.sanitation.analysis.service;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.sanitation.analysis.service.AnalysisPermissions.Section;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnalysisRulesTest {

    @Test
    void shanghaiMonthWindowUsesHalfOpenUtcBoundariesAndCurrentCutoff() {
        Instant now = Instant.parse("2026-12-24T09:00:00.123Z");
        var plan = AnalysisRules.plan("13201", "2026-12", List.of("WEIGHING", "TASK"), now);
        assertEquals(Instant.parse("2026-11-30T16:00:00Z"), plan.window().from());
        assertEquals(Instant.parse("2026-12-31T16:00:00Z"), plan.window().to());
        assertEquals(now, plan.window().cutoff());
        assertEquals(now, plan.window().queriedAt());
        assertEquals("Asia/Shanghai", AnalysisRules.TIMEZONE);

        var past = AnalysisRules.plan("13201", "2026-11", List.of("BILLING"), now);
        assertEquals(Instant.parse("2026-11-30T16:00:00Z"), past.window().cutoff());
        var start = AnalysisRules.plan("13201", "2026-12", List.of("WEIGHING"),
                Instant.parse("2026-11-30T16:00:00Z"));
        assertEquals(start.window().from(), start.window().cutoff());
    }

    @Test
    void rejectsFutureAndIllegalMonthAndProject() {
        Instant now = Instant.parse("2026-12-24T09:00:00Z");
        assertThrows(ServiceException.class, () -> AnalysisRules.month("2027-01", now));
        assertThrows(ServiceException.class, () -> AnalysisRules.month("2026-13", now));
        assertThrows(ServiceException.class, () -> AnalysisRules.month("2026-1", now));
        for (String invalid : List.of("0", "01", "-1", "abc", "9223372036854775808")) {
            assertThrows(ServiceException.class, () -> AnalysisRules.projectId(invalid), invalid);
        }
        assertEquals(1L, AnalysisRules.projectId("1"));
        assertEquals(Long.MAX_VALUE, AnalysisRules.projectId(Long.toString(Long.MAX_VALUE)));
    }

    @Test
    void sectionsMustBeNonEmptyKnownAndUnique() {
        assertEquals(List.of(Section.TASK, Section.WEIGHING),
                AnalysisRules.sections(List.of("TASK", "WEIGHING")));
        for (List<String> invalid : List.of(List.<String>of(), List.of(""), List.of("UNKNOWN"),
                List.of("WEIGHING", "WEIGHING"), java.util.Arrays.asList((String) null))) {
            assertThrows(ServiceException.class, () -> AnalysisRules.sections(invalid));
        }
    }

    @Test
    void percentagesAreTwoDecimalHalfUpAndNullForZeroDenominator() {
        assertEquals("66.67", AnalysisRules.percent(2, 3));
        assertEquals("33.33", AnalysisRules.percent(1, 3));
        assertEquals("50.00", AnalysisRules.percent(1, 2));
        assertNull(AnalysisRules.percent(0, 0));
    }

    @Test
    void exactWeightsMoneyAndFormulaSafetyKeepIntent() {
        assertEquals("0.000", AnalysisRules.weight(BigDecimal.ZERO));
        assertEquals("60.000", AnalysisRules.weight(new BigDecimal("60")));
        assertNull(AnalysisRules.weight(null));
        assertEquals("0.00", AnalysisRules.money(BigDecimal.ZERO));
        assertEquals("-12.30", AnalysisRules.money(new BigDecimal("-12.30")));
        assertEquals("'=1+1", AnalysisRules.safeText("=1+1"));
        assertEquals("'  +SUM(A1)", AnalysisRules.safeText("  +SUM(A1)"));
        assertEquals("'@cmd", AnalysisRules.safeText("@cmd"));
        assertEquals("'-1", AnalysisRules.safeText("-1"));
        assertEquals("'\t=1", AnalysisRules.safeText("\t=1"));
        assertEquals("'a\rb", AnalysisRules.safeText("a\rb"));
        assertEquals("正常设施", AnalysisRules.safeText("正常设施"));
        assertNull(AnalysisRules.safeText(null));
    }

    @Test
    void sectionPermissionMapMatchesApprovedBoundaries() {
        assertEquals(List.of("sanitation:analysis:query", "sanitation:weighing:query"),
                AnalysisPermissions.required(false, List.of(Section.WEIGHING)));
        assertEquals(List.of("sanitation:analysis:query", "sanitation:collection:query"),
                AnalysisPermissions.required(false, List.of(Section.TASK)));
        assertEquals(List.of("sanitation:analysis:query", "sanitation:delivery:query",
                        "sanitation:weighing:query", "sanitation:weighing-review:query"),
                AnalysisPermissions.required(false, List.of(Section.DELIVERY)));
        assertEquals(List.of("sanitation:analysis:query", "sanitation:billing:query"),
                AnalysisPermissions.required(false, List.of(Section.BILLING)));
        assertEquals(java.util.Set.of("sanitation:analysis:query", "sanitation:analysis:export",
                        "sanitation:weighing:query", "sanitation:statistics:export",
                        "sanitation:collection:query", "sanitation:delivery:query",
                        "sanitation:weighing-review:query", "sanitation:delivery:export",
                        "sanitation:billing:query", "sanitation:billing:export"),
                new java.util.HashSet<>(AnalysisPermissions.required(true, List.of(Section.values()))));
    }
}
