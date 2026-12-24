package cn.iocoder.yudao.module.sanitation.event.api.message;

public final class TrackIngestRoute {
    public static final String ROUTING_KEY = "original.track.ingested";
    public static final String QUEUE = "sanitation.eng20.track";
    public static final String DEAD_EXCHANGE = "sanitation.eng20.ingest.dead";
    public static final String DEAD_QUEUE = "sanitation.eng20.track.dead";

    private TrackIngestRoute() {}

    public static int sourceKind(String issuer) {
        if (issuer == null) return -1;
        return switch (issuer) {
            case "TRACK-TEST-BOARD" -> 0;
            case "TRACK-TEST-ANDROID" -> 1;
            case "TRACK-TEST-PDA" -> 2;
            default -> -1;
        };
    }
}
