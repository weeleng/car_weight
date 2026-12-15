package cn.iocoder.yudao.module.sanitation.event.service.ingress;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class MobaEnvelopeParserTest {
    @Test
    void rejectsMultipleEventsDuplicatesAndTrailingInput() {
        var parser = new MobaEnvelopeParser();
        for (String body : new String[]{
                "{\"Version\":4,\"Events\":[{},{}]}",
                "{\"Version\":4,\"Version\":4,\"Events\":[{}]}",
                "{\"Version\":4,\"Events\":[{\"EventId\":1,\"WeighingInfo\":{\"ScaleId\":\"scale\"}}]} {}"}) {
            assertThrows(IllegalArgumentException.class, () -> parser.identify(body.getBytes(StandardCharsets.UTF_8)));
        }
    }

    @Test
    @EnabledIfSystemProperty(named = "eng002g13.samples", matches = ".+")
    void identifiesBothFixedGitObjectsWithoutRewritingThem() throws Exception {
        var parser = new MobaEnvelopeParser();
        var a = sample("sample-a.raw", 747, "cc195cd9753b944bfe3e3d2350eba8dc60904e5a68a29241c5fbc8fbdeb7b5d7");
        var b = sample("sample-b.raw", 516, "4cba112440095068ee182c970213f7f7fb6b7aad8c617a1c85013faacb05a725");
        assertEquals(new MobaEnvelopeParser.Identity("LB3-966 1234", "11284"), parser.identify(a));
        assertEquals(new MobaEnvelopeParser.Identity("LB3-966 001", "663"), parser.identify(b));
        assertEquals("B88C;", new String(b, 0, 5, StandardCharsets.US_ASCII));
        assertEquals((byte) '\n', b[b.length - 1]);
    }

    static byte[] sample(String file, int length, String sha) throws Exception {
        String location = System.getProperty("eng002g13.samples");
        assertNotNull(location, "Use the task fixture launcher to extract the fixed Git objects");
        byte[] raw = Files.readAllBytes(Path.of(location).resolve(file));
        assertEquals(length, raw.length);
        assertEquals(sha, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw)));
        return raw;
    }
}
