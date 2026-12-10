package cn.iocoder.yudao.module.sanitation.auth.core;

import java.time.Instant;

/** Adapter outcome data. The coordinator validates it before granting trust. */
public record AuthorizationVerification(Status status, AuthorizationRequest scope,
                                        AuthorizationVersion version, Instant expiresAt) {
    public enum Status { GRANTED, DENIED, UNAVAILABLE }
}
