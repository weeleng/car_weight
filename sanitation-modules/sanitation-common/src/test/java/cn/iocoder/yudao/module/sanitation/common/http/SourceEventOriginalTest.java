package cn.iocoder.yudao.module.sanitation.common.http;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SourceEventOriginalTest {
    private final SourceEventId identity = new SourceEventId("issuer", "device",
            Unsigned64.parse("0"), Unsigned64.parse("1"));

    @Test
    void retainsImmutableOriginalAndAcceptsEmptyRepresentation() {
        byte[] input = {0, (byte) 255};
        var original = OriginalBytes.copyOf(input);
        var value = new SourceEventOriginal(identity, original, original.sha256());
        input[0] = 42;
        value.original().copyBytes()[1] = 42;
        assertArrayEquals(new byte[]{0, (byte) 255}, value.original().copyBytes());
        assertEquals(identity, value.identity());
        var empty = OriginalBytes.copyOf(new byte[0]);
        assertEquals(empty, new SourceEventOriginal(identity, empty, empty.sha256()).original());
    }

    @Test
    void rejectsMissingComponentsAndWrongDigest() {
        var original = OriginalBytes.copyOf(new byte[]{1});
        var different = OriginalBytes.copyOf(new byte[]{2});
        assertThrows(NullPointerException.class, () -> new SourceEventOriginal(null, original, original.sha256()));
        assertThrows(NullPointerException.class, () -> new SourceEventOriginal(identity, null, original.sha256()));
        assertThrows(NullPointerException.class, () -> new SourceEventOriginal(identity, original, null));
        assertThrows(IllegalArgumentException.class,
                () -> new SourceEventOriginal(identity, original, different.sha256()));
    }
}
