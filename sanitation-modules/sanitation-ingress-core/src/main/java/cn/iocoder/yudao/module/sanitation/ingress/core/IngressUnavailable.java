package cn.iocoder.yudao.module.sanitation.ingress.core;

import java.util.Objects;

public final class IngressUnavailable implements IngressResult {
    private final IngressRejectionReason reason;

    IngressUnavailable(IngressRejectionReason reason) {
        this.reason = Objects.requireNonNull(reason);
    }

    public IngressRejectionReason reason() { return reason; }
}
