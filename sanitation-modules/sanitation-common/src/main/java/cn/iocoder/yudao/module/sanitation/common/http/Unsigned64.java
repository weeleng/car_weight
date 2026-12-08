package cn.iocoder.yudao.module.sanitation.common.http;

import java.math.BigInteger;
import java.util.Objects;

/** Exact unsigned 64-bit representation, independent of device issuance rules. */
public record Unsigned64(BigInteger value) {

    private static final BigInteger MAX = BigInteger.ONE.shiftLeft(64).subtract(BigInteger.ONE);

    public Unsigned64 {
        Objects.requireNonNull(value, "value");
        if (value.signum() < 0 || value.compareTo(MAX) > 0) {
            throw new IllegalArgumentException("Value is outside the unsigned 64-bit range");
        }
    }

    /**
     * Parses canonical ASCII decimal text for this codec. API request acceptance
     * policy is decided at the eventual interface boundary.
     */
    public static Unsigned64 parse(String text) {
        if (text == null || text.isEmpty() || text.length() > 20
                || (text.length() > 1 && text.charAt(0) == '0')) {
            throw new IllegalArgumentException("Expected canonical unsigned decimal text");
        }
        for (int i = 0; i < text.length(); i++) {
            char digit = text.charAt(i);
            if (digit < '0' || digit > '9') {
                throw new IllegalArgumentException("Expected ASCII decimal digits");
            }
        }
        return new Unsigned64(new BigInteger(text));
    }

    public String decimal() {
        return value.toString();
    }
}
