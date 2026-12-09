package cn.iocoder.yudao.module.sanitation.common.http;

/** Independent version declarations. This type has no support or fallback policy. */
public record ProtocolVersions(int apiMajor, String messageVersion, String deviceEventVersion) {

    public ProtocolVersions {
        if (apiMajor < 0) {
            throw new IllegalArgumentException("API major version cannot be negative");
        }
        if (messageVersion == null || messageVersion.isBlank()) {
            throw new IllegalArgumentException("Message version must be declared");
        }
        if (deviceEventVersion == null || deviceEventVersion.isBlank()) {
            throw new IllegalArgumentException("Device event version must be declared");
        }
    }
}
