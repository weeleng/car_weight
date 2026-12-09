package cn.iocoder.yudao.module.sanitation.auth.core;

import java.time.Instant;
import java.util.Objects;

/** Verified terminal attributes, bounded by a half-open time interval. */
public final class AuthenticatedTerminal {
    private final TerminalId terminal;
    private final TenantRef tenant;
    private final CredentialRef credentialRef;
    private final Instant authenticatedAt;
    private final Instant expiresAt;

    AuthenticatedTerminal(TerminalId terminal, TenantRef tenant, CredentialRef credentialRef,
                          Instant authenticatedAt, Instant expiresAt) {
        this.terminal = Objects.requireNonNull(terminal);
        this.tenant = Objects.requireNonNull(tenant);
        this.credentialRef = Objects.requireNonNull(credentialRef);
        this.authenticatedAt = Objects.requireNonNull(authenticatedAt);
        this.expiresAt = Objects.requireNonNull(expiresAt);
        if (!authenticatedAt.isBefore(expiresAt)) {
            throw new IllegalArgumentException("Invalid authentication interval");
        }
    }

    public TerminalId terminal() { return terminal; }
    public TenantRef tenant() { return tenant; }
    public CredentialRef credentialRef() { return credentialRef; }
    public Instant authenticatedAt() { return authenticatedAt; }
    public Instant expiresAt() { return expiresAt; }

    public boolean isValidAt(Instant now) {
        return !now.isBefore(authenticatedAt) && now.isBefore(expiresAt);
    }
}
