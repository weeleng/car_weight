package cn.iocoder.yudao.module.sanitation.common.http;

import java.util.Arrays;
import java.util.Base64;
import java.util.Objects;

/** Immutable original bytes, independent of parsing, persistence and provenance. */
public final class OriginalBytes {

    private final byte[] bytes;

    private OriginalBytes(byte[] bytes) {
        this.bytes = bytes;
    }

    public static OriginalBytes copyOf(byte[] bytes) {
        return new OriginalBytes(Objects.requireNonNull(bytes, "bytes").clone());
    }

    /**
     * Accepts canonical standard Base64 (including padding when needed).
     * No event size or nonempty policy is imposed by this codec.
     */
    public static OriginalBytes fromBase64(String encoded) {
        byte[] decoded = Base64.getDecoder().decode(Objects.requireNonNull(encoded, "encoded"));
        OriginalBytes original = new OriginalBytes(decoded);
        if (!original.base64().equals(encoded)) {
            throw new IllegalArgumentException("Expected canonical standard Base64");
        }
        return original;
    }

    public byte[] copyBytes() {
        return bytes.clone();
    }

    public String base64() {
        return Base64.getEncoder().encodeToString(bytes);
    }

    public Sha256Digest sha256() {
        return Sha256Digest.compute(bytes);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof OriginalBytes original && Arrays.equals(bytes, original.bytes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bytes);
    }
}
