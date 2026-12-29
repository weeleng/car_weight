package cn.iocoder.yudao.module.system.util;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

/**
 * 后台通用远程搜索关键词校验。
 */
public final class SearchKeywordUtils {

    public static final int MIN_CHARACTERS = 2;
    public static final int MAX_LENGTH = 128;
    public static final int MAX_RESULTS = 10;

    private SearchKeywordUtils() {
    }

    public static String requireKeyword(String value) {
        return requireKeyword(value, true, "请输入至少2个中文字符、英文字母或数字");
    }

    /**
     * 校验仅包含中文字符或英文字母的搜索词（用于登录页租户名称）。
     */
    public static String requireLettersKeyword(String value) {
        return requireKeyword(value, false, "请输入至少2个中文字符或英文字母");
    }

    private static String requireKeyword(String value, boolean allowDigits, String message) {
        String normalized = value == null ? "" : value.strip();
        int meaningful = 0;
        for (int index = 0; index < normalized.length(); ) {
            int codePoint = normalized.codePointAt(index);
            if (Character.isLetter(codePoint) || allowDigits && Character.isDigit(codePoint)) {
                meaningful++;
            }
            index += Character.charCount(codePoint);
        }
        if (meaningful < MIN_CHARACTERS || normalized.codePointCount(0, normalized.length()) > MAX_LENGTH) {
            throw invalidParamException(message);
        }
        return normalized;
    }

    public static int boundedLimit(int limit) {
        return Math.max(1, Math.min(limit, MAX_RESULTS));
    }

}
