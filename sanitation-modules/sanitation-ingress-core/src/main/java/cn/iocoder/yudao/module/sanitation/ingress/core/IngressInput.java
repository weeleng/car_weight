package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.AuthorizationRequest;
import cn.iocoder.yudao.module.sanitation.auth.core.UntrustedCredential;

import java.util.Arrays;

/** Caller-owned input. Evaluation and close serialize on this input's monitor. */
public final class IngressInput implements AutoCloseable {
    private final byte[] credential;
    private final AuthorizationRequest scope;
    private final byte[] versions;
    private final byte[] identity;
    private final byte[] original;
    private boolean closed;

    public IngressInput(byte[] credentialBytes, AuthorizationRequest requestedScope,
                        byte[] versionsJson, byte[] sourceEventIdJson, byte[] originalPayloadJson) {
        credential = copy(credentialBytes);
        scope = requestedScope;
        versions = copy(versionsJson);
        identity = copy(sourceEventIdJson);
        original = copy(originalPayloadJson);
    }

    @Override
    public synchronized void close() {
        if (credential != null) {
            Arrays.fill(credential, (byte) 0);
        }
        closed = true;
    }

    @Override
    public String toString() {
        return "IngressInput[redacted]";
    }

    boolean closed() { return closed; }
    AuthorizationRequest scope() { return scope; }
    byte[] versions() { return copy(versions); }
    byte[] identity() { return copy(identity); }
    byte[] original() { return copy(original); }

    boolean complete() {
        return scope != null && present(credential) && present(versions) && present(identity) && present(original);
    }

    boolean fits(IngressLimits limits) {
        return credential.length <= limits.maxCredentialBytes() && versions.length <= limits.maxJsonFragmentBytes()
                && identity.length <= limits.maxJsonFragmentBytes() && original.length <= limits.maxJsonFragmentBytes()
                && (long) credential.length + versions.length + identity.length + original.length <= limits.maxTotalInputBytes();
    }

    UntrustedCredential openCredential() {
        if (closed) {
            throw new IllegalStateException("Ingress input closed");
        }
        return new UntrustedCredential(credential);
    }

    private static boolean present(byte[] bytes) { return bytes != null && bytes.length != 0; }
    private static byte[] copy(byte[] bytes) { return bytes == null ? null : bytes.clone(); }
}
