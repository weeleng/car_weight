package cn.iocoder.yudao.module.sanitation.ingress.core;

import java.util.Objects;
import java.util.Optional;

/** Only the ingress module can issue a verified persistence result. */
public final class PersistenceVerificationResult {
    private final VerifiedIngressEvent event;
    private final IngressResult refusal;

    private PersistenceVerificationResult(VerifiedIngressEvent event, IngressResult refusal) {
        this.event = event;
        this.refusal = refusal;
    }

    static PersistenceVerificationResult verified(VerifiedIngressEvent event) {
        return new PersistenceVerificationResult(Objects.requireNonNull(event), null);
    }

    static PersistenceVerificationResult refused(IngressResult refusal) {
        return new PersistenceVerificationResult(null, Objects.requireNonNull(refusal));
    }

    public Optional<VerifiedIngressEvent> event() { return Optional.ofNullable(event); }
    public Optional<IngressResult> refusal() { return Optional.ofNullable(refusal); }
}
