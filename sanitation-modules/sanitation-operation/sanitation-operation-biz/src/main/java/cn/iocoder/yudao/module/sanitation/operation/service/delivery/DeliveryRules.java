package cn.iocoder.yudao.module.sanitation.operation.service.delivery;

import java.math.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

public final class DeliveryRules {
    static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
    static final int DRAFT = 0;
    static final int TRANSIT = 1;
    static final int DELIVERED = 2;
    static final int CANCELLED = 3;
    static final int REJECTED = 1;
    static final int ACCEPTED = 2;
    static final int VOIDED = 3;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private DeliveryRules() {}

    static void check(boolean valid) {
        if (!valid) throw exception(BAD_REQUEST);
    }

    static long target(Long id, Integer version) {
        check(id != null && version != null);
        return id;
    }

    static void reason(String text) {
        check(text != null && !text.isBlank());
    }

    public static LocalDateTime utc(OffsetDateTime time) {
        if (time == null) return null;
        check(time.getNano() % 1_000_000 == 0);
        return time.withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    static LocalDate day(LocalDateTime utc) {
        return utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(SHANGHAI).toLocalDate();
    }

    static LocalDateTime dayStart(LocalDate date) {
        return date.atStartOfDay(SHANGHAI).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    static void dates(LocalDate start, LocalDate end) {
        long days = ChronoUnit.DAYS.between(start,end);
        check(days >= 0 && days < 31);
    }

    static void window(LocalDateTime start, LocalDateTime end, LocalDateTime departure, LocalDateTime now) {
        check(start.isBefore(end) && Duration.between(start,end).compareTo(Duration.ofDays(1))<=0
                && !end.isAfter(departure) && !departure.isAfter(now));
    }

    static int bit(String wasteType) {
        var value = Map.of("OTHER",1,"KITCHEN",2,"RECYCLABLE",4,"HAZARDOUS",8).get(wasteType);
        check(value != null);
        return value;
    }

    static BigDecimal weight(String value) {
        if (value == null) return null;
        check(value.matches("[0-9]{1,9}(\\.[0-9]{1,3})?"));
        return new BigDecimal(value).setScale(3);
    }

    static BigDecimal threshold(String value) {
        var parsed = weight(value);
        check(parsed == null || parsed.compareTo(BigDecimal.valueOf(1000))<=0);
        return parsed;
    }

    static BigDecimal difference(BigDecimal delivered, BigDecimal effective, int pending) {
        return delivered == null || effective == null || pending != 0 ? null : delivered.subtract(effective);
    }

    static BigDecimal rate(BigDecimal delta, BigDecimal effective) {
        return delta == null || effective.signum()==0 ? null
                : delta.multiply(HUNDRED).divide(effective,6,RoundingMode.HALF_UP);
    }

    static boolean exceeds(BigDecimal delta, BigDecimal effective, BigDecimal threshold) {
        return delta != null && effective.signum()!=0 && threshold != null
                && delta.abs().multiply(HUNDRED).compareTo(threshold.multiply(effective))>0;
    }
}
