package cn.iocoder.yudao.module.sanitation.common.http;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BasicRepresentationTest {

    @ParameterizedTest
    @ValueSource(strings = {"0", "1", "9007199254740991", "9007199254740992", "9007199254740993",
        "9223372036854775807", "9223372036854775808", "18446744073709551615"})
    void unsignedRangeRoundTripsExactly(String text) {
        var value = Unsigned64.parse(text);
        assertEquals(new BigInteger(text), value.value());
        assertEquals(text, value.decimal());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"18446744073709551616", "-1", "1.5", "1e3", "١", "01", "+1", " 1", "1 "})
    void rejectsInvalidCanonicalUnsignedText(String text) {
        assertThrows(IllegalArgumentException.class, () -> Unsigned64.parse(text));
    }

    @Test
    void enforcesUnsignedRangeOnDirectConstruction() {
        assertThrows(IllegalArgumentException.class, () -> new Unsigned64(BigInteger.ONE.shiftLeft(64)));
        assertThrows(IllegalArgumentException.class, () -> new Unsigned64(BigInteger.valueOf(-1)));
    }

    @ParameterizedTest
    @ValueSource(longs = {Long.MIN_VALUE, -2147483648L, -1, 0, 2147483647, Long.MAX_VALUE})
    void gramsAndKilogramsPreservePrecision(long value) {
        var weight = WeightGrams.parse(Long.toString(value));
        assertEquals(value, weight.grams());
        assertEquals(Long.toString(value), weight.decimalGrams());
        assertEquals(BigDecimal.valueOf(value, 3), weight.kilograms());
        assertEquals(weight, WeightGrams.fromDecimalGrams(weight.kilograms().movePointRight(3)));
    }

    @Test
    void rejectsGramFractionsOverflowAndUnknownValues() {
        assertThrows(IllegalArgumentException.class, () -> WeightGrams.parse(null));
        assertThrows(IllegalArgumentException.class, () -> WeightGrams.parse("1.5"));
        assertThrows(IllegalArgumentException.class, () -> WeightGrams.parse("١"));
        assertThrows(NumberFormatException.class, () -> WeightGrams.parse("9223372036854775808"));
        assertThrows(ArithmeticException.class, () -> WeightGrams.fromDecimalGrams(new BigDecimal("1.1")));
        assertThrows(ArithmeticException.class, () -> WeightGrams.fromDecimalGrams(new BigDecimal("-9223372036854775809")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-12-08T12:00:00.123456789Z", "2026-12-08T20:00:00.123456789+08:00",
        "2026-12-08T07:00:00.123456789-05:00"})
    void offsetAndPrecisionSurviveRoundTrip(String text) {
        var time = OffsetTimeCodec.parse(text);
        assertEquals(Instant.parse("2026-12-08T12:00:00.123456789Z"), time.toInstant());
        assertEquals(time, OffsetTimeCodec.parse(OffsetTimeCodec.format(time)));
    }

    @Test
    void refusesMissingOffsetAndInvalidDate() {
        assertThrows(DateTimeParseException.class, () -> OffsetTimeCodec.parse("2026-12-08T12:00:00"));
        assertThrows(DateTimeParseException.class, () -> OffsetTimeCodec.parse("2026-02-30T12:00:00Z"));
    }

    @Test
    void versionsAreIndependentDeclarationsWithoutFallback() {
        var versions = new ProtocolVersions(42, "experimental-message", "vendor-event");
        assertEquals(42, versions.apiMajor());
        assertEquals("experimental-message", versions.messageVersion());
        assertEquals("vendor-event", versions.deviceEventVersion());
        assertThrows(IllegalArgumentException.class, () -> new ProtocolVersions(42, null, "vendor-event"));
        assertThrows(IllegalArgumentException.class, () -> new ProtocolVersions(42, "1", " "));
        assertThrows(IllegalArgumentException.class, () -> new ProtocolVersions(-1, "1", "device"));
    }
}
