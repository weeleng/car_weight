package cn.iocoder.yudao.module.sanitation.http.codec;

import cn.iocoder.yudao.module.sanitation.common.http.OriginalBytes;
import cn.iocoder.yudao.module.sanitation.common.http.Sha256Digest;

import java.util.Objects;

/** Foundation pair for byte integrity. It carries neither projection nor terminal supplement. */
public record OriginalPayload(OriginalBytes original, Sha256Digest digest) {

    public OriginalPayload {
        Objects.requireNonNull(original, "original");
        if (!Objects.requireNonNull(digest, "digest").matches(original)) {
            throw new JsonCodecException("Original bytes and digest do not match");
        }
    }
}
