package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.AuthenticationSuccess;
import cn.iocoder.yudao.module.sanitation.auth.core.IngressAuthorizer;
import cn.iocoder.yudao.module.sanitation.auth.core.UntrustedCredential;
import cn.iocoder.yudao.module.sanitation.common.http.OriginalBytes;
import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventOriginal;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.Optional;

import static cn.iocoder.yudao.module.sanitation.ingress.core.IngressTestFixtures.*;
import static cn.iocoder.yudao.module.sanitation.ingress.core.VerifiedIngressEvent.TimeStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class VerifiedIngressEventTest {
    private static final ResolvedSourceScope TRUSTED = new ResolvedSourceScope(1, 2, 3, 4, 5, 6, 7);
    private static final String TEST_RULE = "synthetic-signed-millis-test-only";

    @Test
    void fixtureTimeBindsToBytesIdentityDigestAndVersion() {
        // Test-only encoding. The production verifier has no parser for this fixture.
        Instant device = NOW.minusMillis(123);
        byte[] payload = ByteBuffer.allocate(Long.BYTES).putLong(device.toEpochMilli()).array();
        var first = event("1", payload);
        var verified = fixture(first, VERSIONS);
        assertEquals(device, verified.deviceEventTime().orElseThrow());
        assertEquals(NOW, verified.serverObservedAt());
        assertEquals(TEST_RULE, verified.deviceTimeRule().orElseThrow());
        assertEquals(first.identity(), verified.event().identity());
        assertEquals(first.digest(), verified.event().digest());
        payload[7] ^= 1;
        var different = event("2", payload);
        assertNotEquals(verified.deviceEventTime(), fixture(different, VERSIONS).deviceEventTime());
        assertThrows(IllegalArgumentException.class, () ->
                new SourceEventOriginal(first.identity(), OriginalBytes.copyOf(payload), first.digest()));
        assertEquals(device, verified.deviceEventTime().orElseThrow());
        var other = fixture(first, new ProtocolVersions(1, "other-message", VERSIONS.deviceEventVersion()));
        assertEquals(UNSUPPORTED_RULE, other.deviceTimeStatus());
        assertTrue(other.deviceEventTime().isEmpty());
    }

    @Test
    void absentIllegalAndOverflowingTimesNeverFallback() {
        assertEquals(MISSING, fixture(event("1"), VERSIONS).deviceTimeStatus());
        assertEquals(INVALID, fixture(event("2", (byte) 42), VERSIONS).deviceTimeStatus());
        byte[] overflow = ByteBuffer.allocate(Long.BYTES).putLong(Long.MAX_VALUE).array();
        var result = fixture(event("3", overflow), VERSIONS);
        assertEquals(INVALID, result.deviceTimeStatus());
        assertTrue(result.deviceEventTime().isEmpty());
        assertEquals(NOW, result.serverObservedAt());
    }

    @Test
    void actualIngressUsesUnsupportedRuleAndIndependentServerClock() {
        var auth = authenticator(ignored -> credentials(TERMINAL, TENANT));
        var orchestrator = new IngressOrchestrator(auth, CODEC,
                new IngressAuthorizer((terminal, scope) -> authorization(scope), CLOCK),
                (c, e, v) -> SourceScopeVerification.MATCHED, VERSIONS::equals, LIMITS, CLOCK,
                (c, e, v) -> Optional.of(TRUSTED));
        var original = event("4", (byte) 7);
        try (var request = input(SCOPE, original)) {
            assertInstanceOf(IsolatedEvaluation.class, orchestrator.evaluate(request, Optional.empty()));
            var verified = orchestrator.verifyForPersistence(request).event().orElseThrow();
            assertSame(TRUSTED, verified.scope());
            assertEquals(original, verified.event());
            assertEquals(UNSUPPORTED_RULE, verified.deviceTimeStatus());
            assertTrue(verified.deviceEventTime().isEmpty());
            assertTrue(verified.deviceTimeRule().isEmpty());
            assertEquals(NOW, verified.serverObservedAt());
        }
    }

    private static VerifiedIngressEvent fixture(SourceEventOriginal original, ProtocolVersions versions) {
        var fixture = authenticator(ignored -> credentials(TERMINAL, TENANT));
        try (var credential = new UntrustedCredential(new byte[]{1})) {
            var terminal = ((AuthenticationSuccess) fixture.authenticate(credential)).terminal();
            return new VerifiedIngressEvent(original, versions, terminal, TRUSTED, NOW,
                    VerifiedIngressEventTest::parseFixture);
        }
    }

    private static VerifiedIngressEvent.TimeProjection parseFixture(ProtocolVersions versions, byte[] payload) {
        if (!VERSIONS.equals(versions)) return new VerifiedIngressEvent.TimeProjection(UNSUPPORTED_RULE, null, null);
        if (payload.length == 0) return new VerifiedIngressEvent.TimeProjection(MISSING, TEST_RULE, null);
        if (payload.length != Long.BYTES) return new VerifiedIngressEvent.TimeProjection(INVALID, TEST_RULE, null);
        return new VerifiedIngressEvent.TimeProjection(PRESENT, TEST_RULE,
                Instant.ofEpochMilli(ByteBuffer.wrap(payload).getLong()));
    }
}
