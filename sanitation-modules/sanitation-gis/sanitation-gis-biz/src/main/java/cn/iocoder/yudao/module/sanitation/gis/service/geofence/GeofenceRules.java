package cn.iocoder.yudao.module.sanitation.gis.service.geofence;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

public final class GeofenceRules {
    private GeofenceRules() {}

    public enum AreaType {
        SERVICE_AREA(1), OPERATION_AREA(2);
        private final int code;
        AreaType(int code) { this.code = code; }
        public int code() { return code; }
        public static AreaType fromCode(Integer value) {
            for (AreaType item : values()) if (Integer.valueOf(item.code).equals(value)) return item;
            throw new IllegalStateException("Unknown geofence area type");
        }
        public static AreaType parse(String value) {
            try {
                return valueOf(value);
            } catch (IllegalArgumentException | NullPointerException invalid) {
                throw bad();
            }
        }
    }

    public enum AreaStatus {
        ENABLED(1), DISABLED(2);
        private final int code;
        AreaStatus(int code) { this.code = code; }
        public int code() { return code; }
        public static AreaStatus fromCode(Integer value) {
            for (AreaStatus item : values()) if (Integer.valueOf(item.code).equals(value)) return item;
            throw new IllegalStateException("Unknown geofence area status");
        }
        public static AreaStatus parse(String value) {
            try {
                return valueOf(value);
            } catch (IllegalArgumentException | NullPointerException invalid) {
                throw bad();
            }
        }
    }

    public enum ActionType {
        CREATE(1), REVISE(2), DISABLE(3), ENABLE(4);
        private final int code;
        ActionType(int code) { this.code = code; }
        public int code() { return code; }
        public static ActionType fromCode(Integer value) {
            for (ActionType item : values()) if (Integer.valueOf(item.code).equals(value)) return item;
            throw new IllegalStateException("Unknown geofence action");
        }
    }

    public enum CoordinateSystem {
        WGS84(1), CGCS2000(2);
        private final int code;
        CoordinateSystem(int code) { this.code = code; }
        public int code() { return code; }
        public static CoordinateSystem fromCode(Integer value) {
            for (CoordinateSystem item : values()) if (Integer.valueOf(item.code).equals(value)) return item;
            throw new IllegalStateException("Unknown geofence coordinate system");
        }
        public static CoordinateSystem parse(String value) {
            try {
                return valueOf(value);
            } catch (IllegalArgumentException | NullPointerException invalid) {
                throw bad();
            }
        }
    }

    public enum SourceProvider {
        FIELD_SURVEY, PROJECT_DOCUMENT, OTHER;
        public static SourceProvider parse(String value) {
            try {
                return valueOf(value);
            } catch (IllegalArgumentException | NullPointerException invalid) {
                throw bad();
            }
        }
    }

    public enum ObjectType {
        PRODUCER, SERVICE_POINT;
        public static ObjectType parse(String value) {
            try {
                return valueOf(value);
            } catch (IllegalArgumentException | NullPointerException invalid) {
                throw bad();
            }
        }
    }

    public enum ExecutionMode {
        VEHICLE, TASK;
        public static ExecutionMode parse(String value) {
            try {
                return valueOf(value);
            } catch (IllegalArgumentException | NullPointerException invalid) {
                throw bad();
            }
        }
    }

    public enum ExecutionTimeBasis {
        EXPLICIT, ACTUAL, PLANNED;
        public static ExecutionTimeBasis parse(String value) {
            try {
                return valueOf(value);
            } catch (IllegalArgumentException | NullPointerException invalid) {
                throw bad();
            }
        }
    }

    public record PageQuery(long projectId, AreaType areaType, AreaStatus areaStatus, String name,
                            int pageNo, int pageSize) {}

    public record Key(long projectId, long geofenceId) {}

    public record VersionKey(long projectId, long geofenceId, int version) {}

    public record HistoryQuery(Key key, int pageNo, int pageSize) {}

    public record Shape(String name, CoordinateSystem coordinateSystem, GeofenceGeometry.Polygon polygon,
                        SourceProvider sourceProvider, String sourceReference) {}

    public record CreateCommand(long projectId, String code, AreaType areaType, int expectedVersion,
                                String requestId, String reason, Shape shape) {}

    public record ReviseCommand(long projectId, long geofenceId, int expectedVersion, String requestId,
                                String reason, Shape shape) {}

    public record StatusCommand(long projectId, long geofenceId, int expectedVersion, String requestId,
                                String reason, ActionType action) {}

    public record VerifyLatestCommand(VersionKey key, long vehicleId) {}

    public record VerifyHistoryCommand(VersionKey key, long vehicleId, LocalDateTime from, LocalDateTime to,
                                       String cursor, int limit) {}

    public record VerifyLocationCommand(VersionKey key, ObjectType type, long producerId, Long servicePointId) {}

    public record ExecutionReviewCommand(ExecutionMode mode, long projectId, long vehicleId, long geofenceId,
                                         LocalDateTime from, LocalDateTime to, ExecutionTimeBasis timeBasis,
                                         Long taskId, Integer taskVersion) {}

    private static final Pattern ID = Pattern.compile("[1-9][0-9]{0,18}");
    private static final Pattern CODE = Pattern.compile("[A-Z0-9][A-Z0-9_-]{0,63}");
    private static final Pattern UUID = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private static final String ZERO_UUID = "00000000-0000-0000-0000-000000000000";
    private static final Pattern UTC = Pattern.compile(
            "[1-9][0-9]{3}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(?:\\.[0-9]{1,3})?Z");
    private static final Pattern BASE64URL = Pattern.compile("[A-Za-z0-9_-]+");
    private static final Pattern PHONE = Pattern.compile("(?<![0-9A-Za-z])1[3-9][0-9]{9}(?![0-9A-Za-z])");
    private static final Pattern ATTACHMENT = Pattern.compile(
            "(?i).*\\.(?:pdf|docx?|xlsx?|pptx?|zip|rar|7z|jpe?g|png|tiff?)$");
    private static final int MAX_BODY_BYTES = 32768;
    private static final DateTimeFormatter UTC_MILLIS = DateTimeFormatter.ofPattern(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

    private static final Set<String> CREATE_KEYS = Set.of(
            "projectId", "code", "areaType", "expectedVersion", "requestId", "reason", "shape");
    private static final Set<String> REVISE_KEYS = Set.of(
            "projectId", "geofenceId", "expectedVersion", "requestId", "reason", "shape");
    private static final Set<String> STATUS_KEYS = Set.of(
            "projectId", "geofenceId", "expectedVersion", "requestId", "reason");
    private static final Set<String> SHAPE_KEYS = Set.of(
            "name", "coordinateSystem", "vertices", "sourceProvider", "sourceReference");
    private static final Set<String> VERIFY_LATEST_KEYS = Set.of(
            "projectId", "geofenceId", "version", "vehicleId");
    private static final Set<String> VERIFY_HISTORY_ALLOWED = Set.of(
            "projectId", "geofenceId", "version", "vehicleId", "from", "to", "cursor", "limit");
    private static final Set<String> VERIFY_HISTORY_REQUIRED = Set.of(
            "projectId", "geofenceId", "version", "vehicleId", "from", "to");
    private static final Set<String> VERIFY_LOCATION_KEYS = Set.of(
            "projectId", "geofenceId", "version", "type", "producerId", "servicePointId");
    private static final Set<String> PAGE_KEYS = Set.of(
            "projectId", "pageNo", "pageSize", "areaType", "areaStatus", "name");
    private static final Set<String> KEY_QUERY_KEYS = Set.of("projectId", "geofenceId");
    private static final Set<String> HISTORY_QUERY_KEYS = Set.of(
            "projectId", "geofenceId", "pageNo", "pageSize");
    private static final Set<String> VERSION_QUERY_KEYS = Set.of("projectId", "geofenceId", "version");
    private static final Set<String> EXECUTION_REQUIRED = Set.of(
            "mode", "projectId", "vehicleId", "geofenceId", "from", "to", "timeBasis");
    private static final Set<String> EXECUTION_ALLOWED = Set.of(
            "mode", "projectId", "vehicleId", "geofenceId", "from", "to", "timeBasis",
            "taskId", "taskVersion");

    private static final ObjectMapper STRICT_JSON = new ObjectMapper(
            JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private static final ObjectMapper HASH_JSON = new ObjectMapper();

    public static PageQuery normalizePage(PageQuery input) {
        if (input == null) throw bad();
        positive(input.projectId());
        page(input.pageNo(), 10000);
        page(input.pageSize(), 100);
        String name = input.name() == null ? null : text(input.name(), 1, 128);
        return new PageQuery(input.projectId(), input.areaType(), input.areaStatus(), name,
                input.pageNo(), input.pageSize());
    }

    public static Key normalizeKey(Key input) {
        if (input == null) throw bad();
        positive(input.projectId());
        positive(input.geofenceId());
        return input;
    }

    public static VersionKey normalizeVersionKey(VersionKey input) {
        if (input == null) throw bad();
        positive(input.projectId());
        positive(input.geofenceId());
        if (input.version() < 1) throw bad();
        return input;
    }

    public static HistoryQuery normalizeHistory(HistoryQuery input) {
        if (input == null) throw bad();
        Key key = normalizeKey(input.key());
        page(input.pageNo(), 10000);
        page(input.pageSize(), 100);
        return new HistoryQuery(key, input.pageNo(), input.pageSize());
    }

    public static Shape normalizeShape(Shape input) {
        if (input == null || input.coordinateSystem() == null || input.polygon() == null
                || input.sourceProvider() == null) throw bad();
        String name = text(input.name(), 1, 128);
        String reference = sourceReference(input.sourceReference());
        GeofenceGeometry.Polygon polygon = input.polygon();
        if (polygon.vertexCount() < 3 || polygon.vertexCount() > 200
                || polygon.closedRing().size() != polygon.vertexCount() + 1) throw bad();
        try {
            GeofenceGeometry.Polygon revalidated = GeofenceGeometry.polygon(
                    polygon.closedRing().subList(0, polygon.vertexCount()));
            if (!revalidated.canonicalJson().equals(polygon.canonicalJson())) throw bad();
            return new Shape(name, input.coordinateSystem(), revalidated,
                    input.sourceProvider(), reference);
        } catch (IllegalArgumentException invalid) {
            throw bad();
        }
    }

    public static CreateCommand normalizeCreate(CreateCommand input) {
        if (input == null || input.areaType() == null) throw bad();
        positive(input.projectId());
        code(input.code());
        if (input.expectedVersion() != 0) throw bad();
        return new CreateCommand(input.projectId(), input.code(), input.areaType(), 0,
                requestId(input.requestId()), text(input.reason(), 1, 256), normalizeShape(input.shape()));
    }

    public static ReviseCommand normalizeRevise(ReviseCommand input) {
        if (input == null) throw bad();
        positive(input.projectId());
        positive(input.geofenceId());
        if (input.expectedVersion() < 1) throw bad();
        return new ReviseCommand(input.projectId(), input.geofenceId(), input.expectedVersion(),
                requestId(input.requestId()), text(input.reason(), 1, 256), normalizeShape(input.shape()));
    }

    public static StatusCommand normalizeStatus(StatusCommand input) {
        if (input == null || input.action() == null || input.action() == ActionType.CREATE
                || input.action() == ActionType.REVISE) throw bad();
        positive(input.projectId());
        positive(input.geofenceId());
        if (input.expectedVersion() < 1) throw bad();
        return new StatusCommand(input.projectId(), input.geofenceId(), input.expectedVersion(),
                requestId(input.requestId()), text(input.reason(), 1, 256), input.action());
    }

    public static VerifyLatestCommand normalizeVerifyLatest(VerifyLatestCommand input) {
        if (input == null) throw bad();
        VersionKey key = normalizeVersionKey(input.key());
        positive(input.vehicleId());
        return new VerifyLatestCommand(key, input.vehicleId());
    }

    public static VerifyHistoryCommand normalizeVerifyHistory(VerifyHistoryCommand input) {
        if (input == null) throw bad();
        VersionKey key = normalizeVersionKey(input.key());
        positive(input.vehicleId());
        if (input.from() == null || input.to() == null || !input.from().isBefore(input.to())
                || Duration.between(input.from(), input.to()).compareTo(Duration.ofHours(24)) > 0) throw bad();
        page(input.limit(), 500);
        String cursor = input.cursor();
        if (cursor != null && (cursor.isEmpty() || cursor.length() > 1024)) throw bad();
        return new VerifyHistoryCommand(key, input.vehicleId(), input.from(), input.to(), cursor, input.limit());
    }

    public static VerifyLocationCommand normalizeVerifyLocation(VerifyLocationCommand input) {
        if (input == null || input.type() == null) throw bad();
        VersionKey key = normalizeVersionKey(input.key());
        positive(input.producerId());
        if (input.type() == ObjectType.PRODUCER) {
            if (input.servicePointId() != null) throw bad();
        } else {
            if (input.servicePointId() == null) throw bad();
            positive(input.servicePointId());
        }
        return new VerifyLocationCommand(key, input.type(), input.producerId(), input.servicePointId());
    }

    public static ExecutionReviewCommand normalizeExecutionReview(ExecutionReviewCommand input) {
        if (input == null || input.mode() == null || input.timeBasis() == null) throw bad();
        positive(input.projectId());
        positive(input.vehicleId());
        positive(input.geofenceId());
        if (input.from() == null || input.to() == null || !validUtcMillis(input.from())
                || !validUtcMillis(input.to()) || !input.from().isBefore(input.to())
                || Duration.between(input.from(), input.to()).compareTo(Duration.ofHours(24)) > 0) {
            throw bad();
        }
        if (input.mode() == ExecutionMode.VEHICLE) {
            if (input.timeBasis() != ExecutionTimeBasis.EXPLICIT
                    || input.taskId() != null || input.taskVersion() != null) throw bad();
            return input;
        }
        if (input.taskId() == null || input.taskId() <= 0
                || input.taskVersion() == null || input.taskVersion() < 1) throw bad();
        return input;
    }

    public static CreateCommand parseCreate(String raw) {
        JsonNode root = jsonObject(raw, CREATE_KEYS, CREATE_KEYS);
        return normalizeCreate(new CreateCommand(
                idNode(root, "projectId"),
                requiredText(root, "code"),
                AreaType.parse(requiredText(root, "areaType")),
                versionNode(root, "expectedVersion", 0),
                requiredText(root, "requestId"),
                textNode(root, "reason", 1, 256),
                parseShape(objectNode(root, "shape", SHAPE_KEYS))));
    }

    public static ReviseCommand parseRevise(String raw) {
        JsonNode root = jsonObject(raw, REVISE_KEYS, REVISE_KEYS);
        return normalizeRevise(new ReviseCommand(
                idNode(root, "projectId"),
                idNode(root, "geofenceId"),
                versionNode(root, "expectedVersion", 1),
                requiredText(root, "requestId"),
                textNode(root, "reason", 1, 256),
                parseShape(objectNode(root, "shape", SHAPE_KEYS))));
    }

    public static StatusCommand parseDisable(String raw) {
        return parseStatus(raw, ActionType.DISABLE);
    }

    public static StatusCommand parseEnable(String raw) {
        return parseStatus(raw, ActionType.ENABLE);
    }

    private static StatusCommand parseStatus(String raw, ActionType action) {
        JsonNode root = jsonObject(raw, STATUS_KEYS, STATUS_KEYS);
        return normalizeStatus(new StatusCommand(
                idNode(root, "projectId"),
                idNode(root, "geofenceId"),
                versionNode(root, "expectedVersion", 1),
                requiredText(root, "requestId"),
                textNode(root, "reason", 1, 256),
                action));
    }

    public static VerifyLatestCommand parseVerifyLatest(String raw) {
        JsonNode root = jsonObject(raw, VERIFY_LATEST_KEYS, VERIFY_LATEST_KEYS);
        return normalizeVerifyLatest(new VerifyLatestCommand(
                new VersionKey(idNode(root, "projectId"), idNode(root, "geofenceId"),
                        versionNode(root, "version", 1)), idNode(root, "vehicleId")));
    }

    public static VerifyHistoryCommand parseVerifyHistory(String raw) {
        JsonNode root = jsonObject(raw, VERIFY_HISTORY_ALLOWED, VERIFY_HISTORY_REQUIRED);
        String cursor = null;
        if (root.has("cursor")) {
            cursor = requiredText(root, "cursor");
        }
        int limit = 100;
        if (root.has("limit")) limit = versionNode(root, "limit", 1);
        return normalizeVerifyHistory(new VerifyHistoryCommand(
                new VersionKey(idNode(root, "projectId"), idNode(root, "geofenceId"),
                        versionNode(root, "version", 1)),
                idNode(root, "vehicleId"), parseUtc(requiredText(root, "from")),
                parseUtc(requiredText(root, "to")), cursor, limit));
    }

    public static VerifyLocationCommand parseVerifyLocation(String raw) {
        JsonNode root = jsonObject(raw, VERIFY_LOCATION_KEYS, VERIFY_LOCATION_KEYS);
        ObjectType type = ObjectType.parse(requiredText(root, "type"));
        JsonNode servicePoint = root.get("servicePointId");
        Long servicePointId;
        if (type == ObjectType.PRODUCER) {
            if (servicePoint == null || !servicePoint.isNull()) throw bad();
            servicePointId = null;
        } else {
            if (servicePoint == null || !servicePoint.isTextual()) throw bad();
            servicePointId = idString(servicePoint.textValue());
        }
        return normalizeVerifyLocation(new VerifyLocationCommand(
                new VersionKey(idNode(root, "projectId"), idNode(root, "geofenceId"),
                        versionNode(root, "version", 1)),
                type, idNode(root, "producerId"), servicePointId));
    }

    public static ExecutionReviewCommand parseExecutionReview(String raw) {
        JsonNode root = jsonObject(raw, EXECUTION_ALLOWED, EXECUTION_REQUIRED);
        ExecutionMode mode = ExecutionMode.parse(requiredText(root, "mode"));
        Long taskId = null;
        Integer taskVersion = null;
        if (mode == ExecutionMode.VEHICLE) {
            if (root.has("taskId") || root.has("taskVersion")) throw bad();
        } else {
            taskId = idNode(root, "taskId");
            taskVersion = versionNode(root, "taskVersion", 1);
        }
        return normalizeExecutionReview(new ExecutionReviewCommand(
                mode, idNode(root, "projectId"), idNode(root, "vehicleId"), idNode(root, "geofenceId"),
                parseUtc(requiredText(root, "from")), parseUtc(requiredText(root, "to")),
                ExecutionTimeBasis.parse(requiredText(root, "timeBasis")), taskId, taskVersion));
    }

    public static PageQuery parsePageQuery(Map<String, String> params) {
        requireQueryKeys(params, PAGE_KEYS);
        long project = idString(requiredParam(params, "projectId"));
        AreaType areaType = areaType(params.get("areaType"));
        AreaStatus areaStatus = areaStatus(params.get("areaStatus"));
        String name = params.containsKey("name") ? params.get("name") : null;
        int pageNo = pageParam(params.get("pageNo"), 1, 10000);
        int pageSize = pageParam(params.get("pageSize"), 20, 100);
        return normalizePage(new PageQuery(project, areaType, areaStatus, name, pageNo, pageSize));
    }

    public static Key parseKeyQuery(Map<String, String> params) {
        requireQueryKeys(params, KEY_QUERY_KEYS);
        return normalizeKey(new Key(idString(requiredParam(params, "projectId")),
                idString(requiredParam(params, "geofenceId"))));
    }

    public static HistoryQuery parseHistoryQuery(Map<String, String> params) {
        requireQueryKeys(params, HISTORY_QUERY_KEYS);
        Key key = normalizeKey(new Key(idString(requiredParam(params, "projectId")),
                idString(requiredParam(params, "geofenceId"))));
        return normalizeHistory(new HistoryQuery(key,
                pageParam(params.get("pageNo"), 1, 10000),
                pageParam(params.get("pageSize"), 20, 100)));
    }

    public static VersionKey parseVersionQuery(Map<String, String> params) {
        requireQueryKeys(params, VERSION_QUERY_KEYS);
        return normalizeVersionKey(new VersionKey(idString(requiredParam(params, "projectId")),
                idString(requiredParam(params, "geofenceId")),
                integerParam(requiredParam(params, "version"), 1, Integer.MAX_VALUE)));
    }

    public static String digest(CreateCommand input, long actorId) {
        return digest(ActionType.CREATE, input.projectId(), null, actorId, input.expectedVersion(),
                input.code(), input.areaType(), input.shape(), input.reason());
    }

    public static String digest(ReviseCommand input, long actorId) {
        return digest(ActionType.REVISE, input.projectId(), input.geofenceId(), actorId,
                input.expectedVersion(), null, null, input.shape(), input.reason());
    }

    public static String digest(StatusCommand input, long actorId) {
        return digest(input.action(), input.projectId(), input.geofenceId(), actorId,
                input.expectedVersion(), null, null, null, input.reason());
    }

    private static String digest(ActionType action, long projectId, Long geofenceId, long actorId,
                                 int expectedVersion, String code, AreaType areaType, Shape shape, String reason) {
        List<Object> canonical = Arrays.asList(
                action.name(), Long.toString(projectId),
                geofenceId == null ? null : Long.toString(geofenceId),
                Long.toString(actorId), expectedVersion, code,
                areaType == null ? null : areaType.name(), shapeDigestValue(shape), reason);
        try {
            byte[] bytes = HASH_JSON.writeValueAsBytes(canonical);
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (JsonProcessingException | NoSuchAlgorithmException failure) {
            throw new IllegalStateException("Unable to hash geofence request", failure);
        }
    }

    private static Object shapeDigestValue(Shape shape) {
        if (shape == null) return null;
        List<List<String>> ring = new ArrayList<>(shape.polygon().closedRing().size());
        for (GeofenceGeometry.Coordinate point : shape.polygon().closedRing()) {
            ring.add(List.of(point.longitudeText(), point.latitudeText()));
        }
        return Arrays.asList(shape.name(), shape.coordinateSystem().name(), ring,
                shape.sourceProvider().name(), shape.sourceReference());
    }

    public static String likePattern(String name) {
        if (name == null) return null;
        return name.replace("|", "||").replace("%", "|%").replace("_", "|_");
    }

    public static LocalDateTime parseUtc(String text) {
        if (text == null || !UTC.matcher(text).matches()) throw bad();
        try {
            int year = Integer.parseInt(text.substring(0, 4));
            if (year < 1000 || year > 9999) throw bad();
            LocalDateTime value = LocalDateTime.parse(text.substring(0, text.length() - 1));
            return LocalDateTime.ofInstant(value.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        } catch (DateTimeException | NumberFormatException failure) {
            throw bad();
        }
    }

    public static LocalDateTime tryParseUtc(String text) {
        try {
            return parseUtc(text);
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    public static String canonicalCursorTime(LocalDateTime value) {
        if (value == null) throw bad();
        return UTC_MILLIS.format(value);
    }

    public static String utc(LocalDateTime value) {
        if (value == null) return null;
        return value.toInstant(ZoneOffset.UTC).toString();
    }

    public static String utcMillis(LocalDateTime value) {
        return canonicalCursorTime(value);
    }

    public static String encodeCursor(VersionKey key, long vehicleId, LocalDateTime from,
                                      LocalDateTime to, String innerCursor) {
        if (innerCursor == null || innerCursor.isEmpty() || innerCursor.length() > 320
                || !BASE64URL.matcher(innerCursor).matches()) throw new IllegalStateException("Invalid G20 cursor");
        List<Object> canonical = List.of(
                Long.toString(key.projectId()), Long.toString(key.geofenceId()), key.version(),
                Long.toString(vehicleId), canonicalCursorTime(from), canonicalCursorTime(to), innerCursor);
        try {
            String encoded = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(HASH_JSON.writeValueAsBytes(canonical));
            if (encoded.length() > 1024) throw new IllegalStateException("Verification cursor too long");
            return encoded;
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Unable to encode verification cursor", failure);
        }
    }

    public static String decodeCursor(String input, VersionKey key, long vehicleId,
                                      LocalDateTime from, LocalDateTime to) {
        if (input == null) return null;
        try {
            if (input.isEmpty() || input.length() > 1024 || !BASE64URL.matcher(input).matches()) {
                throw new IllegalArgumentException();
            }
            byte[] bytes = Base64.getUrlDecoder().decode(input);
            if (!input.equals(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes))) {
                throw new IllegalArgumentException();
            }
            String decoded = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
            JsonNode root = STRICT_JSON.readTree(decoded);
            if (!(root != null && root.isArray() && root.size() == 7 && root.get(0).isTextual()
                    && root.get(1).isTextual() && root.get(2).isIntegralNumber() && root.get(2).canConvertToInt()
                    && root.get(3).isTextual() && root.get(4).isTextual() && root.get(5).isTextual()
                    && root.get(6).isTextual())) throw new IllegalArgumentException();
            if (!Long.toString(key.projectId()).equals(root.get(0).textValue())
                    || !Long.toString(key.geofenceId()).equals(root.get(1).textValue())
                    || root.get(2).intValue() != key.version()
                    || !Long.toString(vehicleId).equals(root.get(3).textValue())
                    || !canonicalCursorTime(from).equals(root.get(4).textValue())
                    || !canonicalCursorTime(to).equals(root.get(5).textValue())) {
                throw new IllegalArgumentException();
            }
            String inner = root.get(6).textValue();
            if (inner.isEmpty() || inner.length() > 320 || !BASE64URL.matcher(inner).matches()) {
                throw new IllegalArgumentException();
            }
            return inner;
        } catch (JsonProcessingException | CharacterCodingException | IllegalArgumentException failure) {
            throw bad();
        }
    }

    private static Shape parseShape(JsonNode node) {
        String name = textNode(node, "name", 1, 128);
        CoordinateSystem coordinateSystem = CoordinateSystem.parse(requiredText(node, "coordinateSystem"));
        JsonNode verticesNode = required(node, "vertices");
        if (!verticesNode.isArray() || verticesNode.size() < 3 || verticesNode.size() > 200) throw bad();
        List<GeofenceGeometry.Coordinate> vertices = new ArrayList<>(verticesNode.size());
        for (JsonNode pair : verticesNode) {
            if (!pair.isArray() || pair.size() != 2 || !pair.get(0).isTextual() || !pair.get(1).isTextual()) {
                throw bad();
            }
            try {
                vertices.add(GeofenceGeometry.coordinate(pair.get(0).textValue(), pair.get(1).textValue()));
            } catch (IllegalArgumentException invalid) {
                throw bad();
            }
        }
        GeofenceGeometry.Polygon polygon;
        try {
            polygon = GeofenceGeometry.polygon(vertices);
        } catch (IllegalArgumentException invalid) {
            throw bad();
        }
        return new Shape(name, coordinateSystem, polygon,
                SourceProvider.parse(requiredText(node, "sourceProvider")),
                sourceReference(requiredText(node, "sourceReference")));
    }

    private static JsonNode jsonObject(String raw, Set<String> allowed, Set<String> required) {
        if (raw == null || raw.isBlank() || raw.getBytes(StandardCharsets.UTF_8).length > MAX_BODY_BYTES) {
            throw bad();
        }
        try {
            JsonNode root = STRICT_JSON.readTree(raw);
            if (root == null || !root.isObject()) throw bad();
            requireKeys(root, allowed, required);
            return root;
        } catch (JsonProcessingException invalid) {
            throw bad();
        }
    }

    private static void requireKeys(JsonNode node, Set<String> allowed, Set<String> required) {
        Set<String> actual = new HashSet<>();
        for (Iterator<String> it = node.fieldNames(); it.hasNext();) {
            String key = it.next();
            if (!allowed.contains(key) || !actual.add(key)) throw bad();
        }
        if (!actual.containsAll(required)) throw bad();
        for (String key : actual) {
            if (node.get(key) == null) throw bad();
        }
    }

    private static JsonNode required(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) throw bad();
        return value;
    }

    private static JsonNode objectNode(JsonNode node, String field, Set<String> keys) {
        JsonNode value = required(node, field);
        if (!value.isObject()) throw bad();
        requireKeys(value, keys, keys);
        return value;
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = required(node, field);
        if (!value.isTextual()) throw bad();
        return value.textValue();
    }

    private static String textNode(JsonNode node, String field, int min, int max) {
        return text(requiredText(node, field), min, max);
    }

    private static long idNode(JsonNode node, String field) {
        return idString(requiredText(node, field));
    }

    private static int versionNode(JsonNode node, String field, int min) {
        JsonNode value = required(node, field);
        if (!value.isIntegralNumber() || !value.canConvertToInt()) throw bad();
        int result = value.intValue();
        if (result < min) throw bad();
        return result;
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

    private static int pageParam(String value, int defaultValue, int max) {
        if (value == null) return defaultValue;
        return integerParam(value, 1, max);
    }

    private static int integerParam(String value, int min, int max) {
        if (value == null || !value.matches("[1-9][0-9]{0,9}")) throw bad();
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < min || parsed > max) throw bad();
            return parsed;
        } catch (NumberFormatException invalid) {
            throw bad();
        }
    }

    private static AreaType areaType(String value) {
        if (value == null || "ALL".equals(value)) return null;
        return AreaType.parse(value);
    }

    private static AreaStatus areaStatus(String value) {
        if (value == null || "ALL".equals(value)) return null;
        return AreaStatus.parse(value);
    }

    private static String code(String value) {
        if (value == null || !CODE.matcher(value).matches()) throw bad();
        return value;
    }

    private static String requestId(String value) {
        if (value == null || !UUID.matcher(value).matches() || ZERO_UUID.equals(value)) throw bad();
        return value;
    }

    private static String sourceReference(String value) {
        String result = text(value, 1, 256);
        String lower = result.toLowerCase(Locale.ROOT);
        if (result.contains("://") || lower.startsWith("www.") || lower.startsWith("mailto:")
                || PHONE.matcher(result).find()
                || lower.contains("password") || lower.contains("passwd") || lower.contains("token")
                || lower.contains("secret") || lower.contains("api_key") || lower.contains("apikey")
                || result.contains("密码") || result.contains("口令") || result.contains("密钥")
                || ATTACHMENT.matcher(result).matches()) {
            throw bad();
        }
        return result;
    }

    private static String text(String value, int min, int max) {
        if (value == null) throw bad();
        String result = value.strip();
        int length = result.codePointCount(0, result.length());
        if (result.isEmpty() || length < min || length > max) throw bad();
        for (int i = 0; i < result.length();) {
            int code = result.codePointAt(i);
            if (Character.isISOControl(code)) throw bad();
            i += Character.charCount(code);
        }
        return result;
    }

    private static void page(int value, int max) {
        if (value < 1 || value > max) throw bad();
    }

    private static void positive(long value) {
        if (value <= 0) throw bad();
    }

    private static boolean validUtcMillis(LocalDateTime value) {
        return value.getYear() >= 1000 && value.getYear() <= 9999
                && value.getNano() % 1_000_000 == 0;
    }

    private static long idString(String value) {
        if (value == null || !ID.matcher(value).matches()) throw bad();
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException invalid) {
            throw bad();
        }
    }

    private static RuntimeException bad() {
        return exception(BAD_REQUEST);
    }
}
