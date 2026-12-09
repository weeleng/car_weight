package cn.iocoder.yudao.module.sanitation.http.codec;

import cn.iocoder.yudao.module.sanitation.common.http.SourceEventId;
import cn.iocoder.yudao.module.sanitation.common.http.Unsigned64;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static cn.iocoder.yudao.module.sanitation.http.codec.ScalarCodecTest.utf8;
import static org.junit.jupiter.api.Assertions.*;

class SourceEventIdentityCodecTest {
    private static final String JSON =
            "{\"issuer\":\"issuer-A\",\"deviceUid\":\"device-001\",\"epoch\":\"18446744073709551615\",\"eventSeq\":\"1\"}";

    @Test
    void writesCanonicalFieldOrderAndLeavesOrdinaryMapperAlone() throws Exception {
        var id = new SourceEventId("issuer-A", "device-001", Unsigned64.parse("18446744073709551615"),
                Unsigned64.parse("1"));
        var plain = new ObjectMapper();
        var before = plain.writeValueAsString(id);
        var codec = new TerminalJsonCodec();
        assertArrayEquals(utf8(JSON), codec.write(id));
        assertEquals(id, codec.read(utf8(JSON), SourceEventId.class));
        assertEquals(before, plain.writeValueAsString(id));
        assertEquals(before, new ObjectMapper().writeValueAsString(id));
    }

    @Test
    void rejectsInvalidFieldsAndDoesNotExposeInput() {
        var codec = new TerminalJsonCodec();
        for (String bad : List.of(
                JSON.replace("\"eventSeq\":\"1\"", "\"eventSeq\":1"),
                JSON.replace("\"eventSeq\":\"1\"", "\"eventSeq\":true"),
                JSON.replace("\"eventSeq\":\"1\"", "\"eventSeq\":[]"),
                JSON.replace("\"eventSeq\":\"1\"", "\"eventSeq\":{}"),
                JSON.replace("\"eventSeq\":\"1\"", "\"eventSeq\":null"),
                JSON.replace("\"eventSeq\":\"1\"", "\"eventSeq\":\"01\""),
                JSON.replace(",\"eventSeq\":\"1\"", ""),
                JSON.replace("eventSeq", "EventSeq"),
                JSON.replace("issuer-A", "private marker"),
                JSON.replace("{", "{\"private-marker\":0,"),
                JSON.replace("{", "{\"issuer\":\"other\","),
                JSON.replace("{", "{/*comment*/"),
                JSON + " {}", "null")) {
            var error = assertThrows(JsonCodecException.class, () -> codec.read(utf8(bad), SourceEventId.class));
            assertFalse(error.getMessage().contains("private"));
            assertNull(error.getCause());
        }
        byte[] malformed = utf8(JSON);
        malformed[12] = (byte) 0x80;
        assertThrows(JsonCodecException.class, () -> codec.read(malformed, SourceEventId.class));
    }
}
