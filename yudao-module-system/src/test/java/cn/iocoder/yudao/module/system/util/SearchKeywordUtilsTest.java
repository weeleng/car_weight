package cn.iocoder.yudao.module.system.util;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SearchKeywordUtilsTest {

    @Test
    void generalKeywordRequiresTwoLettersDigitsAndCapsResultsAtTen() {
        assertEquals("苏A1", SearchKeywordUtils.requireKeyword("  苏A1  "));
        assertEquals("ab12", SearchKeywordUtils.requireKeyword("ab12"));
        assertEquals(10, SearchKeywordUtils.MAX_RESULTS);
        assertEquals(1, SearchKeywordUtils.boundedLimit(0));
        assertEquals(10, SearchKeywordUtils.boundedLimit(99));
        assertInvalid(() -> SearchKeywordUtils.requireKeyword("A"));
        assertInvalid(() -> SearchKeywordUtils.requireKeyword("1"));
        assertInvalid(() -> SearchKeywordUtils.requireKeyword(" - "));
        assertInvalid(() -> SearchKeywordUtils.requireKeyword("字".repeat(129)));
    }

    @Test
    void tenantKeywordRequiresTwoLettersAndRejectsDigits() {
        assertEquals("绿洁环保", SearchKeywordUtils.requireLettersKeyword(" 绿洁环保 "));
        assertEquals("A B", SearchKeywordUtils.requireLettersKeyword("A B"));
        assertInvalid(() -> SearchKeywordUtils.requireLettersKeyword("12"));
        assertInvalid(() -> SearchKeywordUtils.requireLettersKeyword("A1"));
        assertInvalid(() -> SearchKeywordUtils.requireLettersKeyword("A"));
    }

    private static void assertInvalid(org.junit.jupiter.api.function.Executable executable) {
        ServiceException exception = assertThrows(ServiceException.class, executable);
        assertEquals(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), exception.getCode());
    }
}
