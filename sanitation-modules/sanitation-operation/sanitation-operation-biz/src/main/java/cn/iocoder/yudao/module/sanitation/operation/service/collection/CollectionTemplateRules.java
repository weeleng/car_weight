package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

public final class CollectionTemplateRules {
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    public static final Set<String> WASTE_TYPES = Set.of("OTHER", "KITCHEN", "RECYCLABLE", "HAZARDOUS");
    public static final int MAX_POINTS = 100;
    public static final int MAX_TASKS = 100;
    public static final int MAX_TOTAL_POINTS = 1000;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_PREVIEW_PAGE_SIZE = 50;
    private static final Pattern ID = Pattern.compile("[1-9][0-9]{0,18}");
    private static final Pattern VERSION = Pattern.compile("[1-9][0-9]{0,8}");
    private static final Pattern UUID = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private static final Pattern DATE = Pattern.compile(
            "[0-9]{4}-(?:0[1-9]|1[0-2])-(?:0[1-9]|[12][0-9]|3[01])");
    private static final Pattern TIME = Pattern.compile("(?:[01][0-9]|2[0-3]):[0-5][0-9]");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private CollectionTemplateRules() {}

    public record PageSpec(int pageNo, int pageSize, long offset) {}
    public record PointSpec(Long producerId, Long servicePointId, Integer sequenceNo) {}
    public record NormalizedPoint(long producerId, Long servicePointId, int sequenceNo, String pointKey) {}
    public record SelectionSpec(String scheduleId, String scheduleVersionId, String routeVersionId) {}
    public record NormalizedSelection(long scheduleId, long scheduleVersionId, long routeVersionId) {}
    public record TimeSpec(int startMinute, int endMinute, int endDayOffset) {}
    public record Window(LocalDate workDate, LocalDateTime plannedStart, LocalDateTime plannedEnd) {}

    public static void check(boolean valid) {
        if (!valid) throw exception(BAD_REQUEST);
    }

    public static long id(String value, String field) {
        check(value != null);
        String text = value.strip();
        check(ID.matcher(text).matches());
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException error) {
            throw exception(BAD_REQUEST);
        }
    }

    public static Long optionalId(String value) {
        return value == null || value.isBlank() ? null : id(value, "编号");
    }

    public static String requestId(String value) {
        check(value != null);
        String text = value.strip();
        check(UUID.matcher(text).matches());
        return text;
    }

    public static int positiveVersion(Integer value, String field) {
        check(value != null && value > 0);
        return value;
    }

    public static int positiveVersion(String value, String field) {
        check(value != null);
        String text = value.strip();
        check(VERSION.matcher(text).matches());
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException error) {
            throw exception(BAD_REQUEST);
        }
    }

    public static PageSpec page(Integer pageNo, Integer pageSize, int maxSize) {
        int page = pageNo == null ? 1 : pageNo;
        int size = pageSize == null ? 20 : pageSize;
        check(page >= 1 && page <= 100000 && size >= 1 && size <= maxSize);
        try {
            return new PageSpec(page, size, Math.multiplyExact((long) page - 1L, (long) size));
        } catch (ArithmeticException error) {
            throw exception(BAD_REQUEST);
        }
    }

    public static Integer enabled(Integer value) {
        check(value == null || value == 0 || value == 1);
        return value;
    }

    public static String requiredText(String value, int max) {
        check(value != null && value.codePoints().noneMatch(Character::isISOControl));
        String text = value.strip();
        check(!text.isEmpty() && text.length() <= max);
        return text;
    }

    public static String optionalText(String value, int max) {
        if (value == null || value.isBlank()) return null;
        return requiredText(value, max);
    }

    public static String wasteType(String value) {
        String text = requiredText(value, 32);
        check(WASTE_TYPES.contains(text));
        return text;
    }

    public static int weekMask(Integer value) {
        check(value != null && value >= 1 && value <= 127);
        return value;
    }

    public static LocalDate date(String value, String field) {
        check(value != null);
        String text = value.strip();
        check(DATE.matcher(text).matches());
        try {
            LocalDate date = LocalDate.parse(text);
            check(date.getYear() >= 1000 && date.getYear() <= 9999);
            return date;
        } catch (DateTimeException error) {
            throw exception(BAD_REQUEST);
        }
    }

    public static LocalDate optionalDate(String value) {
        return value == null || value.isBlank() ? null : date(value, "日期");
    }

    public static TimeSpec time(String startValue, String endValue, Integer offsetValue) {
        check(startValue != null && endValue != null && offsetValue != null);
        String startText = startValue.strip();
        String endText = endValue.strip();
        check(TIME.matcher(startText).matches() && TIME.matcher(endText).matches()
                && (offsetValue == 0 || offsetValue == 1));
        int start = toMinute(startText);
        int end = toMinute(endText);
        int length = offsetValue * 1440 + end - start;
        check(length >= 1 && length <= 1440);
        return new TimeSpec(start, end, offsetValue);
    }

    public static Window window(LocalDate workDate, int startMinute, int endMinute, int endDayOffset) {
        check(workDate != null && startMinute >= 0 && startMinute <= 1439
                && endMinute >= 0 && endMinute <= 1439 && (endDayOffset == 0 || endDayOffset == 1));
        try {
            LocalDateTime localStart = workDate.atTime(startMinute / 60, startMinute % 60);
            LocalDateTime localEnd = workDate.plusDays(endDayOffset)
                    .atTime(endMinute / 60, endMinute % 60);
            check(localStart.getYear() >= 1000 && localStart.getYear() <= 9999
                    && localEnd.getYear() >= 1000 && localEnd.getYear() <= 9999);
            LocalDateTime start = localStart.atZone(BUSINESS_ZONE)
                    .withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
            LocalDateTime end = localEnd.atZone(BUSINESS_ZONE)
                    .withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
            check(start.getYear() >= 1000 && end.getYear() <= 9999
                    && start.isBefore(end)
                    && Duration.between(start, end).compareTo(Duration.ofDays(1)) <= 0);
            return new Window(workDate, start, end);
        } catch (DateTimeException | ArithmeticException error) {
            throw exception(BAD_REQUEST);
        }
    }

    public static LocalDate businessDay(LocalDateTime utc) {
        check(utc != null);
        return utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(BUSINESS_ZONE).toLocalDate();
    }

    public static void requireNotPast(LocalDate workDate, LocalDateTime nowUtc) {
        check(workDate != null && !workDate.isBefore(businessDay(nowUtc)));
    }

    public static boolean weekdayEnabled(LocalDate workDate, int weekMask) {
        DayOfWeek day = workDate.getDayOfWeek();
        return (weekMask & (1 << (day.getValue() - 1))) != 0;
    }

    public static String timeLabel(int minute) {
        return LocalDateTime.of(2000, 1, 1, minute / 60, minute % 60).format(TIME_FORMAT);
    }

    public static List<NormalizedPoint> normalizePoints(List<PointSpec> inputs) {
        check(inputs != null && !inputs.isEmpty() && inputs.size() <= MAX_POINTS);
        int size = inputs.size();
        Set<Integer> sequences = new HashSet<>();
        Set<String> keys = new HashSet<>();
        Map<Long, Boolean> producerWhole = new LinkedHashMap<>();
        List<NormalizedPoint> result = new ArrayList<>(size);
        for (PointSpec input : inputs) {
            check(input != null && input.producerId() != null && input.producerId() > 0
                    && (input.servicePointId() == null || input.servicePointId() > 0)
                    && input.sequenceNo() != null && input.sequenceNo() >= 1 && input.sequenceNo() <= size);
            check(sequences.add(input.sequenceNo()));
            boolean whole = input.servicePointId() == null;
            Boolean previous = producerWhole.putIfAbsent(input.producerId(), whole);
            check(previous == null || !previous && !whole);
            String key = pointKey(input.producerId(), input.servicePointId());
            check(keys.add(key));
            result.add(new NormalizedPoint(input.producerId(), input.servicePointId(), input.sequenceNo(), key));
        }
        result.sort(Comparator.comparingInt(NormalizedPoint::sequenceNo));
        for (int index = 0; index < size; index++) {
            check(result.get(index).sequenceNo() == index + 1);
        }
        return List.copyOf(result);
    }

    public static List<NormalizedSelection> normalizeSelections(List<SelectionSpec> inputs) {
        check(inputs != null && !inputs.isEmpty() && inputs.size() <= MAX_TASKS);
        Set<Long> schedules = new HashSet<>();
        List<NormalizedSelection> result = new ArrayList<>(inputs.size());
        for (SelectionSpec input : inputs) {
            check(input != null);
            long schedule = id(input.scheduleId(), "班次编号");
            long scheduleVersion = id(input.scheduleVersionId(), "班次版本编号");
            long routeVersion = id(input.routeVersionId(), "线路版本编号");
            check(schedules.add(schedule));
            result.add(new NormalizedSelection(schedule, scheduleVersion, routeVersion));
        }
        result.sort(Comparator.comparingLong(NormalizedSelection::scheduleId));
        return List.copyOf(result);
    }

    public static String pointKey(long producerId, Long servicePointId) {
        return servicePointId == null ? "P:" + producerId : "S:" + servicePointId;
    }

    private static int toMinute(String value) {
        return Integer.parseInt(value.substring(0, 2)) * 60 + Integer.parseInt(value.substring(3, 5));
    }
}
