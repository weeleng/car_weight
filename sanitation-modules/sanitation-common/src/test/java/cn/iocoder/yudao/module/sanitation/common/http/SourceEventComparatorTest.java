package cn.iocoder.yudao.module.sanitation.common.http;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static cn.iocoder.yudao.module.sanitation.common.http.SourceEventRelation.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceEventComparatorTest {

    private static SourceEventOriginal event(String device, int content) {
        var id = new SourceEventId("issuer", device, Unsigned64.parse("0"), Unsigned64.parse("1"));
        var original = OriginalBytes.copyOf(new byte[]{(byte) content});
        return new SourceEventOriginal(id, original, original.sha256());
    }

    @Test
    void comparesIdentityThenActualBytes() {
        var left = event("a", 1);
        assertEquals(SAME_EVENT_SAME_ORIGINAL, SourceEventComparator.compare(left, event("a", 1)));
        assertEquals(SAME_ID_DIFFERENT_ORIGINAL, SourceEventComparator.compare(left, event("a", 2)));
        assertEquals(DIFFERENT_EVENT_ID, SourceEventComparator.compare(left, event("b", 1)));
        assertThrows(NullPointerException.class, () -> SourceEventComparator.compare(null, left));
        assertThrows(NullPointerException.class, () -> SourceEventComparator.compare(left, null));
    }

    @Test
    void syntheticEqualDigestDoesNotMakeDifferentBytesEqual() {
        // Isolated fixture only. A mismatching digest cannot enter SourceEventOriginal.
        var a = OriginalBytes.copyOf(new byte[]{1});
        var b = OriginalBytes.copyOf(new byte[]{2});
        record SyntheticDigestClaim(OriginalBytes original, Sha256Digest digest) {}
        var left = new SyntheticDigestClaim(a, a.sha256());
        var right = new SyntheticDigestClaim(b, left.digest());
        assertEquals(left.digest(), right.digest());
        assertNotEquals(left.original(), right.original());
    }

    @Test
    void repeatedParallelComparisonsShareNoMutableState() {
        var left = event("a", 1);
        var same = event("a", 1);
        var different = event("a", 2);
        IntStream.range(0, 256).parallel().forEach(i -> {
            assertEquals(SAME_EVENT_SAME_ORIGINAL, SourceEventComparator.compare(left, same));
            assertEquals(SAME_ID_DIFFERENT_ORIGINAL, SourceEventComparator.compare(left, different));
        });
    }
}
