package cn.iocoder.yudao.module.sanitation.common.http;

import java.util.Objects;

/** Immutable source identity and original bytes, checked against the supplied digest. */
public record SourceEventOriginal(SourceEventId identity, OriginalBytes original, Sha256Digest digest) {

    public SourceEventOriginal {
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(original, "original");
        if (!Objects.requireNonNull(digest, "digest").matches(original)) {
            throw new IllegalArgumentException("Original bytes and digest do not match");
        }
    }
}
