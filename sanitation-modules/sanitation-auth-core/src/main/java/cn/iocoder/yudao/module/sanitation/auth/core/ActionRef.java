package cn.iocoder.yudao.module.sanitation.auth.core;

/** Operation reference. */
public record ActionRef(String value) {

    public ActionRef {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing ActionRef");
        }
    }
}
