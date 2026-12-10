package cn.iocoder.yudao.module.sanitation.auth.core;

/** Resource reference. */
public record ResourceRef(String value) {

    public ResourceRef {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing ResourceRef");
        }
    }
}
