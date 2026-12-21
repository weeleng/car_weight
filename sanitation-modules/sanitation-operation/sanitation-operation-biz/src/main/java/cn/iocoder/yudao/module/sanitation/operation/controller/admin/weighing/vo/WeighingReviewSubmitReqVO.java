package cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

public record WeighingReviewSubmitReqVO(long weighingId, int expectedRevision, String requestId,
        Decision decision, String reason, String evidenceRef, BigDecimal reviewedNetWeight, List<Detail> details) {
    public enum Decision {
        CONFIRMED, CORRECTED, EXCLUDED, NEEDS_EVIDENCE;
        public boolean accepted() { return this == CONFIRMED || this == CORRECTED; }
    }

    public enum Action { KEEP, UNRESOLVED, MANUAL }

    public record Detail(long weighingDetailId, BigDecimal reviewedNetWeight, Action attributionAction,
                         Long producerId, Long servicePointId) {}

    public static WeighingReviewSubmitReqVO parse(JsonNode body) {
        fields(body, Set.of("weighingId", "expectedRevision", "requestId", "decision", "reason",
                "evidenceRef", "reviewedNetWeight", "details"));
        var expected = body.path("expectedRevision");
        var token = text(body, "requestId");
        if (!expected.isIntegralNumber() || !expected.canConvertToInt() || expected.intValue() < 0
                || token == null || !token.matches("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")) {
            throw exception(BAD_REQUEST);
        }
        Decision decision = enumeration(Decision.class, text(body, "decision"));
        String reason = trimmed(body, "reason");
        String evidence = trimmed(body, "evidenceRef");
        BigDecimal weight = weight(text(body, "reviewedNetWeight"));
        var details = body.get("details");
        if (reason == null || decision.accepted() && (evidence == null || weight == null
                || details == null || !details.isArray() || details.size() > 2)
                || !decision.accepted() && (weight != null || details != null && !details.isNull())) {
            throw exception(BAD_REQUEST);
        }
        var children = new ArrayList<Detail>();
        if (details != null && details.isArray()) {
            for (var item : details) {
                fields(item, Set.of("weighingDetailId", "reviewedNetWeight", "attributionAction", "producerId", "servicePointId"));
                children.add(new Detail(requiredId(text(item, "weighingDetailId")), weight(text(item, "reviewedNetWeight")),
                        enumeration(Action.class, text(item, "attributionAction")),
                        id(text(item, "producerId")), id(text(item, "servicePointId"))));
            }
        }
        return new WeighingReviewSubmitReqVO(requiredId(text(body, "weighingId")), expected.intValue(), token,
                decision, reason, evidence, weight, List.copyOf(children));
    }

    private static void fields(JsonNode object, Set<String> keys) {
        if (object == null || !object.isObject()) throw exception(BAD_REQUEST);
        object.fieldNames().forEachRemaining(key -> { if (!keys.contains(key)) throw exception(BAD_REQUEST); });
    }

    private static String text(JsonNode object, String key) {
        var field = object.get(key);
        if (field == null || field.isNull()) return null;
        if (!field.isTextual()) throw exception(BAD_REQUEST);
        return field.textValue();
    }

    private static String trimmed(JsonNode object, String key) {
        String value = text(object, key);
        if (value == null) return null;
        value = value.strip();
        if (value.isEmpty()) return null;
        if (value.codePointCount(0, value.length()) > 512 || !StandardCharsets.UTF_8.newEncoder().canEncode(value)) {
            throw exception(BAD_REQUEST);
        }
        return value;
    }

    public static Long id(String value) {
        if (value == null) return null;
        if (!value.matches("[1-9][0-9]{0,18}")) throw exception(BAD_REQUEST);
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw exception(BAD_REQUEST);
        }
    }

    public static long requiredId(String value) {
        Long id = id(value);
        if (id == null) throw exception(BAD_REQUEST);
        return id;
    }

    public static BigDecimal weight(String value) {
        if (value == null) return null;
        if (!value.matches("(0|[1-9][0-9]{0,8})(\\.[0-9]{1,3})?")) throw exception(BAD_REQUEST);
        return new BigDecimal(value).setScale(3, RoundingMode.UNNECESSARY);
    }

    private static <T extends Enum<T>> T enumeration(Class<T> type, String value) {
        if (value == null) throw exception(BAD_REQUEST);
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw exception(BAD_REQUEST);
        }
    }
}
