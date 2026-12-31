package cn.iocoder.yudao.module.sanitation.base.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SanitationLookupRulesTest {

    @Test
    void requiresTwoMeaningfulCharactersAndCapsThePageAtTen() {
        assertEquals("苏A-01", SanitationLookupRules.normalize(" 苏A-01 "));
        assertTrue(SanitationLookupRules.valid("绿洁"));
        assertTrue(SanitationLookupRules.valid("A1"));
        assertTrue(SanitationLookupRules.valid("苏 A"));
        assertFalse(SanitationLookupRules.valid("A"));
        assertFalse(SanitationLookupRules.valid("1"));
        assertFalse(SanitationLookupRules.valid(" - "));
        assertFalse(SanitationLookupRules.valid("字".repeat(129)));
        assertEquals(10, SanitationLookupRules.MAX_RESULTS);
    }
}
