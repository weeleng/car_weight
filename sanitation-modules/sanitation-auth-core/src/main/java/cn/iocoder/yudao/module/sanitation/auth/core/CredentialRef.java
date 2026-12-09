package cn.iocoder.yudao.module.sanitation.auth.core;

/** Non-secret credential reference supplied by a trusted verifier. */
public record CredentialRef(String value) {

    public CredentialRef {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing CredentialRef");
        }
    }
}
