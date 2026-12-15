package cn.iocoder.yudao.module.sanitation.event.api.message;

public record OriginalIngestedMessage(long tenantId, long sourceEventId, String originalSha256) {
    public static final String TYPE = "ORIGINAL_INGESTED";

    public OriginalIngestedMessage {
        if (tenantId <= 0 || sourceEventId <= 0 || originalSha256 == null
                || !originalSha256.matches("[a-f0-9]{64}")) {
            throw new IllegalArgumentException("Invalid ingest message identity");
        }
    }
}
