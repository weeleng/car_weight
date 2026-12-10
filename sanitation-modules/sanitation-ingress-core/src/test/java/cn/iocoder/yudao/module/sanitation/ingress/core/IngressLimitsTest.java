package cn.iocoder.yudao.module.sanitation.ingress.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IngressLimitsTest {
    @Test
    void requiresEachConfiguredLimitToBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new IngressLimits(0, 1, 1, 4));
        assertThrows(IllegalArgumentException.class, () -> new IngressLimits(1, 0, 1, 4));
        assertThrows(IllegalArgumentException.class, () -> new IngressLimits(1, 1, 0, 4));
        assertThrows(IllegalArgumentException.class, () -> new IngressLimits(1, 1, 1, -1));
        assertEquals(Long.MAX_VALUE, new IngressLimits(1, 1, 1, Long.MAX_VALUE).maxTotalInputBytes());
    }

    @Test
    void appliesPerFragmentAndTotalLimits() {
        var input = new IngressInput(new byte[2], null, new byte[3], new byte[4], new byte[5]);
        assertTrue(input.fits(new IngressLimits(2, 5, 1, 14)));
        assertFalse(input.fits(new IngressLimits(1, 5, 1, 14)));
        assertFalse(input.fits(new IngressLimits(2, 4, 1, 14)));
        assertFalse(input.fits(new IngressLimits(2, 5, 1, 13)));
    }
}
