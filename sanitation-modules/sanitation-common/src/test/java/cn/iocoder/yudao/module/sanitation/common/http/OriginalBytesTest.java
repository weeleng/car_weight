package cn.iocoder.yudao.module.sanitation.common.http;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OriginalBytesTest {

    @ParameterizedTest
    @CsvFileSource(resources = "/http-foundation/original-vectors.csv")
    void verifiesGoldenVectors(String hex, String encoded, String sha256) {
        byte[] bytes = HexFormat.of().parseHex(hex);
        var original = OriginalBytes.copyOf(bytes);
        assertEquals(encoded, original.base64());
        assertArrayEquals(bytes, OriginalBytes.fromBase64(encoded).copyBytes());
        assertEquals(sha256, original.sha256().hex());
        assertEquals(original.sha256(), original.sha256());
        assertEquals(original.sha256(), Sha256Digest.fromHex(sha256.toUpperCase(Locale.ROOT)));
        assertTrue(Sha256Digest.fromHex(sha256).matches(original));
    }

    @ParameterizedTest
    @ValueSource(strings = {"YQ", "YR==", "YQ==\n", "_w==", "YQ===", "!Q=="})
    void rejectsNonCanonicalBase64(String text) {
        assertThrows(IllegalArgumentException.class, () -> OriginalBytes.fromBase64(text));
    }

    @Test
    void emptyAndLargeBytesRoundTripWithoutBusinessSizePolicy() {
        assertEquals(OriginalBytes.copyOf(new byte[0]), OriginalBytes.fromBase64(""));
        var original = OriginalBytes.copyOf(new byte[8193]);
        assertEquals(original, OriginalBytes.fromBase64(original.base64()));
    }

    @Test
    void copiesAtBothByteBoundariesAndIgnoresProjectionMutations() {
        byte[] original = {1, 2, 3};
        var value = OriginalBytes.copyOf(original);
        var baseline = value.sha256();
        original[0] = 5;
        value.copyBytes()[1] = 7;
        var mutableProjection = new ArrayList<String>();
        var parts = new OriginalEventParts<>(value, mutableProjection, "annotation", "conversion-1");
        mutableProjection.add("different");
        assertArrayEquals(new byte[]{1, 2, 3}, parts.original().copyBytes());
        assertEquals(baseline, parts.original().sha256());
    }

    @Test
    void comparesDigestAgainstDecodedBytesInsteadOfBase64Text() {
        var original = OriginalBytes.fromBase64("YWJj");
        assertFalse(original.sha256().matches(OriginalBytes.copyOf(new byte[]{'a', 'b', 'd'})));
        assertFalse(original.sha256().matches(OriginalBytes.copyOf("YWJj".getBytes(StandardCharsets.US_ASCII))));
        assertThrows(IllegalArgumentException.class, () -> Sha256Digest.fromHex("1"));
        assertThrows(IllegalArgumentException.class, () -> Sha256Digest.fromHex("x".repeat(64)));
    }
}
