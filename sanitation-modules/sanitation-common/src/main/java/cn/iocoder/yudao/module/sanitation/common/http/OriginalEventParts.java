package cn.iocoder.yudao.module.sanitation.common.http;

import java.util.Objects;

/**
 * Keeps the original separate from its derived projection and terminal supplement.
 * A transformation reference is descriptive only. Projection and supplement
 * mutability belongs to the caller and cannot change the original.
 */
public record OriginalEventParts<P, A>(OriginalBytes original, P projection, A supplement,
                                       String transformationReference) {

    public OriginalEventParts {
        Objects.requireNonNull(original, "original");
    }
}
