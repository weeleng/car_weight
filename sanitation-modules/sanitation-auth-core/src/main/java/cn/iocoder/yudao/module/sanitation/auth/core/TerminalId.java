package cn.iocoder.yudao.module.sanitation.auth.core;

/** Uploading terminal identity. */
public record TerminalId(String value) {

    public TerminalId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing TerminalId");
        }
    }
}
