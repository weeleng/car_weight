package cn.iocoder.yudao.module.sanitation.auth.core;

/** Tenant reference. */
public record TenantRef(String value) {

    public TenantRef {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing TenantRef");
        }
    }
}
