package cn.iocoder.yudao.module.sanitation.auth.core;

import java.util.Objects;

public final class AuthorizationGranted implements AuthorizationResult {
    private final TrustedIngressContext context;

    AuthorizationGranted(TrustedIngressContext context) {
        this.context = Objects.requireNonNull(context);
    }

    public TrustedIngressContext context() {
        return context;
    }
}
