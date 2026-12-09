package cn.iocoder.yudao.module.sanitation.http.codec;

import cn.iocoder.yudao.module.sanitation.common.http.OriginalBytes;
import cn.iocoder.yudao.module.sanitation.common.http.OriginalEventParts;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventComparator;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventId;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventOriginal;
import org.junit.jupiter.api.Test;

import static cn.iocoder.yudao.module.sanitation.common.http.SourceEventRelation.*;
import static cn.iocoder.yudao.module.sanitation.http.codec.ScalarCodecTest.utf8;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SourceEventCrossTerminalTest {
    @Test
    void syntheticTerminalProjectionAndSupplementDoNotChangeSourceRelations() {
        var codec = new TerminalJsonCodec();
        var android = codec.read(utf8("{\"issuer\":\"source\",\"deviceUid\":\"d\",\"epoch\":\"0\",\"eventSeq\":\"1\"}"),
                SourceEventId.class);
        String pdaJson = "{\"eventSeq\":\"1\",\"epoch\":\"0\",\"deviceUid\":\"d\",\"issuer\":\"source\"}";
        var pda = codec.read(utf8(pdaJson), SourceEventId.class);
        var independent = codec.read(utf8(pdaJson.replace("\"1\"", "\"2\"")), SourceEventId.class);
        assertEquals(android, pda);
        var bytes = OriginalBytes.copyOf(new byte[]{0, 1});
        var androidParts = new OriginalEventParts<>(bytes, 10, "android", "a");
        var pdaParts = new OriginalEventParts<>(bytes, 20, "pda", "b");
        var left = new SourceEventOriginal(android, androidParts.original(), bytes.sha256());
        var right = new SourceEventOriginal(pda, pdaParts.original(), bytes.sha256());
        assertEquals(SAME_EVENT_SAME_ORIGINAL, SourceEventComparator.compare(left, right));
        var conflict = OriginalBytes.copyOf(new byte[]{0, 2});
        assertEquals(SAME_ID_DIFFERENT_ORIGINAL, SourceEventComparator.compare(left,
                new SourceEventOriginal(pda, conflict, conflict.sha256())));
        assertEquals(DIFFERENT_EVENT_ID, SourceEventComparator.compare(left,
                new SourceEventOriginal(independent, bytes, bytes.sha256())));
    }
}
