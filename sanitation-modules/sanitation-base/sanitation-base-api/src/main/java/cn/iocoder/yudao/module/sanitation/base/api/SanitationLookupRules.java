package cn.iocoder.yudao.module.sanitation.base.api;

/**
 * 环卫档案远程模糊查询的统一输入约束。
 */
public final class SanitationLookupRules {

    public static final int MIN_CHARACTERS = 2;
    public static final int MAX_KEYWORD_LENGTH = 128;
    public static final int MAX_RESULTS = 10;
    public static final String INVALID_MESSAGE = "请输入至少2个中文字符、英文字母或数字";

    private SanitationLookupRules() {
    }

    public static String normalize(String value) {
        return value == null ? "" : value.strip();
    }

    public static boolean valid(String value) {
        String normalized = normalize(value);
        if (normalized.codePointCount(0, normalized.length()) > MAX_KEYWORD_LENGTH) {
            return false;
        }
        int meaningful = 0;
        for (int index = 0; index < normalized.length(); ) {
            int codePoint = normalized.codePointAt(index);
            if (Character.isLetterOrDigit(codePoint)) {
                meaningful++;
            }
            index += Character.charCount(codePoint);
        }
        return meaningful >= MIN_CHARACTERS;
    }

}
