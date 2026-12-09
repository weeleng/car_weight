package cn.iocoder.yudao.module.sanitation.http.codec;

import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.Unsigned64;
import org.junit.jupiter.api.Test;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static cn.iocoder.yudao.module.sanitation.http.codec.ScalarCodecTest.utf8;
import static org.junit.jupiter.api.Assertions.*;

class StrictCodecTest {
    private final TerminalJsonCodec codec = new TerminalJsonCodec();

    @Test
    void versionsAreIndependentAndNeverInferred() {
        var versions = new ProtocolVersions(27, "message-fixture", "device-fixture");
        assertArrayEquals(utf8("{\"apiMajor\":27,\"messageVersion\":\"message-fixture\","
                + "\"deviceEventVersion\":\"device-fixture\"}"), codec.write(versions));
        assertEquals(versions, codec.read(codec.write(versions), ProtocolVersions.class));
        var another = new ProtocolVersions(0, "message-fixture", "different-device");
        assertEquals(another, codec.read(codec.write(another), ProtocolVersions.class));
    }

    @Test
    void distinguishesMissingNullValidAndInvalid() {
        String prefix = "{\"apiMajor\":0,\"messageVersion\":\"m\"";
        assertEquals("Missing foundation JSON field", versionFailure(prefix + "}").getMessage());
        assertEquals("JSON null is not a foundation value",
                versionFailure(prefix + ",\"deviceEventVersion\":null}").getMessage());
        assertEquals("Invalid foundation JSON token",
                versionFailure(prefix + ",\"deviceEventVersion\":true}").getMessage());
        assertEquals("Unknown foundation JSON field",
                versionFailure(prefix + ",\"deviceEventVersion\":\"d\",\"extra\":1}").getMessage());
        assertEquals(new ProtocolVersions(0, "m", "d"),
                codec.read(utf8(prefix + ",\"deviceEventVersion\":\"d\"}"), ProtocolVersions.class));
        for (String major : List.of("\"0\"", "0.0", "2147483648", "-1", "false")) {
            versionFailure("{\"apiMajor\":" + major + ",\"messageVersion\":\"m\",\"deviceEventVersion\":\"d\"}");
        }
        versionFailure("null");
    }

    @Test
    void rejectsDuplicateFieldsTrailingTokensAndLenientSyntax() {
        for (String json : List.of(
                "{\"apiMajor\":1,\"apiMajor\":2,\"messageVersion\":\"m\",\"deviceEventVersion\":\"d\"}",
                "{\"apiMajor\":1,\"messageVersion\":\"m\",\"deviceEventVersion\":\"d\"} null",
                "{/*comment*/\"apiMajor\":1}", "{#comment\n\"apiMajor\":1}",
                "{'apiMajor':1}", "{apiMajor:1}", "{\"apiMajor\":NaN}", "{\"apiMajor\":Infinity}",
                "{\"apiMajor\":1,\"messageVersion\":\"m\",\"deviceEventVersion\":\"d\",}",
                "{\"apiMajor\":1,\"messageVersion\":\"m\u0001\",\"deviceEventVersion\":\"d\"}")) {
            versionFailure(json);
        }
        assertThrows(JsonCodecException.class, () -> codec.read(utf8("\"1\" \"2\""), Unsigned64.class));
    }

    @Test
    void rejectsMalformedAndNonUtf8Input() {
        for (byte[] bytes : new byte[][] {
                {34, (byte) 0xe2, (byte) 0x82},
                {34, (byte) 0x80, 34},
                {34, (byte) 0xc0, (byte) 0xaf, 34},
                {34, (byte) 0xed, (byte) 0xa0, (byte) 0x80, 34},
                {34, 49, 34, (byte) 0xff}}) {
            assertThrows(JsonCodecException.class, () -> codec.read(bytes, Unsigned64.class));
        }
        for (String charset : List.of("UTF-16", "UTF-16BE", "UTF-16LE",
                "UTF-32BE", "UTF-32LE", "X-UTF-32BE-BOM", "X-UTF-32LE-BOM")) {
            assertThrows(JsonCodecException.class,
                    () -> codec.read("\"1\"".getBytes(Charset.forName(charset)), Unsigned64.class), charset);
        }
        assertThrows(JsonCodecException.class,
                () -> codec.read("\uFEFF\"1\"".getBytes(StandardCharsets.UTF_8), Unsigned64.class));
    }

    @Test
    void rejectsUnapprovedTypesAndDoesNotExposeSensitiveInput() {
        String sensitive = "synthetic-sensitive-original";
        var typeFailure = assertThrows(JsonCodecException.class,
                () -> codec.read(utf8("{\"@class\":\"java.util.HashMap\"}"), Object.class));
        assertEquals("Unsupported foundation JSON type", typeFailure.getMessage());
        assertNull(typeFailure.getCause());
        assertEquals("Unknown foundation JSON field", versionFailure(
                "{\"@class\":\"java.util.HashMap\"}").getMessage());
        for (String json : List.of("{\"bad-" + sensitive + "\":1}",
                "{\"messageVersion\":\"" + sensitive + "\"} " + sensitive,
                "{\"apiMajor\":1,\"messageVersion\":\"" + sensitive + "\"")) {
            var failure = versionFailure(json);
            assertFalse(failure.toString().contains(sensitive));
            assertNull(failure.getCause());
        }
    }

    @Test
    void retainsJacksonReadConstraints() {
        var limits = codec.streamReadConstraints();
        assertTrue(limits.getMaxNestingDepth() > 0);
        assertTrue(limits.getMaxStringLength() > 8193);
        assertTrue(limits.getMaxNameLength() > 0);
        assertThrows(JsonCodecException.class, () -> codec.read(
                utf8("9".repeat(limits.getMaxNumberLength() + 1)), ProtocolVersions.class));
        System.out.printf("Jackson read constraints depth=%d document=%d tokens=%d number=%d string=%d name=%d%n",
                limits.getMaxNestingDepth(), limits.getMaxDocumentLength(), limits.getMaxTokenCount(),
                limits.getMaxNumberLength(), limits.getMaxStringLength(), limits.getMaxNameLength());
    }

    private JsonCodecException versionFailure(String json) {
        return assertThrows(JsonCodecException.class, () -> codec.read(utf8(json), ProtocolVersions.class));
    }
}
