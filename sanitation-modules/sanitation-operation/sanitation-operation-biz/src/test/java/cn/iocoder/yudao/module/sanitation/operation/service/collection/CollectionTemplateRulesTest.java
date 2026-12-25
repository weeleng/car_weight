package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionTemplateRules.*;
import static org.junit.jupiter.api.Assertions.*;

class CollectionTemplateRulesTest {

    @Test
    void validatesEveryWeekdayBitAndInclusiveValidityDates() {
        LocalDate monday = LocalDate.of(2026, 12, 21);
        for (int day = 0; day < 7; day++) {
            assertTrue(weekdayEnabled(monday.plusDays(day), 1 << day));
            assertFalse(weekdayEnabled(monday.plusDays(day), 127 ^ (1 << day)));
        }
        assertEquals(1, weekMask(1));
        assertEquals(127, weekMask(127));
        assertBadRequest(() -> weekMask(0));
        assertBadRequest(() -> weekMask(128));
        LocalDate from = date("2026-12-01", "生效日期");
        LocalDate to = optionalDate("2026-12-31");
        assertFalse(from.isAfter(to));
        assertEquals(LocalDate.of(9999, 12, 31), date("9999-12-31", "日期"));
        assertBadRequest(() -> date("2026-02-29", "日期"));
        assertBadRequest(() -> date("0999-12-31", "日期"));
    }

    @Test
    void validatesShanghaiWindowsAtMidnightAndTwentyFourHourBoundary() {
        LocalDate date = LocalDate.of(2026, 12, 25);
        Window overnight = window(date, 23 * 60 + 30, 90, 1);
        assertEquals(LocalDateTime.of(2026, 12, 25, 15, 30), overnight.plannedStart());
        assertEquals(LocalDateTime.of(2026, 12, 25, 17, 30), overnight.plannedEnd());
        assertEquals(java.time.Duration.ofHours(2), java.time.Duration.between(
                overnight.plannedStart(), overnight.plannedEnd()));

        Window midnight = window(date, 23 * 60 + 30, 0, 1);
        assertEquals(LocalDateTime.of(2026, 12, 25, 15, 30), midnight.plannedStart());
        assertEquals(LocalDateTime.of(2026, 12, 25, 16, 0), midnight.plannedEnd());

        Window fullDay = window(date, 0, 0, 1);
        assertEquals(java.time.Duration.ofHours(24), java.time.Duration.between(
                fullDay.plannedStart(), fullDay.plannedEnd()));

        assertBadRequest(() -> window(date, 0, 0, 0));
        assertBadRequest(() -> window(date, 0, 23 * 60 + 59, 1));
        assertBadRequest(() -> time("24:00", "00:00", 1));
        assertBadRequest(() -> window(LocalDate.of(9999, 12, 31), 0, 0, 1));
        assertBadRequest(() -> time("12:00", "12:00", 0));
        TimeSpec fullDayTime = time("12:00", "12:00", 1);
        assertEquals(1, fullDayTime.endDayOffset());
        assertBadRequest(() -> time("00:00", "23:59", 1));
        assertEquals(90, time("23:30", "01:30", 1).endMinute());
    }

    @Test
    void workDateUsesUtcDatabaseTimeConvertedToShanghaiDay() {
        LocalDateTime utc = LocalDateTime.of(2026, 12, 25, 15, 59);
        assertEquals(LocalDate.of(2026, 12, 25), businessDay(utc));
        assertEquals(LocalDate.of(2026, 12, 26), businessDay(utc.plusMinutes(2)));
        requireNotPast(LocalDate.of(2026, 12, 25), utc);
        assertBadRequest(() -> requireNotPast(LocalDate.of(2026, 12, 24), utc));
        assertTrue(LocalDateTime.of(2026, 12, 25, 15, 30).atOffset(ZoneOffset.UTC).isBefore(
                LocalDateTime.of(2026, 12, 25, 16, 0).atOffset(ZoneOffset.UTC)));
    }

    @Test
    void normalizesOrderedPointsAndRejectsUnsafelyMixedTargets() {
        List<NormalizedPoint> points = normalizePoints(List.of(
                new PointSpec(101L, 201L, 2),
                new PointSpec(102L, null, 1),
                new PointSpec(101L, 202L, 3)));
        assertEquals(List.of(1, 2, 3), points.stream().map(NormalizedPoint::sequenceNo).toList());
        assertEquals("P:102", points.get(0).pointKey());
        assertEquals("S:201", points.get(1).pointKey());

        assertBadRequest(() -> normalizePoints(List.of()));
        assertBadRequest(() -> normalizePoints(java.util.stream.IntStream.rangeClosed(1, 101)
                .mapToObj(i -> new PointSpec(100L + i, null, i)).toList()));
        assertBadRequest(() -> normalizePoints(List.of(
                new PointSpec(101L, null, 1), new PointSpec(102L, null, 3))));
        assertBadRequest(() -> normalizePoints(List.of(
                new PointSpec(101L, null, 1), new PointSpec(102L, null, 1))));
        assertBadRequest(() -> normalizePoints(List.of(
                new PointSpec(101L, null, 1), new PointSpec(101L, 201L, 2))));
        assertBadRequest(() -> normalizePoints(List.of(
                new PointSpec(101L, 201L, 1), new PointSpec(101L, 201L, 2))));
        assertEquals(2, normalizePoints(List.of(
                new PointSpec(101L, 201L, 1), new PointSpec(101L, 202L, 2))).size());
    }

    @Test
    void normalizesAndSortsDistinctGenerationSelections() {
        List<NormalizedSelection> selections = normalizeSelections(List.of(
                new SelectionSpec("22", "2202", "3202"),
                new SelectionSpec("21", "2102", "3102")));
        assertEquals(List.of(21L, 22L), selections.stream().map(NormalizedSelection::scheduleId).toList());
        assertBadRequest(() -> normalizeSelections(List.of()));
        assertBadRequest(() -> normalizeSelections(List.of(
                new SelectionSpec("21", "2102", "3102"), new SelectionSpec("21", "2103", "3103"))));
        assertBadRequest(() -> normalizeSelections(java.util.stream.IntStream.rangeClosed(1, 101)
                .mapToObj(i -> new SelectionSpec(Integer.toString(i), Integer.toString(1000 + i),
                        Integer.toString(2000 + i))).toList()));
        assertBadRequest(() -> normalizeSelections(List.of(
                new SelectionSpec("0", "2102", "3102"))));
    }

    @Test
    void paginationAndTextBoundsAreStrict() {
        assertEquals(new PageSpec(1, 20, 0), CollectionTemplateRules.page(null, null, 100));
        assertEquals(new PageSpec(3, 50, 100), CollectionTemplateRules.page(3, 50, 50));
        assertBadRequest(() -> CollectionTemplateRules.page(0, 20, 100));
        assertBadRequest(() -> CollectionTemplateRules.page(1, 51, 50));
        assertBadRequest(() -> CollectionTemplateRules.page(100001, 1, 100));
        assertEquals("线路", requiredText("  线路  ", 128));
        assertNull(optionalText("  ", 512));
        assertBadRequest(() -> requiredText("   ", 128));
        assertBadRequest(() -> requiredText("x".repeat(129), 128));
        assertBadRequest(() -> optionalText("a\n", 512));
        assertEquals("OTHER", wasteType(" OTHER "));
        assertBadRequest(() -> wasteType("UNKNOWN"));
    }

    private static void assertBadRequest(Runnable operation) {
        ServiceException failure = assertThrows(ServiceException.class, operation::run);
        assertEquals(400, failure.getCode());
    }
}
