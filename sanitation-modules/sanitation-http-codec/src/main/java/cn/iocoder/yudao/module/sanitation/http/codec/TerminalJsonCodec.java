package cn.iocoder.yudao.module.sanitation.http.codec;

import cn.iocoder.yudao.module.sanitation.common.http.OffsetTimeCodec;
import cn.iocoder.yudao.module.sanitation.common.http.OriginalBytes;
import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.Sha256Digest;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventId;
import cn.iocoder.yudao.module.sanitation.common.http.Unsigned64;
import cn.iocoder.yudao.module.sanitation.common.http.WeightGrams;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.function.Function;

/** Isolated UTF-8 JSON codec for explicitly supported foundation values. */
public final class TerminalJsonCodec {

    private final JsonMapper mapper = JsonMapper.builder(JsonFactory.builder()
                    .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                    .disable(StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION)
                    .build())
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .addModule(foundationModule())
            .build();

    public <T> T read(byte[] json, Class<T> type) {
        requireSupported(type);
        if (json == null) {
            throw new JsonCodecException("Missing foundation JSON input");
        }
        var decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try (var input = new InputStreamReader(new ByteArrayInputStream(json), decoder)) {
            T result = mapper.readValue(input, type);
            if (result == null) {
                throw new JsonCodecException("JSON null is not a foundation value");
            }
            return result;
        } catch (IOException | IllegalArgumentException | DateTimeException failure) {
            if (failure instanceof JsonCodecException boundaryFailure) {
                throw boundaryFailure;
            }
            throw new JsonCodecException("Invalid foundation JSON");
        }
    }

    public byte[] write(Object value) {
        if (value == null) {
            throw new JsonCodecException("JSON null is not a foundation value");
        }
        requireSupported(value.getClass());
        try {
            return mapper.writeValueAsBytes(value);
        } catch (IOException | IllegalArgumentException | DateTimeException failure) {
            throw new JsonCodecException("Cannot encode foundation JSON");
        }
    }

    private static void requireSupported(Class<?> type) {
        if (type != Unsigned64.class && type != WeightGrams.class && type != OffsetDateTime.class
                && type != OriginalBytes.class && type != Sha256Digest.class && type != OriginalPayload.class
                && type != ProtocolVersions.class && type != SourceEventId.class) {
            throw new JsonCodecException("Unsupported foundation JSON type");
        }
    }

    private static SimpleModule foundationModule() {
        var module = new SimpleModule("terminal-foundation-json");
        textAdapter(module, Unsigned64.class, Unsigned64::decimal, Unsigned64::parse);
        textAdapter(module, OffsetDateTime.class, OffsetTimeCodec::format, OffsetTimeCodec::parse);
        adapter(module, WeightGrams.class, JsonToken.VALUE_NUMBER_INT,
                (value, out) -> out.writeNumber(value.grams()),
                in -> new WeightGrams(Long.parseLong(in.getText())));
        textAdapter(module, OriginalBytes.class, OriginalBytes::base64, OriginalBytes::fromBase64);
        textAdapter(module, Sha256Digest.class, Sha256Digest::hex, TerminalJsonCodec::canonicalDigest);
        adapter(module, OriginalPayload.class, JsonToken.START_OBJECT,
                (value, out) -> {
                    out.writeStartObject();
                    out.writeStringField("original", value.original().base64());
                    out.writeStringField("digest", value.digest().hex());
                    out.writeEndObject();
                }, TerminalJsonCodec::readOriginalPayload);
        adapter(module, ProtocolVersions.class, JsonToken.START_OBJECT,
                (value, out) -> {
                    out.writeStartObject();
                    out.writeNumberField("apiMajor", value.apiMajor());
                    out.writeStringField("messageVersion", value.messageVersion());
                    out.writeStringField("deviceEventVersion", value.deviceEventVersion());
                    out.writeEndObject();
                }, TerminalJsonCodec::readProtocolVersions);
        adapter(module, SourceEventId.class, JsonToken.START_OBJECT,
                (value, out) -> {
                    out.writeStartObject();
                    out.writeStringField("issuer", value.issuer());
                    out.writeStringField("deviceUid", value.deviceUid());
                    out.writeStringField("epoch", value.epoch().decimal());
                    out.writeStringField("eventSeq", value.eventSeq().decimal());
                    out.writeEndObject();
                }, TerminalJsonCodec::readSourceEventId);
        return module;
    }

    private static Sha256Digest canonicalDigest(String text) {
        if (!text.equals(text.toLowerCase(Locale.ROOT))) {
            throw new JsonCodecException("Expected lowercase digest");
        }
        return Sha256Digest.fromHex(text);
    }

    private static OriginalPayload readOriginalPayload(JsonParser in) throws IOException {
        OriginalBytes original = null;
        Sha256Digest digest = null;
        while (in.nextToken() != JsonToken.END_OBJECT) {
            requireToken(in, JsonToken.FIELD_NAME);
            String field = in.currentName();
            in.nextToken();
            switch (field) {
                case "original" -> original = OriginalBytes.fromBase64(requiredText(in));
                case "digest" -> digest = canonicalDigest(requiredText(in));
                default -> throw new JsonCodecException("Unknown foundation JSON field");
            }
        }
        if (original == null || digest == null) {
            throw new JsonCodecException("Missing foundation JSON field");
        }
        return new OriginalPayload(original, digest);
    }

    private static ProtocolVersions readProtocolVersions(JsonParser in) throws IOException {
        Integer apiMajor = null;
        String message = null;
        String device = null;
        while (in.nextToken() != JsonToken.END_OBJECT) {
            requireToken(in, JsonToken.FIELD_NAME);
            String field = in.currentName();
            in.nextToken();
            switch (field) {
                case "apiMajor" -> {
                    requireToken(in, JsonToken.VALUE_NUMBER_INT);
                    apiMajor = Integer.parseInt(in.getText());
                }
                case "messageVersion" -> message = requiredText(in);
                case "deviceEventVersion" -> device = requiredText(in);
                default -> throw new JsonCodecException("Unknown foundation JSON field");
            }
        }
        if (apiMajor == null || message == null || device == null) {
            throw new JsonCodecException("Missing foundation JSON field");
        }
        return new ProtocolVersions(apiMajor, message, device);
    }

    StreamReadConstraints streamReadConstraints() {
        return mapper.getFactory().streamReadConstraints();
    }

    private static SourceEventId readSourceEventId(JsonParser in) throws IOException {
        String issuer = null;
        String deviceUid = null;
        Unsigned64 epoch = null;
        Unsigned64 eventSeq = null;
        while (in.nextToken() != JsonToken.END_OBJECT) {
            requireToken(in, JsonToken.FIELD_NAME);
            String field = in.currentName();
            in.nextToken();
            switch (field) {
                case "issuer" -> issuer = requiredText(in);
                case "deviceUid" -> deviceUid = requiredText(in);
                case "epoch" -> epoch = Unsigned64.parse(requiredText(in));
                case "eventSeq" -> eventSeq = Unsigned64.parse(requiredText(in));
                default -> throw new JsonCodecException("Unknown foundation JSON field");
            }
        }
        if (issuer == null || deviceUid == null || epoch == null || eventSeq == null) {
            throw new JsonCodecException("Missing foundation JSON field");
        }
        return new SourceEventId(issuer, deviceUid, epoch, eventSeq);
    }

    private static String requiredText(JsonParser in) throws IOException {
        requireToken(in, JsonToken.VALUE_STRING);
        return in.getText();
    }

    private static <T> void textAdapter(SimpleModule module, Class<T> type,
                                       Function<T, String> encode, Function<String, T> decode) {
        adapter(module, type, JsonToken.VALUE_STRING, (value, out) -> out.writeString(encode.apply(value)),
                in -> decode.apply(in.getText()));
    }

    private static <T> void adapter(SimpleModule module, Class<T> type, JsonToken token,
                                    Encoder<T> encode, Decoder<T> decode) {
        module.addSerializer(type, new JsonSerializer<T>() {
            @Override
            public void serialize(T value, JsonGenerator out, SerializerProvider provider) throws IOException {
                encode.write(value, out);
            }
        });
        module.addDeserializer(type, new JsonDeserializer<T>() {
            @Override
            public T deserialize(JsonParser in, DeserializationContext context) throws IOException {
                requireToken(in, token);
                return decode.read(in);
            }
        });
    }

    private static void requireToken(JsonParser in, JsonToken token) {
        if (in.hasToken(JsonToken.VALUE_NULL)) {
            throw new JsonCodecException("JSON null is not a foundation value");
        }
        if (!in.hasToken(token)) {
            throw new JsonCodecException("Invalid foundation JSON token");
        }
    }

    @FunctionalInterface
    private interface Encoder<T> {
        void write(T value, JsonGenerator out) throws IOException;
    }

    @FunctionalInterface
    private interface Decoder<T> {
        T read(JsonParser in) throws IOException;
    }
}
