package cn.iocoder.yudao.module.sanitation.event.service.ingress;

import cn.iocoder.yudao.module.sanitation.common.http.Unsigned64;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Set;

public final class TrackTestEnvelopeParser {
    public static final int MAX_BYTES = 4096;
    private static final Set<String> KEYS = Set.of("alias","epoch","eventSeq","capturedAt","coordinateSystem",
            "fixValid","longitude","latitude","speedKmh","headingDeg","accuracyM");
    private final ObjectMapper json = new ObjectMapper().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public record Identity(String alias, Unsigned64 epoch, Unsigned64 eventSeq) {}

    public Identity identify(byte[] body) {
        if (body == null || body.length == 0 || body.length > MAX_BYTES) throw invalid();
        try {
            var root = json.readTree(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(body)).toString());
            if (root == null || !root.isObject()) throw invalid();
            var fields = root.fieldNames();
            while (fields.hasNext()) if (!KEYS.contains(fields.next())) throw invalid();
            var alias = text(root, "alias");
            if (!alias.matches("[A-Za-z0-9_-]{1,64}")) throw invalid();
            return new Identity(alias, Unsigned64.parse(text(root,"epoch")), Unsigned64.parse(text(root,"eventSeq")));
        } catch (IOException failure) {
            throw invalid();
        }
    }

    private static String text(JsonNode root, String key) {
        var field = root.path(key);
        if (!field.isTextual()) throw invalid();
        return field.textValue();
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Invalid isolated track envelope");
    }
}
