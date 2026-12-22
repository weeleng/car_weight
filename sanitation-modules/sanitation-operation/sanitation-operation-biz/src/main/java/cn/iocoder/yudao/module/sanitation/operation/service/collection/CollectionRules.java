package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

public final class CollectionRules {
    static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    static final int WAITING = 0;
    static final int RUNNING = 1;
    static final int FINISHED = 2;
    static final int CANCELLED = 3;
    static final int DRAFT = 0;
    static final int PUBLISHED = 1;
    static final int PLAN_CANCELLED = 2;

    private CollectionRules() {}

    public enum Kind {REGULAR, TEMPORARY, SUPPLEMENTARY}

    public enum PointResult {PENDING, COLLECTED, NO_WASTE, CLOSED, INCOMPLETE}

    static void check(boolean valid) {
        if (!valid) {
            throw exception(BAD_REQUEST);
        }
    }

    static long existing(Long id, Integer expectedVersion) {
        check(id != null && expectedVersion != null);
        return id;
    }

    static void reason(String reason) {
        check(reason != null && !reason.isBlank());
    }

    static void dates(LocalDate from, LocalDate to) {
        long days = ChronoUnit.DAYS.between(from, to);
        check(days >= 0 && days < 31);
    }

    static LocalDate businessDay(LocalDateTime utc) {
        return utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(BUSINESS_ZONE).toLocalDate();
    }

    static void window(LocalDate date, LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        check(date.equals(businessDay(start)) && !date.isBefore(businessDay(now))
                && start.isBefore(end) && Duration.between(start, end).compareTo(Duration.ofDays(1)) <= 0);
    }

    static LocalDateTime utc(OffsetDateTime time) {
        check(time.getNano() % 1_000_000 == 0);
        return time.withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    static boolean contains(LocalDateTime start, LocalDateTime end, LocalDateTime occurred) {
        return occurred != null && start != null && end != null && !occurred.isBefore(start) && occurred.isBefore(end);
    }

    static String pointKey(long producer, Long point) {
        return point == null ? "P:" + producer : "S:" + point;
    }

    static void distinctPoints(List<cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.CollectionTaskSaveReqVO.Point> points) {
        Set<String> keys = new HashSet<>();
        Map<Long, Boolean> wholeProducer = new HashMap<>();
        for (var point : points) {
            check(keys.add(pointKey(point.producerId(), point.servicePointId())));
            boolean whole = point.servicePointId() == null;
            Boolean previous = wholeProducer.putIfAbsent(point.producerId(), whole);
            check(previous == null || !previous && !whole);
        }
    }
}
