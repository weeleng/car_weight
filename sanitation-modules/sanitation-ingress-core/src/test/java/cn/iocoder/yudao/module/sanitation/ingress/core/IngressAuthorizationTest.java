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
                rejected(IngressRejectionReason.AUTHORIZATION_DENIED, o.evaluate(request, java.util.Optional.empty()));
            }
            for (IngressAuthorizationVerifier verifier : java.util.List.<IngressAuthorizationVerifier>of(
                    (t,s) -> null, (t,s) -> { throw new IllegalStateException("synthetic"); },
                    (t,s) -> new AuthorizationVerification(AuthorizationVerification.Status.GRANTED,
                            s, new AuthorizationVersion("ref"), NOW),
                    (t,s) -> new AuthorizationVerification(AuthorizationVerification.Status.GRANTED,
                            s, new AuthorizationVersion("ref"), NOW.plusSeconds(61)))) {
                var o = orchestrator(c -> credentials(TERMINAL, TENANT), verifier,
                        (c,e,v) -> fail("Source must not run"), VERSIONS::equals, LIMITS, CLOCK);
                unavailable(IngressRejectionReason.AUTHORIZATION_UNAVAILABLE, o.evaluate(request, java.util.Optional.empty()));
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
        var completion = new java.util.concurrent.atomic.AtomicReference<>(NOW);
        var o = orchestrator(c -> credentials(TERMINAL, TENANT), (t,s) -> authorization(s), (c,e,v) -> {
            time.set(completion.get());
            return SourceScopeVerification.MATCHED;
        }, VERSIONS::equals, LIMITS, clock);
        try (var request = input(SCOPE, event("1", (byte) 7))) {
            completion.set(NOW.plusSeconds(30).minusNanos(1));
            assertEquals(IsolatedRelation.NO_REFERENCE, assertInstanceOf(IsolatedEvaluation.class,
                    o.evaluate(request, java.util.Optional.empty())).relation());
            for (var instant : java.util.List.of(NOW.plusSeconds(30), NOW.plusSeconds(30).plusNanos(1))) {
                time.set(NOW);
                completion.set(instant);
                rejected(IngressRejectionReason.CONTEXT_EXPIRED_OR_MISMATCHED,
                        o.evaluate(request, java.util.Optional.empty()));
            }
        }
    }

    @Test
    void mismatchedRequestsSkipProviderAndExplicitDenialSkipsSource() {
        var event = event("1", (byte) 7);
        var requests = java.util.List.of(
                new AuthorizationRequest(new TerminalId("other"), TENANT, SCOPE.resource(), SCOPE.action()),
                new AuthorizationRequest(TERMINAL, new TenantRef("other"), SCOPE.resource(), SCOPE.action()));
        var providerCalls = new java.util.concurrent.atomic.AtomicInteger();
        var service = orchestrator(c -> credentials(TERMINAL, TENANT), (t,s) -> {
            providerCalls.incrementAndGet();
            return new AuthorizationVerification(AuthorizationVerification.Status.DENIED, null, null, null);
        }, (c,e,v) -> fail("Source must not run"), VERSIONS::equals, LIMITS, CLOCK);
        for (var scope : requests) {
            try (var request = input(scope, event)) {
                rejected(IngressRejectionReason.AUTHORIZATION_DENIED,
                        service.evaluate(request, java.util.Optional.empty()));
                assertEquals(0, providerCalls.get());
            }
        }
        try (var request = input(SCOPE, event)) {
            rejected(IngressRejectionReason.AUTHORIZATION_DENIED,
                    service.evaluate(request, java.util.Optional.empty()));
            assertEquals(1, providerCalls.get());
        }
    }
}
