package cn.iocoder.yudao.module.sanitation.auth.core;

import java.time.Instant;
import java.util.Objects;

/** Immutable authorization for one exact scope and bounded time interval. */
public final class TrustedIngressContext {
    private final AuthenticatedTerminal terminal;
    private final AuthorizationRequest scope;
    private final AuthorizationVersion version;
    private final Instant authorizedAt;
    private final Instant expiresAt;

    TrustedIngressContext(AuthenticatedTerminal terminal, AuthorizationRequest scope, AuthorizationVersion version,
                          Instant authorizedAt, Instant expiresAt) {
        this.terminal = Objects.requireNonNull(terminal);
        this.scope = Objects.requireNonNull(scope);
        this.version = Objects.requireNonNull(version);
        this.authorizedAt = Objects.requireNonNull(authorizedAt);
        this.expiresAt = Objects.requireNonNull(expiresAt);
        if (!terminal.terminal().equals(scope.terminal()) || !terminal.tenant().equals(scope.tenant())
                || !terminal.isValidAt(authorizedAt) || !authorizedAt.isBefore(expiresAt)
                || expiresAt.isAfter(terminal.expiresAt())) {
            throw new IllegalArgumentException("Invalid authorization scope or interval");
        }
    }

    public AuthenticatedTerminal terminal() { return terminal; }
    public AuthorizationRequest scope() { return scope; }
    public AuthorizationVersion version() { return version; }
    public Instant expiresAt() { return expiresAt; }

    public boolean permits(AuthorizationRequest requested, Instant now) {
        return scope.equals(requested) && !now.isBefore(authorizedAt)
                && now.isBefore(expiresAt) && terminal.isValidAt(now);
    }
}
