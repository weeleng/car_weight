package cn.iocoder.yudao.module.sanitation.http.codec;

import cn.iocoder.yudao.module.sanitation.common.http.OriginalBytes;
import cn.iocoder.yudao.module.sanitation.common.http.OriginalEventParts;
import cn.iocoder.yudao.module.sanitation.common.http.Sha256Digest;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;

import static cn.iocoder.yudao.module.sanitation.http.codec.ScalarCodecTest.utf8;
import static org.junit.jupiter.api.Assertions.*;

class OriginalCodecTest {
    private final TerminalJsonCodec codec = new TerminalJsonCodec();

    @Test
    void independentGoldenBytesAndDigests() throws Exception {
        try (var vectors = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/original-golden.tsv"), StandardCharsets.UTF_8))) {
            for (String line; (line = vectors.readLine()) != null; ) {
                var cells = line.split("\t", -1);
                var original = OriginalBytes.copyOf(HexFormat.of().parseHex(cells[0]));
                var digest = Sha256Digest.fromHex(cells[2]);
                assertEquals(cells[2], original.sha256().hex());
                assertArrayEquals(utf8("\"" + cells[1] + "\""), codec.write(original));
                assertEquals(original, codec.read(codec.write(original), OriginalBytes.class));
                assertEquals(digest, codec.read(codec.write(digest), Sha256Digest.class));
                assertEquals(new OriginalPayload(original, digest), codec.read(
                        utf8("{\"original\":\"" + cells[1] + "\",\"digest\":\"" + cells[2] + "\"}"),
                        OriginalPayload.class));
            }
        }
    }

    @Test
    void rejectsNoncanonicalBase64AndDigests() {
        for (String value : List.of("YQ", "YQ===", "YR==", "YQ=!", "_w==", "YQ== ", "YQ==\\n")) {
            assertThrows(JsonCodecException.class,
                    () -> codec.read(utf8("\"" + value + "\""), OriginalBytes.class));
        }
        for (String value : List.of("a".repeat(63), "A".repeat(64), "g".repeat(64))) {
            assertThrows(JsonCodecException.class,
                    () -> codec.read(utf8("\"" + value + "\""), Sha256Digest.class));
        }
    }

    @Test
    void originalIsIndependentOfJsonProjectionAndSupplement() {
        byte[] raw = utf8("abc");
        var original = OriginalBytes.copyOf(raw);
        var projection = new HashMap<String, Integer>();
        var supplement = new HashMap<String, Integer>();
        var parts = new OriginalEventParts<>(original, projection, supplement, "synthetic");
        var payload = new OriginalPayload(parts.original(), original.sha256());
        byte[] encoded = codec.write(payload);
        raw[0] = 'x';
        original.copyBytes()[0] = 'x';
        projection.put("grams", 17);
        supplement.put("note", 5);
        assertArrayEquals(utf8("abc"), payload.original().copyBytes());
        assertArrayEquals(encoded, codec.write(payload));
        var textDigest = OriginalBytes.copyOf(utf8("YWJj")).sha256().hex();
        assertThrows(JsonCodecException.class, () -> codec.read(
                utf8("{\"original\":\"YWJj\",\"digest\":\"" + textDigest + "\"}"), OriginalPayload.class));
    }

    @Test
    void historicalCandidateCapacityIsNotHardCoded() {
        for (int size : new int[]{8192, 8193}) {
            var original = OriginalBytes.copyOf(new byte[size]);
            var payload = new OriginalPayload(original, original.sha256());
            assertEquals(payload, codec.read(codec.write(payload), OriginalPayload.class));
        }
    }
}
