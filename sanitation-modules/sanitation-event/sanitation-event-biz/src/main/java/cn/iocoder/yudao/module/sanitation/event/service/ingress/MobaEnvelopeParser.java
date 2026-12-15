package cn.iocoder.yudao.module.sanitation.event.service.ingress;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Arrays;

public final class MobaEnvelopeParser {
    private static final byte[] PREFIX = {'B', '8', '8', 'C', ';'};
    private static final int MAX_BYTES = 64 * 1024;
    private final ObjectMapper mapper = new ObjectMapper().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public record Identity(String scaleId, String eventSequence) {}

    public Identity identify(byte[] original) {
        if (original == null || original.length == 0 || original.length > MAX_BYTES) {
            throw new IllegalArgumentException("Unsupported isolated report length");
        }
        int start = Arrays.mismatch(original, 0, Math.min(original.length, PREFIX.length),
                                   PREFIX, 0, PREFIX.length) == -1 ? PREFIX.length : 0;
        try {
            var root = mapper.readTree(original, start, original.length - start);
            var version = root.path("Version");
            var events = root.path("Events");
            if (!version.isIntegralNumber() || !version.canConvertToInt() || version.intValue() != 4
                    || !events.isArray() || events.size() != 1 || !events.get(0).isObject()) {
                throw new IllegalArgumentException("Expected a single isolated MOBA report");
            }
            var event = events.get(0);
            var seq = event.path("EventId");
            var scale = event.path("WeighingInfo").path("ScaleId");
            if (!seq.isIntegralNumber() || seq.bigIntegerValue().signum() < 0
                    || seq.bigIntegerValue().bitLength() > 64 || !scale.isTextual() || scale.textValue().isBlank()) {
                throw new IllegalArgumentException("Invalid report identity");
            }
            return new Identity(scale.textValue(), seq.bigIntegerValue().toString());
        } catch (IOException failure) {
            throw new IllegalArgumentException("Invalid isolated MOBA report");
        }
    }
}
