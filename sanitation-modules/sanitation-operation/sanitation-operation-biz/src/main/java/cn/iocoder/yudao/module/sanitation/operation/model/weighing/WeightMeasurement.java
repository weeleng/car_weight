package cn.iocoder.yudao.module.sanitation.operation.model.weighing;

import java.math.BigDecimal;

/** Reported measurements in exact grams. Absent measurements remain null. */
public record WeightMeasurement(Long grossGrams, Long tareGrams, Long netGrams) {
    private static final long MAX_GRAMS = 999_999_999_999L;

    public WeightMeasurement {
        check(grossGrams);
        check(tareGrams);
        check(netGrams);
    }

    private static void check(Long value) {
        if (value != null && (value < -MAX_GRAMS || value > MAX_GRAMS)) {
            throw new IllegalArgumentException("Reported weight exceeds DECIMAL(12,3) kilograms");
        }
    }

    public static BigDecimal kilograms(Long grams) {
        return grams == null ? null : BigDecimal.valueOf(grams, 3);
    }
}
