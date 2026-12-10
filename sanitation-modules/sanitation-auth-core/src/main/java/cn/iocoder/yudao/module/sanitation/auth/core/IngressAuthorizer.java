package cn.iocoder.yudao.module.sanitation.auth.core;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/** Verifies one operation against the authenticated subject and exact scope. */
public final class IngressAuthorizer {
    private final IngressAuthorizationVerifier verifier;
    private final Clock clock;

    public IngressAuthorizer(IngressAuthorizationVerifier verifier, Clock clock) {
        this.verifier = Objects.requireNonNull(verifier);
        this.clock = Objects.requireNonNull(clock);
    }

    public AuthorizationResult authorize(AuthenticatedTerminal terminal, AuthorizationRequest request) {
        if (terminal == null || request == null || !terminal.terminal().equals(request.terminal())
                || !terminal.tenant().equals(request.tenant())) {
            return AuthorizationDenied.INSTANCE;
        }
        try {
            if (!terminal.isValidAt(clock.instant())) {
                return AuthorizationDenied.INSTANCE;
            }
            AuthorizationVerification result = verifier.verify(terminal, request);
            Instant now = clock.instant();
            if (!terminal.isValidAt(now)) {
                return AuthorizationDenied.INSTANCE;
            }
            if (result == null || result.status() == null) {
                return AuthorizationUnavailable.INSTANCE;
            }
            if (result.status() != AuthorizationVerification.Status.GRANTED) {
                boolean containsGrant = result.scope() != null || result.version() != null || result.expiresAt() != null;
                return !containsGrant && result.status() == AuthorizationVerification.Status.DENIED
                        ? AuthorizationDenied.INSTANCE : AuthorizationUnavailable.INSTANCE;
            }
            if (!request.equals(result.scope())) {
                return AuthorizationDenied.INSTANCE;
            }
            return new AuthorizationGranted(new TrustedIngressContext(
                    terminal, request, result.version(), now, result.expiresAt()));
        } catch (RuntimeException failure) {
            return AuthorizationUnavailable.INSTANCE;
        }
    }
}
