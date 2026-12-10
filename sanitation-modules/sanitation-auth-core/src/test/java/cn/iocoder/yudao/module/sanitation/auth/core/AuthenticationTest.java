package cn.iocoder.yudao.module.sanitation.auth.core;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static cn.iocoder.yudao.module.sanitation.auth.core.CredentialVerification.Status.*;
import static org.junit.jupiter.api.Assertions.*;

class AuthenticationTest {
    private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");
    private static final TerminalId TERMINAL = new TerminalId("terminal");
    private static final TenantRef TENANT = new TenantRef("tenant");
    private static final CredentialRef REF = new CredentialRef("synthetic-ref");

    @Test
    void successOnlyWithinTheVerifiedInterval() {
        var success = assertInstanceOf(AuthenticationSuccess.class, authenticate(
                input -> verified(NOW, NOW.plusSeconds(1))));
        assertEquals(TERMINAL, success.terminal().terminal());
        assertEquals(TENANT, success.terminal().tenant());
        assertEquals(REF, success.terminal().credentialRef());
        assertEquals(AuthenticationRejected.INSTANCE, authenticate(
                input -> verified(NOW.minusSeconds(2), NOW)));
        assertEquals(AuthenticationRejected.INSTANCE, authenticate(
                input -> verified(NOW.minusSeconds(2), NOW.minusSeconds(1))));
        assertEquals(AuthenticationRejected.INSTANCE, authenticate(
                input -> verified(NOW.plusSeconds(1), NOW.plusSeconds(2))));
    }

    @Test
    void declinesRejectsExceptionsAndInconsistentOutcomes() {
        assertEquals(AuthenticationRejected.INSTANCE, authenticate(input ->
                new CredentialVerification(REJECTED, null, null, null, null, null)));
        assertEquals(AuthenticationUnavailable.INSTANCE, authenticate(input ->
                new CredentialVerification(UNAVAILABLE, null, null, null, null, null)));
        assertEquals(AuthenticationUnavailable.INSTANCE, authenticate(input -> null));
        assertEquals(AuthenticationUnavailable.INSTANCE, authenticate(input -> {
            throw new IllegalStateException("synthetic confidential diagnostic");
        }));
        for (CredentialVerification result : List.of(
                new CredentialVerification(null, TERMINAL, TENANT, REF, NOW, NOW.plusSeconds(1)),
                new CredentialVerification(REJECTED, TERMINAL, TENANT, REF, NOW, NOW.plusSeconds(1)),
                new CredentialVerification(VERIFIED, null, TENANT, REF, NOW, NOW.plusSeconds(1)),
                new CredentialVerification(VERIFIED, TERMINAL, null, REF, NOW, NOW.plusSeconds(1)),
                new CredentialVerification(VERIFIED, TERMINAL, TENANT, null, NOW, NOW.plusSeconds(1)),
                new CredentialVerification(VERIFIED, TERMINAL, TENANT, REF, NOW, null),
                verified(NOW, NOW))) {
            assertEquals(AuthenticationUnavailable.INSTANCE, authenticate(input -> result));
        }
    }

    @Test
    void verifiedDataAndSuccessCannotBePubliclyConstructedAsTrustedSubjects() {
        assertEquals(0, AuthenticatedTerminal.class.getConstructors().length);
        assertEquals(0, AuthenticationSuccess.class.getConstructors().length);
        assertFalse(AuthenticatedTerminal.class.isAssignableFrom(CredentialVerification.class));
        assertThrows(NullPointerException.class, () -> new AuthenticationSuccess(null));
    }

    private static AuthenticationResult authenticate(CredentialVerifier verifier) {
        try (var credential = new UntrustedCredential(new byte[] {1})) {
            return new TerminalAuthenticator(verifier, Clock.fixed(NOW, ZoneOffset.UTC)).authenticate(credential);
        }
    }

    private static CredentialVerification verified(Instant from, Instant until) {
        return new CredentialVerification(VERIFIED, TERMINAL, TENANT, REF, from, until);
    }
}
