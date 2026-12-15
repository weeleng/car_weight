package cn.iocoder.yudao.module.sanitation.operation.adapter.weighing;

import cn.iocoder.yudao.module.sanitation.operation.model.weighing.*;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/** Projection for the approved isolated v4 sample shape. The original is kept by INGEST. */
public final class MobaWeighingAdapter {
    private static final byte[] PREFIX = {'B', '8', '8', 'C', ';'};
    private static final WeightMeasurement ABSENT = new WeightMeasurement(null, null, null);
    private final ObjectMapper mapper = new ObjectMapper().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    public StandardWeighingEvent project(long sourceEventId, long tenantId, long projectId, long vehicleId,
                                         Instant receivedAt, byte[] raw) {
        if (raw == null || raw.length == 0 || raw.length > 65536) {
            throw new IllegalArgumentException("Unsupported isolated report length");
        }
        int start = Arrays.mismatch(raw, 0, Math.min(raw.length, PREFIX.length),
                                   PREFIX, 0, PREFIX.length) == -1 ? PREFIX.length : 0;
        try {
            var root = mapper.readTree(raw, start, raw.length - start);
            var version = root.path("Version");
            var events = root.path("Events");
            if (!version.isIntegralNumber() || !version.canConvertToInt() || version.intValue() != 4
                    || !events.isArray() || events.size() != 1 || !events.get(0).isObject()) {
                throw new IllegalArgumentException("Unsupported isolated report");
            }
            var event = events.get(0);
            var reported = event.path("WeighingInfo");
            var weight = new WeightMeasurement(grams(reported.path("Gross")), grams(reported.path("Tare")),
                    grams(reported.path("Net")));
            var point = event.path("WayPoint");
            return new StandardWeighingEvent(sourceEventId, tenantId, projectId, vehicleId, null, null,
                    receivedAt, "UNVERIFIED_SOURCE_ZONE", weight, WeighingMode.UNKNOWN, MeasurementStatus.UNVERIFIED,
                    coordinate(point.path("Longitude"), 180), coordinate(point.path("Latitude"), 90), null,
                    opaqueInt(reported.path("Status")), opaqueInt(reported.path("ErrorCode")), "MOBA_V4_ISOLATED",
                    identification(event.path("Identification")));
        } catch (IOException | ArithmeticException failure) {
            throw new IllegalArgumentException("Invalid isolated report projection");
        }
    }

    private static Long grams(JsonNode quantity) {
        if (quantity.isMissingNode() || quantity.isNull()) return null;
        var value = quantity.path("Value");
        var decimals = quantity.path("Decimals");
        if (!value.isIntegralNumber() || !decimals.isIntegralNumber() || !decimals.canConvertToInt()
                || !"kg".equals(quantity.path("Unit").textValue()) || decimals.intValue() < 0
                || decimals.intValue() > 3) {
            throw new IllegalArgumentException("Unsupported reported weight");
        }
        return new BigDecimal(value.bigIntegerValue(), decimals.intValue()).movePointRight(3).longValueExact();
    }

    private static List<BinMeasurement> identification(JsonNode identification) {
        if (identification.isMissingNode() || identification.isNull()) return List.of();
        var value = identification.path("Data").textValue();
        if (value == null || !value.matches("[0-9A-Fa-f]{1,128}")) {
            throw new IllegalArgumentException("Invalid opaque identification");
        }
        // Preserve the reported text, including case and order. The vendor ID type is not resolved.
        return List.of(new BinMeasurement(1, null, null, value.getBytes(StandardCharsets.US_ASCII),
                "REPORTED_UNVERIFIED", null, null, "UNATTRIBUTED", ABSENT));
    }

    private static String opaqueInt(JsonNode value) {
        return value.isIntegralNumber() && value.canConvertToInt() ? Integer.toString(value.intValue()) : null;
    }

    private static BigDecimal coordinate(JsonNode value, int limit) {
        if (!value.isNumber() || value.decimalValue().abs().compareTo(BigDecimal.valueOf(limit)) > 0) return null;
        return value.decimalValue().setScale(7, RoundingMode.UNNECESSARY);
    }
}
