package cn.iocoder.yudao.module.sanitation.billing.service.settlement;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

public final class BillingSettlementRules {
    public static final int ACTION_MARK_PAID = 1;
    public static final int ACTION_RESET_PAID = 2;
    public static final int ACTION_MARK_INVOICED = 3;
    public static final int ACTION_RESET_INVOICED = 4;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_PAGE_NO = 100_000;
    public static final int MAX_BATCH = 100;

    public static final ErrorCode REQUEST_CONFLICT = new ErrorCode(409, "请求标识已用于不同内容或操作");
    public static final ErrorCode VERSION_CONFLICT = new ErrorCode(409, "账单状态版本已变化");
    public static final ErrorCode STATE_CONFLICT = new ErrorCode(409, "账单状态不允许该操作");
    public static final ErrorCode GRANT_CONFLICT = new ErrorCode(409, "客户账单授权代次已变化");
    public static final ErrorCode TARGET_CONFLICT = new ErrorCode(409, "授权目标或当前授权状态不允许该操作");

    private static final Pattern ID = Pattern.compile("[1-9][0-9]{0,18}");
    private static final Pattern VERSION = Pattern.compile("0|[1-9][0-9]{0,18}");
    private static final Pattern UUID = Pattern.compile("[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}");
    private static final Pattern MONTH = Pattern.compile("[0-9]{4}-(?:0[1-9]|1[0-2])");
    private static final Pattern DATE = Pattern.compile("[0-9]{4}-(?:0[1-9]|1[0-2])-(?:0[1-9]|[12][0-9]|3[01])");

    public record Paging(int pageNo, int pageSize, long offset) {}
    public record ActionInput(int action, LocalDate receiptDate, Integer receiptMethod, String receiptRef,
                              LocalDate invoiceDate, String invoiceRef, String reason) {}
    public record Snapshot(long version, int paidStatus, LocalDate receiptDate, Integer receiptMethod,
                           String receiptRef, int invoiceStatus, LocalDate invoiceDate, String invoiceRef) {}

    private BillingSettlementRules() {}

    public static long id(String value, String field) {
        if (value == null || !ID.matcher(value).matches()) throw invalidParamException("无效{}", field);
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException error) {
            throw invalidParamException("无效{}", field);
        }
    }

    public static long version(String value, String field) {
        if (value == null || !VERSION.matcher(value).matches()) throw invalidParamException("无效{}", field);
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException error) {
            throw invalidParamException("无效{}", field);
        }
    }

    public static Paging paging(Integer pageNo, Integer pageSize) {
        int page = pageNo == null ? 1 : pageNo;
        int size = pageSize == null ? 20 : pageSize;
        if (page < 1 || page > MAX_PAGE_NO || size < 1 || size > MAX_PAGE_SIZE) {
            throw invalidParamException("无效分页参数");
        }
        try {
            return new Paging(page, size, Math.multiplyExact((long) page - 1L, (long) size));
        } catch (ArithmeticException error) {
            throw invalidParamException("无效分页参数");
        }
    }

    public static LocalDate month(String value) {
        if (value == null || !MONTH.matcher(value).matches()) throw invalidParamException("无效账期");
        try {
            YearMonth month = YearMonth.parse(value);
            if (month.getYear() < 1000 || month.getYear() > 9999) throw invalidParamException("无效账期");
            return month.atDay(1);
        } catch (DateTimeException error) {
            throw invalidParamException("无效账期");
        }
    }

    public static LocalDate date(String value, String field) {
        if (value == null || !DATE.matcher(value).matches()) throw invalidParamException("无效{}", field);
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() < 1000 || date.getYear() > 9999) throw invalidParamException("无效{}", field);
            return date;
        } catch (DateTimeException error) {
            throw invalidParamException("无效{}", field);
        }
    }

    public static String reason(String value) {
        if (value == null) throw invalidParamException("缺少说明");
        String normalized = value.strip();
        if (normalized.isEmpty() || normalized.length() > 512
                || normalized.codePoints().anyMatch(Character::isISOControl)) {
            throw invalidParamException("无效说明");
        }
        return normalized;
    }

    public static String requestId(String value) {
        if (value == null || !UUID.matcher(value).matches()) throw invalidParamException("无效请求标识");
        return value;
    }

    public static String optionalRef(String value) {
        if (value == null || value.isBlank()) return null;
        if (value.length() > 128 || value.codePoints().anyMatch(Character::isISOControl)) {
            throw invalidParamException("无效外部参考");
        }
        return value;
    }

    public static ActionInput action(Integer action, String reason,
                                     String receiptDate, Integer receiptMethod, String receiptRef,
                                     String invoiceDate, String invoiceRef, LocalDate today) {
        if (action == null || action < ACTION_MARK_PAID || action > ACTION_RESET_INVOICED) {
            throw invalidParamException("无效动作");
        }
        String normalizedReason = reason(reason);
        LocalDate parsedReceipt = null;
        String normalizedReceiptRef = null;
        LocalDate parsedInvoice = null;
        String normalizedInvoiceRef = null;
        switch (action) {
            case ACTION_MARK_PAID -> {
                if (invoiceDate != null || invoiceRef != null) throw invalidParamException("动作字段不匹配");
                if (receiptDate == null || receiptMethod == null
                        || (receiptMethod != 1 && receiptMethod != 2)) {
                    throw invalidParamException("缺少或无效收款信息");
                }
                parsedReceipt = date(receiptDate, "收款日期");
                normalizedReceiptRef = optionalRef(receiptRef);
            }
            case ACTION_RESET_PAID -> {
                if (receiptDate != null || receiptMethod != null || receiptRef != null
                        || invoiceDate != null || invoiceRef != null) {
                    throw invalidParamException("动作字段不匹配");
                }
            }
            case ACTION_MARK_INVOICED -> {
                if (receiptDate != null || receiptMethod != null || receiptRef != null
                        || invoiceDate == null) {
                    throw invalidParamException("缺少或无效开票信息");
                }
                parsedInvoice = date(invoiceDate, "开票日期");
                normalizedInvoiceRef = optionalRef(invoiceRef);
            }
            case ACTION_RESET_INVOICED -> {
                if (receiptDate != null || receiptMethod != null || receiptRef != null
                        || invoiceDate != null || invoiceRef != null) {
                    throw invalidParamException("动作字段不匹配");
                }
            }
            default -> throw invalidParamException("无效动作");
        }
        if (parsedReceipt != null && parsedReceipt.isAfter(today)
                || parsedInvoice != null && parsedInvoice.isAfter(today)) {
            throw invalidParamException("业务日期不能晚于今天");
        }
        return new ActionInput(action, parsedReceipt, receiptMethod, normalizedReceiptRef,
                parsedInvoice, normalizedInvoiceRef, normalizedReason);
    }

    public static ActionInput apply(ActionInput input, int paidStatus, int invoiceStatus) {
        if (input == null) throw invalidParamException("缺少动作");
        return switch (input.action()) {
            case ACTION_MARK_PAID -> {
                if (paidStatus != 0) throw exception(STATE_CONFLICT);
                yield new ActionInput(input.action(), input.receiptDate(), input.receiptMethod(), input.receiptRef(),
                        null, null, input.reason());
            }
            case ACTION_RESET_PAID -> {
                if (paidStatus != 1) throw exception(STATE_CONFLICT);
                yield new ActionInput(input.action(), null, null, null, null, null, input.reason());
            }
            case ACTION_MARK_INVOICED -> {
                if (invoiceStatus != 0) throw exception(STATE_CONFLICT);
                yield new ActionInput(input.action(), null, null, null, input.invoiceDate(), input.invoiceRef(),
                        input.reason());
            }
            case ACTION_RESET_INVOICED -> {
                if (invoiceStatus != 1) throw exception(STATE_CONFLICT);
                yield new ActionInput(input.action(), null, null, null, null, null, input.reason());
            }
            default -> throw invalidParamException("无效动作");
        };
    }

    public static Map<String, Object> snapshotMap(long version, int paidStatus, LocalDate receiptDate,
                                                  Integer receiptMethod, String receiptRef,
                                                  int invoiceStatus, LocalDate invoiceDate, String invoiceRef) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("version", Long.toString(version));
        value.put("paidStatus", paidStatus);
        value.put("receiptDate", receiptDate == null ? null : receiptDate.toString());
        value.put("receiptMethod", receiptMethod);
        value.put("receiptRef", receiptRef);
        value.put("invoiceStatus", invoiceStatus);
        value.put("invoiceDate", invoiceDate == null ? null : invoiceDate.toString());
        value.put("invoiceRef", invoiceRef);
        return value;
    }

    public static Snapshot snapshot(long version, int paidStatus, LocalDate receiptDate, Integer receiptMethod,
                                    String receiptRef, int invoiceStatus, LocalDate invoiceDate, String invoiceRef) {
        return new Snapshot(version, paidStatus, receiptDate, receiptMethod, receiptRef,
                invoiceStatus, invoiceDate, invoiceRef);
    }
}
