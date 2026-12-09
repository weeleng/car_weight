package cn.iocoder.yudao.module.sanitation.auth.core;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static cn.iocoder.yudao.module.sanitation.auth.core.AuthorizationVerification.Status.*;
import static org.junit.jupiter.api.Assertions.*;

class AuthorizationTest {
    private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");
    private static final Instant UNTIL = NOW.plusSeconds(10);
    private static final TerminalId TERMINAL = new TerminalId("terminal");
    private static final TenantRef TENANT = new TenantRef("tenant");
    private static final AuthorizationRequest SCOPE =
            new AuthorizationRequest(TERMINAL, TENANT, new ResourceRef("r"), new ActionRef("write"));
    private static final AuthenticatedTerminal SUBJECT =
            new AuthenticatedTerminal(TERMINAL, TENANT, new CredentialRef("ref"), NOW, UNTIL);

    @Test
    void exactScopeAndAllTimeBoundaries() {
        Instant expires = NOW.plusSeconds(1);
        var context = assertInstanceOf(AuthorizationGranted.class,
                authorizer((subject, scope) -> grant(scope, expires)).authorize(SUBJECT, SCOPE)).context();
        assertTrue(context.permits(SCOPE, NOW));
        assertFalse(context.permits(SCOPE, expires));
        assertFalse(context.permits(SCOPE, expires.plusNanos(1)));
        for (var scope : otherScopes()) {
            assertFalse(context.permits(scope, NOW));
            assertEquals(AuthorizationDenied.INSTANCE,
                    authorizer((subject, request) -> grant(scope, expires)).authorize(SUBJECT, SCOPE));
        }
        assertEquals(AuthorizationUnavailable.INSTANCE,
                authorizer((subject, scope) -> grant(scope, UNTIL.plusNanos(1))).authorize(SUBJECT, SCOPE));
    }

    @Test
    void rejectsAbsentExpiredOrUnmatchedSubjectsBeforeVerifier() {
        var authorizer = new IngressAuthorizer((subject, scope) -> fail("Verifier must not be called"),
                Clock.fixed(UNTIL, ZoneOffset.UTC));
        assertEquals(AuthorizationDenied.INSTANCE, authorizer.authorize(null, SCOPE));
        assertEquals(AuthorizationDenied.INSTANCE, authorizer.authorize(SUBJECT, SCOPE));
        var matchingClock = authorizer((subject, scope) -> fail("Verifier must not be called"));
        assertEquals(AuthorizationDenied.INSTANCE, matchingClock.authorize(SUBJECT, otherScopes().get(0)));
        assertEquals(AuthorizationDenied.INSTANCE, matchingClock.authorize(SUBJECT, otherScopes().get(1)));
    }

    @Test
    void verifierFailureOrIncompleteDataDoesNotGrantAccess() {
        assertEquals(AuthorizationDenied.INSTANCE, authorizer((s, r) ->
                new AuthorizationVerification(DENIED, null, null, null)).authorize(SUBJECT, SCOPE));
        assertEquals(AuthorizationUnavailable.INSTANCE, authorizer((s, r) ->
                new AuthorizationVerification(UNAVAILABLE, null, null, null)).authorize(SUBJECT, SCOPE));
        assertEquals(AuthorizationUnavailable.INSTANCE, authorizer((s, r) ->
                new AuthorizationVerification(GRANTED, r, null, UNTIL)).authorize(SUBJECT, SCOPE));
        assertEquals(AuthorizationUnavailable.INSTANCE, authorizer((s, r) ->
                new AuthorizationVerification(DENIED, r, null, UNTIL)).authorize(SUBJECT, SCOPE));
        assertEquals(AuthorizationUnavailable.INSTANCE, authorizer((s, r) -> null).authorize(SUBJECT, SCOPE));
        assertEquals(AuthorizationUnavailable.INSTANCE, authorizer((s, r) -> {
            throw new IllegalStateException("synthetic diagnostic");
        }).authorize(SUBJECT, SCOPE));
    }

    @Test
    void rechecksClockAfterVerification() {
        var time = new AtomicReference<>(NOW);
        Clock clock = new Clock() {
            public ZoneOffset getZone() { return ZoneOffset.UTC; }
            public Clock withZone(java.time.ZoneId zone) { throw new UnsupportedOperationException(); }
            public Instant instant() { return time.get(); }
        };
        var authorizer = new IngressAuthorizer((s, r) -> {
            time.set(UNTIL);
            return grant(r, UNTIL);
        }, clock);
        assertEquals(AuthorizationDenied.INSTANCE, authorizer.authorize(SUBJECT, SCOPE));
    }

    @Test
    void trustedContextAndSuccessHaveNoPublicConstructor() {
        assertEquals(0, TrustedIngressContext.class.getConstructors().length);
        assertEquals(0, AuthorizationGranted.class.getConstructors().length);
        assertFalse(TrustedIngressContext.class.isAssignableFrom(AuthorizationVerification.class));
        assertThrows(NullPointerException.class, () -> new AuthorizationGranted(null));
    }

    private static List<AuthorizationRequest> otherScopes() {
        return List.of(new AuthorizationRequest(new TerminalId("other"), TENANT, SCOPE.resource(), SCOPE.action()),
                new AuthorizationRequest(TERMINAL, new TenantRef("other"), SCOPE.resource(), SCOPE.action()),
                new AuthorizationRequest(TERMINAL, TENANT, new ResourceRef("other"), SCOPE.action()),
                new AuthorizationRequest(TERMINAL, TENANT, SCOPE.resource(), new ActionRef("other")));
    }

    private static IngressAuthorizer authorizer(IngressAuthorizationVerifier verifier) {
        return new IngressAuthorizer(verifier, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static AuthorizationVerification grant(AuthorizationRequest scope, Instant expires) {
        return new AuthorizationVerification(GRANTED, scope, new AuthorizationVersion("v"), expires);
    }
}
