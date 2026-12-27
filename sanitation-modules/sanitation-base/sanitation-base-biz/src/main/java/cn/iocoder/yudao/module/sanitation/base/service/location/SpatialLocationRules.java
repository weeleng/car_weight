package cn.iocoder.yudao.module.sanitation.base.service.location;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

public final class SpatialLocationRules {
    private SpatialLocationRules() {}

    public enum ObjectType {
        PRODUCER, SERVICE_POINT;

        public static ObjectType parse(String text) {
            try {
                return valueOf(text);
            } catch (IllegalArgumentException | NullPointerException invalid) {
                throw bad();
            }
        }
    }

    public enum CoordinateSystem {
        WGS84(1), CGCS2000(2), GCJ02(3), BD09(4);
        private final int code;
        CoordinateSystem(int code) { this.code = code; }
        public int code() { return code; }
        public static CoordinateSystem fromCode(Integer value) {
            for (CoordinateSystem item : values()) if (Integer.valueOf(item.code).equals(value)) return item;
            throw new IllegalStateException("Unknown coordinate system code");
        }
    }

    public enum SourceKind {
        MANUAL_COORD(1), MAP_PICK(2);
        private final int code;
        SourceKind(int code) { this.code = code; }
        public int code() { return code; }
        public static SourceKind fromCode(Integer value) {
            for (SourceKind item : values()) if (Integer.valueOf(item.code).equals(value)) return item;
            throw new IllegalStateException("Unknown source kind code");
        }
    }

    public enum SourceProvider {
        FIELD_SURVEY, TIANDITU, AMAP, BAIDU, OTHER
    }

    public record PageArgs(long projectId, ObjectType type, Integer archiveStatus, String name,
                           int pageNo, int pageSize) {}

    public record KeyArgs(long projectId, ObjectType type, long producerId, Long servicePointId) {}

    public record HistoryArgs(KeyArgs key, int pageNo, int pageSize) {}

    public record ResolveArgs(long projectId, List<KeyArgs> objects) {}

    public record SaveArgs(long projectId, ObjectType type, long producerId, Long servicePointId,
                           int expectedVersion, String requestId, String reason, boolean confirmDirect,
                           BigDecimal longitude, BigDecimal latitude, CoordinateSystem coordinateSystem,
                           SourceKind sourceKind, SourceProvider sourceProvider, String sourceReference,
                           BigDecimal accuracyM) {}

    public record WithdrawArgs(long projectId, ObjectType type, long producerId, Long servicePointId,
                               int expectedVersion, String requestId, String reason) {}

    private record PositionArgs(BigDecimal longitude, BigDecimal latitude, CoordinateSystem coordinateSystem,
                                SourceKind sourceKind, SourceProvider sourceProvider, String sourceReference,
                                BigDecimal accuracyM) {}

    private static final Pattern ID = Pattern.compile("[1-9][0-9]{0,18}");
    private static final Pattern UUID = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private static final String ZERO_UUID = "00000000-0000-0000-0000-000000000000";
    private static final BigDecimal MAX_ACCURACY = new BigDecimal("99999999.99");
    private static final Set<String> SAVE_KEYS = Set.of(
            "projectId", "type", "producerId", "servicePointId", "expectedVersion", "requestId",
            "reason", "confirmDirect", "position");
    private static final Set<String> WITHDRAW_KEYS = Set.of(
            "projectId", "type", "producerId", "servicePointId", "expectedVersion", "requestId", "reason");
    private static final Set<String> POSITION_KEYS = Set.of(
            "longitude", "latitude", "coordinateSystem", "sourceKind", "sourceProvider", "sourceReference", "accuracyM");
    private static final Set<String> KEY_KEYS = Set.of("projectId", "type", "producerId", "servicePointId");
    private static final Set<String> PAGE_KEYS = Set.of("projectId", "type", "pageNo", "pageSize", "archiveStatus", "name");
    private static final Set<String> HISTORY_KEYS = Set.of(
            "projectId", "type", "producerId", "servicePointId", "pageNo", "pageSize");

    private static final ObjectMapper STRICT_JSON = new ObjectMapper(
            JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private static final ObjectMapper HASH_JSON = new ObjectMapper();

    public static PageArgs normalizePage(PageArgs input) {
        if (input == null) throw bad();
        positive(input.projectId());
        if (input.type() == null) throw bad();
        if (input.archiveStatus() != null && input.archiveStatus() != 0 && input.archiveStatus() != 1) throw bad();
        page(input.pageNo(), 10000);
        page(input.pageSize(), 100);
        String name = input.name() == null ? null : text(input.name(), 1, 64);
        return new PageArgs(input.projectId(), input.type(), input.archiveStatus(), name, input.pageNo(), input.pageSize());
    }

    public static KeyArgs normalizeKey(KeyArgs input) {
        if (input == null) throw bad();
        positive(input.projectId());
        positive(input.producerId());
        if (input.type() == null) throw bad();
        if (input.type() == ObjectType.PRODUCER && input.servicePointId() != null) throw bad();
        if (input.type() == ObjectType.SERVICE_POINT) {
            if (input.servicePointId() == null) throw bad();
            positive(input.servicePointId());
        }
        return input;
    }

    public static HistoryArgs normalizeHistory(HistoryArgs input) {
        if (input == null) throw bad();
        KeyArgs key = normalizeKey(input.key());
        page(input.pageNo(), 10000);
        page(input.pageSize(), 100);
        return new HistoryArgs(key, input.pageNo(), input.pageSize());
    }

    public static ResolveArgs normalizeResolve(ResolveArgs input) {
        if (input == null) throw bad();
        positive(input.projectId());
        if (input.objects() == null || input.objects().isEmpty() || input.objects().size() > 100) throw bad();
        Set<String> keys = new HashSet<>();
        List<KeyArgs> normalized = new ArrayList<>(input.objects().size());
        for (KeyArgs object : input.objects()) {
            KeyArgs key = normalizeKey(object);
            if (key.projectId() != input.projectId()) throw bad();
            String identity = key.type().name() + "|" + key.producerId() + "|" + key.servicePointId();
            if (!keys.add(identity)) throw bad();
            normalized.add(key);
        }
        return new ResolveArgs(input.projectId(), List.copyOf(normalized));
    }

    public static SaveArgs normalizeSave(SaveArgs input) {
        if (input == null || input.type() == null || input.coordinateSystem() == null
                || input.sourceKind() == null || input.sourceProvider() == null) throw bad();
        positive(input.projectId());
        positive(input.producerId());
        validateServicePoint(input.type(), input.servicePointId());
        if (input.expectedVersion() < 0) throw bad();
        String requestId = requestId(input.requestId());
        String reason = text(input.reason(), 1, 256);
        String reference = reference(input.sourceReference());
        BigDecimal longitude = coordinate(input.longitude(), new BigDecimal("-180"), new BigDecimal("180"));
        BigDecimal latitude = coordinate(input.latitude(), new BigDecimal("-90"), new BigDecimal("90"));
        if (longitude.compareTo(BigDecimal.ZERO) == 0 && latitude.compareTo(BigDecimal.ZERO) == 0) throw bad();
        BigDecimal accuracy = accuracy(input.accuracyM());
        if (input.sourceKind() == SourceKind.MAP_PICK && (
                input.coordinateSystem() != CoordinateSystem.CGCS2000
                        || input.sourceProvider() != SourceProvider.TIANDITU || accuracy != null)) throw bad();
        if (input.type() == ObjectType.PRODUCER && !input.confirmDirect()) throw bad();
        if (input.type() == ObjectType.SERVICE_POINT && input.confirmDirect()) throw bad();
        return new SaveArgs(input.projectId(), input.type(), input.producerId(), input.servicePointId(),
                input.expectedVersion(), requestId, reason, input.confirmDirect(), longitude, latitude,
                input.coordinateSystem(), input.sourceKind(), input.sourceProvider(), reference, accuracy);
    }

    public static WithdrawArgs normalizeWithdraw(WithdrawArgs input) {
        if (input == null || input.type() == null) throw bad();
        positive(input.projectId());
        positive(input.producerId());
        validateServicePoint(input.type(), input.servicePointId());
        if (input.expectedVersion() < 1) throw bad();
        return new WithdrawArgs(input.projectId(), input.type(), input.producerId(), input.servicePointId(),
                input.expectedVersion(), requestId(input.requestId()), text(input.reason(), 1, 256));
    }

    public static SaveArgs parseSave(String raw) {
        JsonNode root = jsonObject(raw, SAVE_KEYS);
        ObjectType type = ObjectType.parse(requiredText(root, "type"));
        long project = idNode(root, "projectId");
        long producer = idNode(root, "producerId");
        Long service = optionalIdNode(root, "servicePointId");
        int expected = versionNode(root, "expectedVersion", 0);
        String requestId = requiredText(root, "requestId");
        String reason = textNode(root, "reason", 1, 256);
        boolean confirm = booleanNode(root, "confirmDirect");
        JsonNode position = objectNode(root, "position", POSITION_KEYS);
        PositionArgs p = parsePosition(position);
        if (type == ObjectType.PRODUCER && service != null) throw bad();
        if (type == ObjectType.SERVICE_POINT && service == null) throw bad();
        if (type == ObjectType.PRODUCER && !confirm) throw bad();
        if (type == ObjectType.SERVICE_POINT && confirm) throw bad();
        return normalizeSave(new SaveArgs(project, type, producer, service, expected, requestId, reason, confirm,
                p.longitude(), p.latitude(), p.coordinateSystem(), p.sourceKind(), p.sourceProvider(),
                p.sourceReference(), p.accuracyM()));
    }

    public static WithdrawArgs parseWithdraw(String raw) {
        JsonNode root = jsonObject(raw, WITHDRAW_KEYS);
        ObjectType type = ObjectType.parse(requiredText(root, "type"));
        long project = idNode(root, "projectId");
        long producer = idNode(root, "producerId");
        Long service = optionalIdNode(root, "servicePointId");
        if (type == ObjectType.PRODUCER && service != null) throw bad();
        if (type == ObjectType.SERVICE_POINT && service == null) throw bad();
        return normalizeWithdraw(new WithdrawArgs(project, type, producer, service,
                versionNode(root, "expectedVersion", 1), requiredText(root, "requestId"),
                textNode(root, "reason", 1, 256)));
    }

    public static ResolveArgs parseResolve(String raw) {
        JsonNode root = jsonObject(raw, Set.of("projectId", "objects"));
        long project = idNode(root, "projectId");
        JsonNode objects = required(root, "objects");
        if (!objects.isArray() || objects.size() < 1 || objects.size() > 100) throw bad();
        List<KeyArgs> keys = new ArrayList<>();
        for (JsonNode object : objects) {
            if (!object.isObject()) throw bad();
            requireKeys(object, Set.of("type", "producerId", "servicePointId"));
            ObjectType type = ObjectType.parse(requiredText(object, "type"));
            long producer = idNode(object, "producerId");
            Long service = optionalIdNode(object, "servicePointId");
            keys.add(new KeyArgs(project, type, producer, service));
        }
        return normalizeResolve(new ResolveArgs(project, keys));
    }

    public static PageArgs parsePageQuery(Map<String, String> params) {
        requireQueryKeys(params, PAGE_KEYS);
        long project = idString(requiredParam(params, "projectId"));
        ObjectType type = ObjectType.parse(requiredParam(params, "type"));
        Integer archive = archiveStatus(params.get("archiveStatus"));
        String name = params.containsKey("name") ? params.get("name") : null;
        int pageNo = pageParam(params.get("pageNo"), 1, 10000);
        int pageSize = pageParam(params.get("pageSize"), 20, 100);
        return normalizePage(new PageArgs(project, type, archive, name, pageNo, pageSize));
    }

    public static KeyArgs parseKeyQuery(Map<String, String> params) {
        requireQueryKeys(params, KEY_KEYS);
        long project = idString(requiredParam(params, "projectId"));
        ObjectType type = ObjectType.parse(requiredParam(params, "type"));
        long producer = idString(requiredParam(params, "producerId"));
        Long service = params.containsKey("servicePointId") ? idString(params.get("servicePointId")) : null;
        return normalizeKey(new KeyArgs(project, type, producer, service));
    }

    public static HistoryArgs parseHistoryQuery(Map<String, String> params) {
        requireQueryKeys(params, HISTORY_KEYS);
        KeyArgs key = parseKeyQuery(withoutPaging(params));
        int pageNo = pageParam(params.get("pageNo"), 1, 10000);
        int pageSize = pageParam(params.get("pageSize"), 20, 100);
        return normalizeHistory(new HistoryArgs(key, pageNo, pageSize));
    }

    public static String digest(SaveArgs input, long actorId) {
        return digest("SAVE", input.type(), input.projectId(), input.producerId(), input.servicePointId(), actorId,
                input.expectedVersion(), input.longitude(), input.latitude(), input.coordinateSystem(),
                input.sourceKind(), input.sourceProvider(), input.sourceReference(), input.accuracyM(),
                input.reason(), input.confirmDirect());
    }

    public static String digest(WithdrawArgs input, long actorId) {
        return digest("WITHDRAW", input.type(), input.projectId(), input.producerId(), input.servicePointId(), actorId,
                input.expectedVersion(), null, null, null, null, null, null, null, input.reason(), null);
    }

    public static String digest(String action, ObjectType type, long projectId, long producerId, Long servicePointId,
                                long actorId, int expectedVersion, BigDecimal longitude, BigDecimal latitude,
                                CoordinateSystem coordinateSystem, SourceKind sourceKind, SourceProvider sourceProvider,
                                String sourceReference, BigDecimal accuracyM, String reason, Boolean confirmDirect) {
        List<Object> canonical = Arrays.asList(
                action, type.name(), Long.toString(projectId), Long.toString(producerId),
                servicePointId == null ? null : Long.toString(servicePointId), Long.toString(actorId),
                expectedVersion,
                longitude == null ? null : longitude.setScale(7).toPlainString(),
                latitude == null ? null : latitude.setScale(7).toPlainString(),
                coordinateSystem == null ? null : coordinateSystem.name(),
                sourceKind == null ? null : sourceKind.name(),
                sourceProvider == null ? null : sourceProvider.name(),
                sourceReference,
                accuracyM == null ? null : accuracyM.setScale(2).toPlainString(),
                reason, confirmDirect);
        try {
            byte[] data = HASH_JSON.writeValueAsString(canonical).getBytes(StandardCharsets.UTF_8);
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (JsonProcessingException | NoSuchAlgorithmException failure) {
            throw new IllegalStateException("Unable to hash spatial location request", failure);
        }
    }

    public static String likePattern(String name) {
        if (name == null) return null;
        return name.replace("|", "||").replace("%", "|%").replace("_", "|_");
    }

    private static PositionArgs parsePosition(JsonNode node) {
        String longitude = requiredText(node, "longitude");
        String latitude = requiredText(node, "latitude");
        CoordinateSystem coordinateSystem = coordinateSystem(requiredText(node, "coordinateSystem"));
        SourceKind sourceKind = sourceKind(requiredText(node, "sourceKind"));
        SourceProvider sourceProvider = sourceProvider(requiredText(node, "sourceProvider"));
        String reference = textNode(node, "sourceReference", 1, 256);
        BigDecimal accuracy = null;
        JsonNode accuracyNode = node.get("accuracyM");
        if (accuracyNode != null && !accuracyNode.isNull()) {
            if (!accuracyNode.isTextual()) throw bad();
            accuracy = decimal(accuracyNode.textValue(), 2, "精度");
        }
        return new PositionArgs(
                decimal(longitude, 7, "经度"), decimal(latitude, 7, "纬度"),
                coordinateSystem, sourceKind, sourceProvider, reference, accuracy);
    }

    private static BigDecimal decimal(String text, int scale, String label) {
        if (text == null || !Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]{1," + scale + "})?").matcher(text).matches()) {
            throw bad();
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException invalid) {
            throw bad();
        }
    }

    private static BigDecimal coordinate(BigDecimal value, BigDecimal min, BigDecimal max) {
        if (value == null || value.scale() > 7) throw bad();
        BigDecimal normalized = value.setScale(7);
        if (normalized.compareTo(min) < 0 || normalized.compareTo(max) > 0) throw bad();
        return normalized;
    }

    private static BigDecimal accuracy(BigDecimal value) {
        if (value == null) return null;
        if (value.scale() > 2 || value.compareTo(BigDecimal.ZERO) <= 0 || value.compareTo(MAX_ACCURACY) > 0) throw bad();
        return value.setScale(2);
    }

    private static void validateServicePoint(ObjectType type, Long servicePointId) {
        if (type == ObjectType.PRODUCER && servicePointId != null) throw bad();
        if (type == ObjectType.SERVICE_POINT) {
            if (servicePointId == null) throw bad();
            positive(servicePointId);
        }
    }

    private static String requestId(String value) {
        if (value == null || !UUID.matcher(value).matches() || ZERO_UUID.equals(value)) throw bad();
        return value;
    }

    private static CoordinateSystem coordinateSystem(String value) {
        try {
            return CoordinateSystem.valueOf(value);
        } catch (IllegalArgumentException invalid) {
            throw bad();
        }
    }

    private static SourceKind sourceKind(String value) {
        try {
            return SourceKind.valueOf(value);
        } catch (IllegalArgumentException invalid) {
            throw bad();
        }
    }

    private static SourceProvider sourceProvider(String value) {
        try {
            return SourceProvider.valueOf(value);
        } catch (IllegalArgumentException invalid) {
            throw bad();
        }
    }

    private static String reference(String value) {
        String result = text(value, 1, 256);
        if (result.contains("://")) throw bad();
        return result;
    }

    private static String text(String value, int min, int max) {
        if (value == null) throw bad();
        String result = value.strip();
        if (result.isEmpty() || result.codePointCount(0, result.length()) < min
                || result.codePointCount(0, result.length()) > max) throw bad();
        for (int i = 0; i < result.length();) {
            int code = result.codePointAt(i);
            if (Character.isISOControl(code)) throw bad();
            i += Character.charCount(code);
        }
        return result;
    }

    private static Integer archiveStatus(String value) {
        if (value == null || value.isBlank()) return 0;
        if ("ALL".equals(value)) return null;
        if ("0".equals(value)) return 0;
        if ("1".equals(value)) return 1;
        throw bad();
    }

    private static int pageParam(String value, int defaultValue, int max) {
        if (value == null) return defaultValue;
        if (!value.matches("[0-9]+")) throw bad();
        try {
            int parsed = Integer.parseInt(value);
            page(parsed, max);
            return parsed;
        } catch (NumberFormatException invalid) {
            throw bad();
        }
    }

    private static void page(int value, int max) {
        if (value < 1 || value > max) throw bad();
    }

    private static void positive(long value) {
        if (value <= 0) throw bad();
    }

    private static long idString(String value) {
        if (value == null || !ID.matcher(value).matches()) throw bad();
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException invalid) {
            throw bad();
        }
    }

    private static long idNode(JsonNode node, String field) {
        return idString(requiredText(node, field));
    }

    private static Long optionalIdNode(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return null;
        if (!value.isTextual()) throw bad();
        return idString(value.textValue());
    }

    private static int versionNode(JsonNode node, String field, int min) {
        JsonNode value = required(node, field);
        if (!value.isIntegralNumber() || !value.canConvertToInt()) throw bad();
        int version = value.intValue();
        if (version < min) throw bad();
        return version;
    }

    private static boolean booleanNode(JsonNode node, String field) {
        JsonNode value = required(node, field);
        if (!value.isBoolean()) throw bad();
        return value.booleanValue();
    }

    private static String textNode(JsonNode node, String field, int min, int max) {
        return text(requiredText(node, field), min, max);
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = required(node, field);
        if (!value.isTextual()) throw bad();
        return value.textValue();
    }

    private static JsonNode required(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) throw bad();
        return value;
    }

    private static JsonNode objectNode(JsonNode node, String field, Set<String> keys) {
        JsonNode value = required(node, field);
        if (!value.isObject()) throw bad();
        requireKeys(value, keys);
        return value;
    }

    private static JsonNode jsonObject(String raw, Set<String> keys) {
        if (raw == null || raw.isBlank()) throw bad();
        try {
            JsonNode root = STRICT_JSON.readTree(raw);
            if (root == null || !root.isObject()) throw bad();
            requireKeys(root, keys);
            return root;
        } catch (JsonProcessingException invalid) {
            throw bad();
        }
    }

    private static void requireKeys(JsonNode node, Set<String> allowed) {
        if (node.size() != allowed.size()) throw bad();
        for (Iterator<String> it = node.fieldNames(); it.hasNext();) {
            if (!allowed.contains(it.next())) throw bad();
        }
    }

    private static void requireQueryKeys(Map<String, String> params, Set<String> allowed) {
        if (params == null) throw bad();
        for (String key : params.keySet()) if (!allowed.contains(key)) throw bad();
    }

    private static String requiredParam(Map<String, String> params, String key) {
        String value = params.get(key);
        if (value == null || value.isEmpty()) throw bad();
        return value;
    }

    private static Map<String, String> withoutPaging(Map<String, String> params) {
        Map<String, String> result = new LinkedHashMap<>();
        for (String key : List.of("projectId", "type", "producerId", "servicePointId")) {
            if (params.containsKey(key)) result.put(key, params.get(key));
        }
        return result;
    }

    private static RuntimeException bad() {
        return exception(BAD_REQUEST);
    }
}
