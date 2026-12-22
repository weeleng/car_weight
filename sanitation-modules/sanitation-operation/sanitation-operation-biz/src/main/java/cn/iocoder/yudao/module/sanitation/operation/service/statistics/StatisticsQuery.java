package cn.iocoder.yudao.module.sanitation.operation.service.statistics;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

public record StatisticsQuery(String projectId, String from, String to, String producerId, String servicePointId,
                              String vehicleId, Waste wasteType, Granularity granularity, Integer pageNo,
                              Integer pageSize, Boolean byServicePoint) {
    static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final int MAX_DAYS = 366;

    public enum Waste { OTHER, KITCHEN, RECYCLABLE, HAZARDOUS, UNKNOWN }
    public enum Granularity { DAY, WEEK, MONTH }
    public enum Grain { summary, detail }

    public record Window(Instant from, Instant to, Instant queriedAt) {}
    public record Bucket(String label, LocalDateTime fromUtc, LocalDateTime toUtc) {}
    public record Filter(long tenant, Set<Long> projects, Long producer, Long servicePoint, Long vehicle, Waste waste,
                         LocalDateTime fromUtc, LocalDateTime toUtc, int limit, long offset, List<Bucket> buckets, boolean byServicePoint) {}

    static Long id(String value) {
        if (value == null) return null;
        if (!value.matches("[1-9][0-9]{0,18}")) throw exception(BAD_REQUEST);
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw exception(BAD_REQUEST);
        }
    }

    Window window(Clock clock) {
        Instant now = clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
        Instant end = to == null ? now : timestamp(to);
        Instant start = from == null ? end.minus(Duration.ofDays(30)) : timestamp(from);
        if (!start.isBefore(end) || Duration.between(start, end).compareTo(Duration.ofDays(MAX_DAYS)) > 0)
            throw exception(BAD_REQUEST);
        return new Window(start, end, now);
    }

    private static Instant timestamp(String value) {
        if (!value.matches("[1-9][0-9]{3}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?Z"))
            throw exception(BAD_REQUEST);
        try {
            return Instant.parse(value);
        } catch (java.time.DateTimeException e) {
            throw exception(BAD_REQUEST);
        }
    }

    Filter filter(long tenant, Set<Long> projects, Window window, boolean trend, Integer exportLimit) {
        int limit = pageSize == null ? 20 : pageSize;
        int page = pageNo == null ? 1 : pageNo;
        if (page < 1 || limit < 1 || limit > 100) throw exception(BAD_REQUEST);
        return new Filter(tenant, projects, id(producerId), id(servicePointId), id(vehicleId), wasteType,
                utc(window.from()), utc(window.to()), exportLimit == null ? limit : exportLimit,
                exportLimit == null ? (page - 1L) * limit : 0L, trend ? buckets(window) : List.of(), Boolean.TRUE.equals(byServicePoint));
    }

    boolean enterpriseFilter() {
        return producerId != null || servicePointId != null;
    }

    List<Bucket> buckets(Window window) {
        var unit = granularity == null ? Granularity.DAY : granularity;
        LocalDate first = window.from().atZone(BUSINESS_ZONE).toLocalDate();
        LocalDate cursor = switch (unit) {
            case DAY -> first;
            case WEEK -> first.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
            case MONTH -> first.withDayOfMonth(1);
        };
        var buckets = new ArrayList<Bucket>();
        while (cursor.atStartOfDay(BUSINESS_ZONE).toInstant().isBefore(window.to())) {
            if (buckets.size() == MAX_DAYS) throw exception(BAD_REQUEST);
            LocalDate next = switch (unit) {
                case DAY -> cursor.plusDays(1);
                case WEEK -> cursor.plusWeeks(1);
                case MONTH -> cursor.plusMonths(1);
            };
            buckets.add(new Bucket(cursor.toString(), utc(cursor.atStartOfDay(BUSINESS_ZONE).toInstant()),
                    utc(next.atStartOfDay(BUSINESS_ZONE).toInstant())));
            cursor = next;
        }
        return List.copyOf(buckets);
    }

    private static LocalDateTime utc(Instant value) {
        return LocalDateTime.ofInstant(value, ZoneOffset.UTC);
    }
}
