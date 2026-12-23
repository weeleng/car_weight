package cn.iocoder.yudao.module.sanitation.billing.service;

import cn.iocoder.yudao.module.sanitation.operation.api.BillingSourceApi.Header;
import cn.iocoder.yudao.module.sanitation.operation.api.BillingSourceApi.Detail;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

final class BillingRules {
    static final ZoneId SERVICE_ZONE = ZoneId.of("Asia/Shanghai");
    static final int DRAFT = 0, CONFIRMED = 1, VOID = 2;
    static final int NORMAL = 0, SUPPLEMENT = 1, ADJUSTMENT = 2;
    static final int WEIGHT = 0, FIXED = 1;

    private BillingRules() {}

    record Allocation(long detailId, long producerId, String producer, BigDecimal weight, List<Detail> sources) {
        Allocation {
            sources = List.copyOf(sources);
        }
    }

    record Eligibility(String exclusion, boolean blocked, List<Allocation> allocations) {
        static Eligibility block(String reason) {
            return new Eligibility(reason, true, List.of());
        }
    }

    static Eligibility classify(Header source) {
        if (!"VERIFIED_DEVICE_TIME".equals(source.timeQuality()) || source.occurredAt() == null)
            return Eligibility.block("UNTRUSTED_TIME_RECEIPT_MONTH_ONLY");
        if (!source.trustedVehicle() || source.wasteType() == null)
            return Eligibility.block("UNTRUSTED_VEHICLE_HISTORY");
        if ("EXCLUDED".equals(source.decision())) return new Eligibility("EXCLUDED", false, List.of());
        if (!"CONFIRMED".equals(source.decision()) && !"CORRECTED".equals(source.decision()))
            return Eligibility.block("NEEDS_EVIDENCE".equals(source.decision()) ? "NEEDS_EVIDENCE" : "PENDING_REVIEW");
        if (source.reviewId() == null || source.reviewRevision() == null || source.reviewRevision() <= 0
                || !validWeight(source.reviewedWeight())) return Eligibility.block("INVALID_REVIEW");
        var details = source.details();
        int expected = switch (Objects.toString(source.mode(), "UNKNOWN")) {
            case "SINGLE_BIN" -> 1;
            case "DOUBLE_BIN_INDEPENDENT", "DOUBLE_BIN_AGGREGATE" -> 2;
            default -> 0;
        };
        if (expected == 0 || details.size() != expected || source.reviewDetailCount() != expected
                || details.stream().map(Detail::id).distinct().count() != expected
                || details.stream().map(Detail::detailNo).distinct().count() != expected
                || details.stream().anyMatch(d -> !Objects.equals(d.detailNo(), d.reviewedDetailNo())
                        || !"CONFIRMED".equals(d.attributionState()) || d.producerId() == null
                        || d.producerName() == null)) {
            return Eligibility.block("INCOMPLETE_SOURCE_ATTRIBUTION");
        }
        if ("DOUBLE_BIN_AGGREGATE".equals(source.mode())) {
            var first = details.get(0);
            if (details.stream().anyMatch(d -> !first.producerId().equals(d.producerId())))
                return Eligibility.block("AGGREGATE_MULTIPLE_PRODUCERS");
            return new Eligibility(null, false, List.of(
                    new Allocation(0, first.producerId(), first.producerName(), source.reviewedWeight(), details)));
        }
        if (details.stream().anyMatch(d -> !validWeight(d.reviewedWeight()))
                || details.stream().map(Detail::reviewedWeight).reduce(BigDecimal.ZERO, BigDecimal::add)
                        .compareTo(source.reviewedWeight()) != 0) return Eligibility.block("INVALID_CHILD_WEIGHTS");
        return new Eligibility(null, false, details.stream().map(d -> new Allocation(d.id(), d.producerId(),
                d.producerName(), d.reviewedWeight(), List.of(d))).toList());
    }

    static LocalDateTime utcStart(YearMonth month) {
        return month.atDay(1).atStartOfDay(SERVICE_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    static boolean validWeight(BigDecimal value) {
        return value != null && value.signum() >= 0 && value.scale() <= 3
                && value.compareTo(new BigDecimal("1000000000")) < 0;
    }

    static BigDecimal decimal(String value, int precision, int scale, boolean signed) {
        if (value == null || !value.matches((signed ? "-?" : "") + "(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?")
                || value.length() > precision + 2) throw new IllegalArgumentException("INVALID_DECIMAL");
        return bounded(new BigDecimal(value), precision, scale);
    }

    static BigDecimal bounded(BigDecimal value, int precision, int scale) {
        if (value.scale() > scale) throw new IllegalArgumentException("INVALID_SCALE");
        var fixed = value.setScale(scale);
        if (fixed.precision() > precision) throw new IllegalArgumentException("DECIMAL_OVERFLOW");
        return fixed;
    }

    static BigDecimal incremental(BigDecimal previousKg, BigDecimal previousAmount, BigDecimal newKg, BigDecimal price) {
        if (previousKg.signum() < 0 || previousAmount.signum() < 0 || price.signum() < 0 || newKg.signum() < 0
                || rounded(previousKg, price).compareTo(previousAmount) != 0)
            throw new IllegalArgumentException("INCONSISTENT_PRIOR_BILLING");
        return rounded(bounded(previousKg.add(newKg), 18, 3), price).subtract(previousAmount);
    }

    private static BigDecimal rounded(BigDecimal kg, BigDecimal price) {
        return bounded(kg.multiply(price).setScale(2, RoundingMode.HALF_UP), 18, 2);
    }
}
