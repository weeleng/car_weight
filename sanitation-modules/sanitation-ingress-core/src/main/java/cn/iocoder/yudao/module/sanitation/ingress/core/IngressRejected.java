package cn.iocoder.yudao.module.sanitation.ingress.core;

import java.util.Objects;

public final class IngressRejected implements IngressResult {
    private final IngressRejectionReason reason;

    IngressRejected(IngressRejectionReason reason) {
        this.reason = Objects.requireNonNull(reason);
    }

    public IngressRejectionReason reason() { return reason; }
}
