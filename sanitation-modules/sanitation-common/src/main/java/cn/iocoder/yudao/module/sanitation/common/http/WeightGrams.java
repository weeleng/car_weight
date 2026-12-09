package cn.iocoder.yudao.module.sanitation.common.http;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.regex.Pattern;

/** Exact C-03 standard weight in signed, integral grams. */
public record WeightGrams(long grams) {

    private static final Pattern INTEGER_TEXT = Pattern.compile("-?[0-9]+");

    public static WeightGrams parse(String text) {
        if (text == null || !INTEGER_TEXT.matcher(text).matches()) {
            throw new IllegalArgumentException("Expected integer gram text");
        }
        return new WeightGrams(Long.parseLong(text));
    }

    /** Converts an already precise gram value, failing on fractions and overflow. */
    public static WeightGrams fromDecimalGrams(BigDecimal grams) {
        return new WeightGrams(Objects.requireNonNull(grams, "grams").longValueExact());
    }

    public String decimalGrams() {
        return Long.toString(grams);
    }

    public BigDecimal kilograms() {
        return BigDecimal.valueOf(grams, 3);
    }
}
