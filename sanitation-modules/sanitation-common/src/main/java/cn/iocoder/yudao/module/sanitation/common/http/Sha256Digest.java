package cn.iocoder.yudao.module.sanitation.common.http;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Objects;

/** SHA-256 value. Matching verifies byte integrity, not source authenticity. */
public final class Sha256Digest {

    private static final HexFormat HEX = HexFormat.of();
    private static final int DIGEST_LENGTH = 32;

    private final byte[] bytes;

    private Sha256Digest(byte[] bytes) {
        this.bytes = bytes;
    }

    static Sha256Digest compute(byte[] original) {
        try {
            return new Sha256Digest(MessageDigest.getInstance("SHA-256").digest(original));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Required JDK SHA-256 algorithm unavailable", e);
        }
    }

    /** Parses the internal hexadecimal representation, accepting either case. */
    public static Sha256Digest fromHex(String hex) {
        if (hex == null || hex.length() != DIGEST_LENGTH * 2) {
            throw new IllegalArgumentException("Expected a 32-byte digest in hexadecimal");
        }
        return new Sha256Digest(HEX.parseHex(hex));
    }

    public String hex() {
        return HEX.formatHex(bytes);
    }

    public boolean matches(OriginalBytes original) {
        return MessageDigest.isEqual(bytes, Objects.requireNonNull(original, "original").sha256().bytes);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Sha256Digest digest && Arrays.equals(bytes, digest.bytes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bytes);
    }
}
