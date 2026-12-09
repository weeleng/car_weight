package cn.iocoder.yudao.module.sanitation.auth.core;

import java.util.Objects;

/** Untrusted requested scope. */
public record AuthorizationRequest(TerminalId terminal, TenantRef tenant, ResourceRef resource, ActionRef action) {
    public AuthorizationRequest {
        Objects.requireNonNull(terminal);
        Objects.requireNonNull(tenant);
        Objects.requireNonNull(resource);
        Objects.requireNonNull(action);
    }
}
