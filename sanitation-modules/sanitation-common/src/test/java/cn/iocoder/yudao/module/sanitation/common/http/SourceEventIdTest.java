package cn.iocoder.yudao.module.sanitation.common.http;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SourceEventIdTest {
    private static final Unsigned64 ZERO = Unsigned64.parse("0");
    private static final Unsigned64 ONE = Unsigned64.parse("1");

    @Test
    void validatesBothIdentifierFieldsWithoutNormalizing() {
        for (String accepted : List.of("a", "A0._:-", "z".repeat(64))) {
            var id = new SourceEventId(accepted, accepted, ZERO, ZERO);
            assertEquals(accepted, id.issuer());
            assertEquals(accepted, id.deviceUid());
        }
        for (String rejected : List.of("", "z".repeat(65), " leading", "trailing ", "bad\tvalue", "中", "a/b")) {
            var failure = assertThrows(IllegalArgumentException.class,
                    () -> new SourceEventId(rejected, "d", ZERO, ZERO));
            if (!rejected.isEmpty()) {
                assertFalse(failure.getMessage().contains(rejected));
            }
            assertThrows(IllegalArgumentException.class, () -> new SourceEventId("i", rejected, ZERO, ZERO));
        }
        assertThrows(NullPointerException.class, () -> new SourceEventId(null, "d", ZERO, ZERO));
        assertThrows(NullPointerException.class, () -> new SourceEventId("i", null, ZERO, ZERO));
    }

    @Test
    void usesAllFourFieldsAndAvoidsDelimiterAmbiguity() {
        var id = new SourceEventId("i", "d", ZERO, ONE);
        var copy = new SourceEventId("i", "d", ZERO, ONE);
        assertEquals(id, copy);
        assertEquals(id.hashCode(), copy.hashCode());
        for (var different : List.of(new SourceEventId("I", "d", ZERO, ONE),
                new SourceEventId("i", "D", ZERO, ONE),
                new SourceEventId("i", "d", ONE, ONE),
                new SourceEventId("i", "d", ZERO, ZERO))) {
            assertNotEquals(id, different);
        }
        assertNotEquals(new SourceEventId("a:b", "c", ZERO, ONE), new SourceEventId("a", "b:c", ZERO, ONE));
    }

    @Test
    void acceptsFullUnsignedRepresentation() {
        for (String text : List.of("0", "9223372036854775808", "18446744073709551615")) {
            var number = Unsigned64.parse(text);
            assertEquals(text, new SourceEventId("i", "d", number, number).epoch().decimal());
            assertEquals(text, new SourceEventId("i", "d", number, number).eventSeq().decimal());
        }
        for (String text : List.of("01", "-1", "+1", "18446744073709551616")) {
            assertThrows(IllegalArgumentException.class, () -> Unsigned64.parse(text));
        }
        assertThrows(NullPointerException.class, () -> new SourceEventId("i", "d", null, ONE));
        assertThrows(NullPointerException.class, () -> new SourceEventId("i", "d", ONE, null));
    }
}
