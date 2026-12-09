package cn.iocoder.yudao.module.sanitation.auth.core;

import java.util.Arrays;

/**
 * Owns a private copy of untrusted input. The caller closes this object and
 * clears copies it receives. Close clears the owned array only.
 */
public final class UntrustedCredential implements AutoCloseable {

    private final byte[] bytes;
    private boolean closed;

    public UntrustedCredential(byte[] input) {
        if (input == null || input.length == 0) {
            throw new IllegalArgumentException("Missing credential input");
        }
        bytes = input.clone();
    }

    public synchronized byte[] copyBytes() {
        if (closed) {
            throw new IllegalStateException("Credential input is closed");
        }
        return bytes.clone();
    }

    @Override
    public synchronized void close() {
        Arrays.fill(bytes, (byte) 0);
        closed = true;
    }

    @Override
    public String toString() {
        return "UntrustedCredential[redacted]";
    }
}
