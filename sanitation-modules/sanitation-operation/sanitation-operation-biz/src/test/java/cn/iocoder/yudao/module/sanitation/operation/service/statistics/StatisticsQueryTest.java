package cn.iocoder.yudao.module.sanitation.operation.service.statistics;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class StatisticsQueryTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-08-03T16:00:00Z"), ZoneOffset.UTC);

    @Test
    void bucketsAreAlignedToShanghaiMidnightAndMonday() {
        var query = query("2026-08-02T15:59:59.999Z", "2026-08-03T16:00:00Z", StatisticsQuery.Granularity.DAY, 1, 100);
        var filter = query.filter(1301, Set.of(13201L), query.window(CLOCK), true, null);
        assertEquals(List.of("2026-08-02", "2026-08-03"), filter.buckets().stream().map(StatisticsQuery.Bucket::label).toList());
        assertEquals(LocalDateTime.parse("2026-08-02T16:00:00"), filter.buckets().get(1).fromUtc());

        var weekly = query("2026-08-03T01:00:00Z", "2026-08-10T00:00:00Z", StatisticsQuery.Granularity.WEEK, 1, 100);
        assertEquals(List.of("2026-08-03", "2026-08-10"), weekly.buckets(weekly.window(CLOCK)).stream().map(StatisticsQuery.Bucket::label).toList());

        var monthly = query("2026-08-31T15:59:00Z", "2026-08-31T16:00:01Z", StatisticsQuery.Granularity.MONTH, 1, 100);
        assertEquals(List.of("2026-08-01", "2026-09-01"), monthly.buckets(monthly.window(CLOCK)).stream().map(StatisticsQuery.Bucket::label).toList());
    }

    @Test
    void rejectsInvalidWindowsSizesAndNoncanonicalIds() {
        var over = query("2025-06-01T00:00:00Z", "2026-08-31T00:00:00Z", null, 1, 100);
        assertThrows(ServiceException.class, () -> over.window(CLOCK));
        var wrong = query("2026-08-02T16:00:00+08:00", null, null, 1, 100);
        assertThrows(ServiceException.class, () -> wrong.window(CLOCK));
        var paging = query(null, null, null, 1, 101);
        assertThrows(ServiceException.class, () -> paging.filter(1301, Set.of(1L), paging.window(CLOCK), false, null));
        assertThrows(ServiceException.class, () -> StatisticsQuery.id("9223372036854775808"));
        assertThrows(ServiceException.class, () -> StatisticsQuery.id("00"));
        assertEquals(Long.MAX_VALUE, StatisticsQuery.id("9223372036854775807"));
    }

    private static StatisticsQuery query(String from, String to, StatisticsQuery.Granularity time, int page, int size) {
        return new StatisticsQuery(null, from, to, null, null, null, null, time, page, size, false);
    }
}
