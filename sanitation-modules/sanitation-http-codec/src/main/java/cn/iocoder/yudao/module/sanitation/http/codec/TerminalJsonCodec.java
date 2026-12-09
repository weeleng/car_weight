package cn.iocoder.yudao.module.sanitation.http.codec;

import cn.iocoder.yudao.module.sanitation.common.http.OffsetTimeCodec;
import cn.iocoder.yudao.module.sanitation.common.http.Unsigned64;
import cn.iocoder.yudao.module.sanitation.common.http.WeightGrams;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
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
import java.time.OffsetDateTime;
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
        var decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try (var input = new InputStreamReader(new ByteArrayInputStream(json), decoder)) {
            T result = mapper.readValue(input, type);
            if (result == null) {
                throw new JsonCodecException("JSON null is not a foundation value");
            }
            return result;
        } catch (IOException | IllegalArgumentException | java.time.DateTimeException failure) {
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
        } catch (IOException | IllegalArgumentException | java.time.DateTimeException failure) {
            throw new JsonCodecException("Cannot encode foundation JSON");
        }
    }

    private static void requireSupported(Class<?> type) {
        if (type != Unsigned64.class && type != WeightGrams.class && type != OffsetDateTime.class) {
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
        return module;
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
