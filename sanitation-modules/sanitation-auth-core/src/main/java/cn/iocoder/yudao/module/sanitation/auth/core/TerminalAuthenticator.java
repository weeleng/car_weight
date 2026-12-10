package cn.iocoder.yudao.module.sanitation.auth.core;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/** Converts adapter data into a bounded authenticated subject. */
public final class TerminalAuthenticator {
    private final CredentialVerifier verifier;
    private final Clock clock;

    public TerminalAuthenticator(CredentialVerifier verifier, Clock clock) {
        this.verifier = Objects.requireNonNull(verifier);
        this.clock = Objects.requireNonNull(clock);
    }

    public AuthenticationResult authenticate(UntrustedCredential credential) {
        if (credential == null) {
            return AuthenticationRejected.INSTANCE;
        }
        try {
            CredentialVerification result = verifier.verify(credential);
            if (result == null || result.status() == null) {
                return AuthenticationUnavailable.INSTANCE;
            }
            if (result.status() != CredentialVerification.Status.VERIFIED) {
                boolean containsClaims = result.terminal() != null || result.tenant() != null
                        || result.credentialRef() != null || result.authenticatedAt() != null
                        || result.expiresAt() != null;
                return !containsClaims && result.status() == CredentialVerification.Status.REJECTED
                        ? AuthenticationRejected.INSTANCE : AuthenticationUnavailable.INSTANCE;
            }
            var subject = new AuthenticatedTerminal(result.terminal(), result.tenant(), result.credentialRef(),
                    result.authenticatedAt(), result.expiresAt());
            Instant now = clock.instant();
            return subject.isValidAt(now) ? new AuthenticationSuccess(subject) : AuthenticationRejected.INSTANCE;
        } catch (RuntimeException failure) {
            return AuthenticationUnavailable.INSTANCE;
        }
    }
}
