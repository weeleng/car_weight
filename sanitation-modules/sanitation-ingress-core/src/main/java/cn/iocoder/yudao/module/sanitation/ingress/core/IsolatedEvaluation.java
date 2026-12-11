package cn.iocoder.yudao.module.sanitation.ingress.core;

import java.util.Objects;

/** Isolated relation without authority to persist, acknowledge or release. */
public final class IsolatedEvaluation implements IngressResult {
    private final IsolatedRelation relation;

    IsolatedEvaluation(IsolatedRelation relation) {
        this.relation = Objects.requireNonNull(relation);
    }

    public IsolatedRelation relation() { return relation; }
}
