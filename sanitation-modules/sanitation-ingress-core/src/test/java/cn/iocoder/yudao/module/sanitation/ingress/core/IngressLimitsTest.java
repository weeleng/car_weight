package cn.iocoder.yudao.module.sanitation.ingress.core;

import org.junit.jupiter.api.Test;

import cn.iocoder.yudao.module.sanitation.http.codec.OriginalPayload;

import static cn.iocoder.yudao.module.sanitation.ingress.core.IngressRejectionReason.INPUT_LIMIT_EXCEEDED;
import static cn.iocoder.yudao.module.sanitation.ingress.core.IngressTestFixtures.*;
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

    @Test
    void rejectsZeroAndNegativeForEachLimit() {
        for (int invalid : new int[]{0, -1}) {
            assertThrows(IllegalArgumentException.class, () -> new IngressLimits(invalid, 1, 1, 4));
            assertThrows(IllegalArgumentException.class, () -> new IngressLimits(1, invalid, 1, 4));
            assertThrows(IllegalArgumentException.class, () -> new IngressLimits(1, 1, invalid, 4));
            assertThrows(IllegalArgumentException.class, () -> new IngressLimits(1, 1, 1, invalid));
        }
    }

    @Test
    void evaluatesAtAndOneByteOverEveryEncodedLimit() {
        var event = event("1", (byte) 7);
        var fragments = new byte[][]{CODEC.write(VERSIONS), CODEC.write(event.identity()),
                CODEC.write(new OriginalPayload(event.original(), event.digest()))};
        int biggest = java.util.Arrays.stream(fragments).mapToInt(bytes -> bytes.length).max().orElseThrow();
        int total = 1 + java.util.Arrays.stream(fragments).mapToInt(bytes -> bytes.length).sum();
        verifyBoundary(new IngressLimits(1, 4096, 2048, 16384), new byte[]{7}, fragments, new byte[]{7, 8}, fragments);
        for (int index = 0; index < fragments.length; index++) {
            var exact = fragments.clone();
            exact[index] = padJson(fragments[index], biggest);
            var over = exact.clone();
            over[index] = padJson(fragments[index], biggest + 1);
            verifyBoundary(new IngressLimits(256, biggest, 2048, 16384), new byte[]{7}, exact, new byte[]{7}, over);
        }
        verifyBoundary(new IngressLimits(256, 4096, 2048, total), new byte[]{7}, fragments, new byte[]{7, 8}, fragments);
    }

    private byte[] padJson(byte[] json, int size) {
        var padded = java.util.Arrays.copyOf(json, size);
        java.util.Arrays.fill(padded, json.length, size, (byte) ' ');
        return padded;
    }

    private void verifyBoundary(IngressLimits limits, byte[] credential, byte[][] fragments,
                                byte[] overCredential, byte[][] overFragments) {
        var calls = new java.util.ArrayList<String>();
        var service = orchestrator(value -> {
            calls.add("authentication");
            return credentials(TERMINAL, TENANT);
        }, (terminal, scope) -> {
            calls.add("authorization");
            return authorization(scope);
        }, (context, event, versions) -> {
            calls.add("source");
            return SourceScopeVerification.MATCHED;
        }, versions -> {
            calls.add("version");
            return VERSIONS.equals(versions);
        }, limits, CLOCK);
        try (var exact = new IngressInput(credential, SCOPE, fragments[0], fragments[1], fragments[2]);
             var over = new IngressInput(overCredential, SCOPE, overFragments[0], overFragments[1], overFragments[2])) {
            rejected(INPUT_LIMIT_EXCEEDED, service.evaluate(over, java.util.Optional.empty()));
            assertTrue(calls.isEmpty(), "Over-limit input must not call downstream stages");
            assertEquals(IsolatedRelation.NO_REFERENCE,
                    assertInstanceOf(IsolatedEvaluation.class, service.evaluate(exact, java.util.Optional.empty())).relation());
            assertEquals(java.util.List.of("authentication", "version", "authorization", "source"), calls);
        }
    }
}
