package cn.iocoder.yudao.module.sanitation.http.codec;

import cn.iocoder.yudao.module.sanitation.common.http.Unsigned64;
import cn.iocoder.yudao.module.sanitation.common.http.WeightGrams;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScalarCodecTest {
    private final TerminalJsonCodec codec = new TerminalJsonCodec();

    static byte[] utf8(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void canonicalUnsigned64() {
        for (String value : List.of("0", "1", "9007199254740993", "18446744073709551615")) {
            byte[] json = utf8("\"" + value + "\"");
            assertEquals(value, codec.read(json, Unsigned64.class).decimal());
            assertArrayEquals(json, codec.write(Unsigned64.parse(value)));
        }
        for (String json : List.of("1", "null", "true", "\"\"", "\"-1\"", "\"+1\"", "\"01\"",
                "\" 1\"", "\"1 \"", "\"1.0\"", "\"1e2\"", "\"١\"", "\"18446744073709551616\"")) {
            assertThrows(JsonCodecException.class, () -> codec.read(utf8(json), Unsigned64.class), json);
        }
    }

    @Test
    void exactIntegerGrams() {
        for (long grams : new long[] {0, -1, 1, Integer.MIN_VALUE, Integer.MAX_VALUE,
                9007199254740990L, 9007199254740991L, 9007199254740992L, 9007199254740993L,
                -9007199254740991L, -9007199254740992L, Long.MIN_VALUE, Long.MAX_VALUE}) {
            byte[] json = utf8(Long.toString(grams));
            assertEquals(new WeightGrams(grams), codec.read(json, WeightGrams.class));
            assertArrayEquals(json, codec.write(new WeightGrams(grams)));
        }
        for (String json : List.of("\"1\"", "1.0", "1e0", "true", "null",
                "9223372036854775808", "-9223372036854775809")) {
            assertThrows(JsonCodecException.class, () -> codec.read(utf8(json), WeightGrams.class), json);
        }
    }

    @Test
    void offsetInstantAndNanoseconds() {
        for (String text : List.of("2026-12-09T00:00:00Z", "2026-12-09T00:01:00.123456789+08:00",
                "2026-12-08T23:59:59.000000001-05:30", "2026-12-09T00:00:00+00:00")) {
            var expected = OffsetDateTime.parse(text);
            var actual = codec.read(utf8("\"" + text + "\""), OffsetDateTime.class);
            assertEquals(expected, actual);
            assertEquals(expected.toInstant(), actual.toInstant());
            assertEquals(expected, codec.read(codec.write(actual), OffsetDateTime.class));
        }
        for (String json : List.of("0", "\"2026-12-09T00:00:00\"", "\"2026-02-30T00:00:00Z\"")) {
            assertThrows(JsonCodecException.class, () -> codec.read(utf8(json), OffsetDateTime.class), json);
        }
    }

    @Test
    void plainMapperMaintainsItsOwnBehavior() throws Exception {
        var plain = new ObjectMapper();
        var weight = new WeightGrams(10);
        String before = plain.writeValueAsString(weight);
        assertEquals("{\"grams\":10}", before);
        assertArrayEquals(utf8("10"), new TerminalJsonCodec().write(weight));
        assertEquals(before, plain.writeValueAsString(weight));
        assertEquals(before, new ObjectMapper().writeValueAsString(weight));
    }
}
