package cn.iocoder.yudao.module.sanitation.event.service.exceptioncase;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

public final class OperationExceptionRules {
    public static final int STATUS_WAITING = 0;
    public static final int STATUS_HANDLING = 1;
    public static final int STATUS_RESOLVED = 2;
    public static final int STATUS_CLOSED = 3;
    public static final int STATUS_DISMISSED = 4;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_RANGE_DAYS = 31;
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    public static final ErrorCode REQUEST_CONFLICT = new ErrorCode(409, "请求标识已用于不同内容或操作");
    public static final ErrorCode SOURCE_CONFLICT = new ErrorCode(409, "来源事实已变化或不再满足异常条件");
    public static final ErrorCode ACTIVE_CONFLICT = new ErrorCode(409, "该来源已存在未终结异常事件");
    public static final ErrorCode STATE_CONFLICT = new ErrorCode(409, "异常事件状态或版本已变化");

    public enum Action { START, NOTE, RESOLVE, CLOSE, DISMISS, RESUME }

    public record Window(LocalDate from, LocalDate to, LocalDateTime fromUtc, LocalDateTime toUtc) {}

    public record Transition(int toStatus, Integer activeMarker, int version) {}

    private static final Set<String> REAL_SOURCES = Set.of("WEIGHING", "TASK", "TASK_POINT", "DELIVERY");
    private static final Map<String, Set<String>> EXCEPTION_TYPES = Map.of(
            "WEIGHING", Set.of("WEIGHING_NEEDS_EVIDENCE", "WEIGHING_QUALITY", "WEIGHING_UNRESOLVED"),
            "TASK", Set.of("TASK_OVERDUE"),
            "TASK_POINT", Set.of("TASK_POINT_INCOMPLETE"),
            "DELIVERY", Set.of("DELIVERY_UNCOMPUTABLE", "DELIVERY_DIFFERENCE"),
            "MANUAL", Set.of("MANUAL"));
    private static final Pattern ID = Pattern.compile("[1-9][0-9]{0,18}");
    private static final Pattern DATE = Pattern.compile("[0-9]{4}-(?:0[1-9]|1[0-2])-(?:0[1-9]|[12][0-9]|3[01])");
    private static final Pattern DIGEST = Pattern.compile("[0-9a-f]{64}");

    private OperationExceptionRules() {}

    public static long id(String value, String field) {
        if (value == null || !ID.matcher(value).matches()) throw invalidParamException("无效{}", field);
        try {
            long parsed = Long.parseLong(value);
            if (parsed <= 0) throw invalidParamException("无效{}", field);
            return parsed;
        } catch (NumberFormatException error) {
            throw invalidParamException("无效{}", field);
        }
    }

    public static LocalDate date(String value, String field) {
        if (value == null || !DATE.matcher(value).matches()) throw invalidParamException("无效{}", field);
        try {
            return LocalDate.parse(value);
        } catch (DateTimeException error) {
            throw invalidParamException("无效{}", field);
        }
    }

    public static Window window(String from, String to) {
        LocalDate start = date(from, "开始日期");
        LocalDate end = date(to, "结束日期");
        if (!start.isBefore(end)) throw invalidParamException("日期范围必须为左闭右开");
        if (ChronoUnit.DAYS.between(start, end) > MAX_RANGE_DAYS) {
            throw invalidParamException("日期范围不能超过{}天", MAX_RANGE_DAYS);
        }
        return new Window(start, end, utcStart(start), utcStart(end));
    }

    public static void page(int pageNo, int pageSize) {
        if (pageNo < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw invalidParamException("无效分页参数");
        }
    }

    public static long offset(int pageNo, int pageSize) {
        page(pageNo, pageSize);
        return Math.multiplyExact((long) pageNo - 1, (long) pageSize);
    }

    public static String sourceType(String value, boolean allowManual) {
        if (value == null || !(REAL_SOURCES.contains(value) || allowManual && "MANUAL".equals(value))) {
            throw invalidParamException("无效来源类型");
        }
        return value;
    }

    public static String exceptionType(String sourceType, String value, boolean required) {
        Set<String> allowed = EXCEPTION_TYPES.get(sourceType);
        if (allowed == null) throw invalidParamException("无效来源类型");
        if (value == null || value.isBlank()) {
            if (required) throw invalidParamException("缺少异常类型");
            return null;
        }
        if (!allowed.contains(value)) throw invalidParamException("无效异常类型");
        return value;
    }

    public static Integer status(Integer value) {
        if (value == null) return null;
        if (value < STATUS_WAITING || value > STATUS_DISMISSED) throw invalidParamException("无效状态");
        return value;
    }

    public static Action action(String value) {
        if (value == null) throw invalidParamException("缺少动作");
        try {
            return Action.valueOf(value);
        } catch (IllegalArgumentException error) {
            throw invalidParamException("无效动作");
        }
    }

    public static int severity(Integer value) {
        if (value == null) return 1;
        if (value < 1 || value > 3) throw invalidParamException("无效严重度");
        return value;
    }

    public static int expectedVersion(Integer value) {
        if (value == null || value < 1) throw invalidParamException("无效版本");
        return value;
    }

    public static String text(String value, int max, String field) {
        if (value == null) throw invalidParamException("缺少{}", field);
        String trimmed = value.strip();
        int length = trimmed.codePointCount(0, trimmed.length());
        if (length < 1 || length > max) throw invalidParamException("无效{}", field);
        return trimmed;
    }

    public static String requestId(String value) {
        if (value == null) throw invalidParamException("缺少请求标识");
        int length = value.codePointCount(0, value.length());
        if (length < 1 || length > 64) throw invalidParamException("无效请求标识");
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch < 0x21 || ch > 0x7E) throw invalidParamException("无效请求标识");
        }
        return value;
    }

    public static String expectedDigest(String value, boolean required) {
        if (value == null || value.isBlank()) {
            if (required) throw invalidParamException("缺少来源摘要");
            return null;
        }
        if (!DIGEST.matcher(value).matches()) throw invalidParamException("无效来源摘要");
        return value;
    }

    public static Transition transition(int currentStatus, int currentVersion, Action action) {
        if (currentStatus < STATUS_WAITING || currentStatus > STATUS_DISMISSED || action == null) {
            throw exception(STATE_CONFLICT);
        }
        int next = switch (action) {
            case START -> {
                if (currentStatus != STATUS_WAITING) throw exception(STATE_CONFLICT);
                yield STATUS_HANDLING;
            }
            case NOTE -> {
                if (currentStatus != STATUS_HANDLING) throw exception(STATE_CONFLICT);
                yield STATUS_HANDLING;
            }
            case RESOLVE -> {
                if (currentStatus != STATUS_HANDLING) throw exception(STATE_CONFLICT);
                yield STATUS_RESOLVED;
            }
            case CLOSE -> {
                if (currentStatus != STATUS_RESOLVED) throw exception(STATE_CONFLICT);
                yield STATUS_CLOSED;
            }
            case RESUME -> {
                if (currentStatus != STATUS_RESOLVED) throw exception(STATE_CONFLICT);
                yield STATUS_HANDLING;
            }
            case DISMISS -> {
                if (currentStatus < STATUS_WAITING || currentStatus > STATUS_RESOLVED) {
                    throw exception(STATE_CONFLICT);
                }
                yield STATUS_DISMISSED;
            }
        };
        if (currentVersion < 1 || currentVersion == Integer.MAX_VALUE) throw exception(STATE_CONFLICT);
        return new Transition(next, next <= STATUS_RESOLVED ? 1 : null, currentVersion + 1);
    }

    public static String createDigest(long tenant, long project, long actor, String requestId,
                                      String sourceType, Long sourceId, String exceptionType,
                                      String expectedDigest, String title, String description, int severity) {
        MessageDigest digest = sha256();
        add(digest, "CREATE", tenant, project, actor, requestId, sourceType, sourceId,
                exceptionType, expectedDigest, title, description, severity);
        return HexFormat.of().formatHex(digest.digest());
    }

    public static String transitionDigest(long tenant, long project, long actor, String requestId,
                                          long exceptionId, int expectedVersion, Action action, String reason) {
        MessageDigest digest = sha256();
        add(digest, "TRANSITION", tenant, project, actor, requestId, exceptionId, expectedVersion,
                action == null ? null : action.name(), reason);
        return HexFormat.of().formatHex(digest.digest());
    }

    public static String sha256Hex(String value) {
        MessageDigest digest = sha256();
        digest.update(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest.digest());
    }

    private static LocalDateTime utcStart(LocalDate date) {
        return date.atStartOfDay(BUSINESS_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    private static void add(MessageDigest digest, Object... fields) {
        for (Object field : fields) {
            byte[] bytes = field == null ? null : field.toString().getBytes(StandardCharsets.UTF_8);
            digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes == null ? -1 : bytes.length).array());
            if (bytes != null) digest.update(bytes);
        }
    }
}
