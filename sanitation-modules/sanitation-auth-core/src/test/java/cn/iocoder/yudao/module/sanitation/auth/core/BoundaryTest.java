package cn.iocoder.yudao.module.sanitation.auth.core;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class BoundaryTest {

    @Test
    void trustedStateIsFinalAndContainsNoCredential() {
        for (Class<?> type : List.of(AuthenticatedTerminal.class, TrustedIngressContext.class)) {
            assertTrue(Modifier.isFinal(type.getModifiers()));
            assertEquals(0, type.getConstructors().length);
            for (var field : type.getDeclaredFields()) {
                assertTrue(Modifier.isFinal(field.getModifiers()));
                assertNotEquals(byte[].class, field.getType());
                assertNotEquals(UntrustedCredential.class, field.getType());
                assertNotEquals(ThreadLocal.class, field.getType());
            }
            for (var method : type.getMethods()) {
                assertFalse(Modifier.isStatic(method.getModifiers()) && method.getReturnType() == type);
            }
        }
        assertTrue(AuthenticationResult.class.isSealed());
        assertTrue(AuthorizationResult.class.isSealed());
    }

    @Test
    void authenticationDoesNotGrantIfVerifierReturnsAtExpiry() {
        Instant start = Instant.parse("2026-12-09T00:00:00Z");
        Instant deadline = start.plusSeconds(1);
        var time = new AtomicReference<>(start);
        Clock clock = new Clock() {
            public ZoneOffset getZone() { return ZoneOffset.UTC; }
            public Clock withZone(java.time.ZoneId zone) { throw new UnsupportedOperationException(); }
            public Instant instant() { return time.get(); }
        };
        var authenticator = new TerminalAuthenticator(credential -> {
            time.set(deadline);
            return new CredentialVerification(CredentialVerification.Status.VERIFIED,
                    new TerminalId("terminal"), new TenantRef("tenant"), new CredentialRef("ref"),
                    start, deadline);
        }, clock);
        try (var credential = new UntrustedCredential(new byte[]{1})) {
            assertEquals(AuthenticationRejected.INSTANCE, authenticator.authenticate(credential));
        }
        assertEquals(AuthenticationRejected.INSTANCE, authenticator.authenticate(null));
    }
}
