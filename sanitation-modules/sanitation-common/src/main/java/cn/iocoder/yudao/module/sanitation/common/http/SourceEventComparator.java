package cn.iocoder.yudao.module.sanitation.common.http;

import java.util.Objects;

/** Stateless comparison of validated originals. */
public final class SourceEventComparator {

    private SourceEventComparator() {
    }

    public static SourceEventRelation compare(SourceEventOriginal left, SourceEventOriginal right) {
        Objects.requireNonNull(left, "left");
        Objects.requireNonNull(right, "right");
        if (!left.identity().equals(right.identity())) {
            return SourceEventRelation.DIFFERENT_EVENT_ID;
        }
        return left.original().equals(right.original())
                ? SourceEventRelation.SAME_EVENT_SAME_ORIGINAL
                : SourceEventRelation.SAME_ID_DIFFERENT_ORIGINAL;
    }
}
