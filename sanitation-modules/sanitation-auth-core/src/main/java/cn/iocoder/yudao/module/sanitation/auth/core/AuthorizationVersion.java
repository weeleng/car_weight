package cn.iocoder.yudao.module.sanitation.auth.core;

/** Opaque authorization version. */
public record AuthorizationVersion(String value) {

    public AuthorizationVersion {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing AuthorizationVersion");
        }
    }
}
