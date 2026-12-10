package cn.iocoder.yudao.module.sanitation.auth.core;

import java.time.Instant;

/** Adapter outcome data. The coordinator validates it before granting trust. */
public record CredentialVerification(Status status, TerminalId terminal, TenantRef tenant,
                                     CredentialRef credentialRef, Instant authenticatedAt, Instant expiresAt) {
    public enum Status { VERIFIED, REJECTED, UNAVAILABLE }
}
