package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.*;
import org.junit.jupiter.api.Test;

import static cn.iocoder.yudao.module.sanitation.ingress.core.IngressTestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IngressAuthorizationTest {
    @Test
    void verifiedSubjectStillNeedsExactScope() {
        try (var credential = new UntrustedCredential(new byte[]{7})) {
            var subject = assertInstanceOf(AuthenticationSuccess.class,
                    authenticator(value -> credentials(TERMINAL, TENANT)).authenticate(credential)).terminal();
            var authorizer = new IngressAuthorizer((terminal, scope) -> authorization(scope), CLOCK);
            assertInstanceOf(AuthorizationGranted.class, authorizer.authorize(subject, SCOPE));
            var differentTenant = new AuthorizationRequest(TERMINAL, new TenantRef("other"), SCOPE.resource(), SCOPE.action());
            assertEquals(AuthorizationDenied.INSTANCE, authorizer.authorize(subject, differentTenant));
        }
    }

    @Test
    void deniesDifferentBoundScopesAndMalformedAdapterResults() {
        var event = event("1", (byte) 7);
        var alternatives = java.util.List.of(
                new AuthorizationRequest(new TerminalId("other"), TENANT, SCOPE.resource(), SCOPE.action()),
                new AuthorizationRequest(TERMINAL, new TenantRef("other"), SCOPE.resource(), SCOPE.action()),
                new AuthorizationRequest(TERMINAL, TENANT, new ResourceRef("other"), SCOPE.action()),
                new AuthorizationRequest(TERMINAL, TENANT, SCOPE.resource(), new ActionRef("other")));
        try (var request = input(SCOPE, event)) {
            for (var other : alternatives) {
                var o = orchestrator(c -> credentials(TERMINAL, TENANT), (t,s) -> authorization(other),
                        (c,e,v) -> fail("Source must not run"), VERSIONS::equals, LIMITS, CLOCK);
                assertEquals(IngressRejectionReason.AUTHORIZATION_DENIED, reason(o.evaluate(request, java.util.Optional.empty())));
            }
            for (IngressAuthorizationVerifier verifier : java.util.List.<IngressAuthorizationVerifier>of(
                    (t,s) -> null, (t,s) -> { throw new IllegalStateException("synthetic"); },
                    (t,s) -> new AuthorizationVerification(AuthorizationVerification.Status.GRANTED,
                            s, new AuthorizationVersion("ref"), NOW))) {
                var o = orchestrator(c -> credentials(TERMINAL, TENANT), verifier,
                        (c,e,v) -> fail("Source must not run"), VERSIONS::equals, LIMITS, CLOCK);
                assertEquals(IngressRejectionReason.AUTHORIZATION_UNAVAILABLE, reason(o.evaluate(request, java.util.Optional.empty())));
            }
        }
    }

    @Test
    void repeatsExactScopeAndTimeCheckBeforeReturning() {
        var time = new java.util.concurrent.atomic.AtomicReference<>(NOW);
        java.time.Clock clock = new java.time.Clock() {
            public java.time.ZoneId getZone() { return java.time.ZoneOffset.UTC; }
            public java.time.Clock withZone(java.time.ZoneId zone) { throw new UnsupportedOperationException(); }
            public java.time.Instant instant() { return time.get(); }
        };
        var o = orchestrator(c -> credentials(TERMINAL, TENANT), (t,s) -> authorization(s), (c,e,v) -> {
            time.set(NOW.plusSeconds(30));
            return SourceScopeVerification.MATCHED;
        }, VERSIONS::equals, LIMITS, clock);
        try (var request = input(SCOPE, event("1", (byte) 7))) {
            assertEquals(IngressRejectionReason.CONTEXT_EXPIRED_OR_MISMATCHED,
                    reason(o.evaluate(request, java.util.Optional.empty())));
        }
    }
}
