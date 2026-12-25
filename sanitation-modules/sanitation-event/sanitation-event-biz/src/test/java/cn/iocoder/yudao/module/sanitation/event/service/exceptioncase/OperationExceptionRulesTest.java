package cn.iocoder.yudao.module.sanitation.event.service.exceptioncase;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.module.sanitation.event.service.exceptioncase.OperationExceptionRules.*;
import static org.junit.jupiter.api.Assertions.*;

class OperationExceptionRulesTest {

    @Test
    void windowUsesAsiaShanghaiHalfOpenAndRejectsInvalidRanges() {
        Window window = window("2026-11-01", "2026-12-02");
        assertEquals(LocalDate.of(2026, 11, 1), window.from());
        assertEquals(LocalDate.of(2026, 12, 2), window.to());
        assertEquals(LocalDateTime.of(2026, 10, 31, 16, 0), window.fromUtc());
        assertEquals(LocalDateTime.of(2026, 12, 1, 16, 0), window.toUtc());

        assertBadRequest(() -> window("2026-11-01", "2026-12-03"));
        assertBadRequest(() -> window("2026-11-02", "2026-11-01"));
        assertBadRequest(() -> window("2026-11-01", "2026-11-01"));
        assertBadRequest(() -> window("2026-02-30", "2026-03-01"));
    }

    @Test
    void idsPaginationAndTextValidationRejectInvalidInputs() {
        assertEquals(13201L, id("13201", "项目"));
        assertBadRequest(() -> id("0", "项目"));
        assertBadRequest(() -> id("01", "项目"));
        assertBadRequest(() -> id("-1", "项目"));
        assertBadRequest(() -> id("9223372036854775808", "项目"));
        assertBadRequest(() -> id("abc", "项目"));

        assertEquals(40L, offset(3, 20));
        assertBadRequest(() -> offset(0, 20));
        assertBadRequest(() -> offset(1, 0));
        assertBadRequest(() -> offset(1, 101));

        assertEquals("标题", text("  标题  ", 128, "标题"));
        assertBadRequest(() -> text("   ", 128, "标题"));
        assertBadRequest(() -> text("字".repeat(129), 128, "标题"));
        String emoji = text("😀".repeat(128), 128, "标题");
        assertEquals(128, emoji.codePointCount(0, emoji.length()));
        assertBadRequest(() -> text("😀".repeat(129), 128, "标题"));
    }

    @Test
    void enumsIdsSeverityAndDigestAreStrict() {
        assertEquals("WEIGHING", sourceType("WEIGHING", false));
        assertEquals("MANUAL", sourceType("MANUAL", true));
        assertBadRequest(() -> sourceType("MANUAL", false));
        assertBadRequest(() -> sourceType("weighing", false));

        assertEquals("WEIGHING_UNRESOLVED", exceptionType("WEIGHING", "WEIGHING_UNRESOLVED", true));
        assertNull(exceptionType("DELIVERY", null, false));
        assertEquals("DELIVERY_UNCOMPUTABLE", exceptionType("DELIVERY", "DELIVERY_UNCOMPUTABLE", false));
        assertBadRequest(() -> exceptionType("TASK", "DELIVERY_DIFFERENCE", false));
        assertBadRequest(() -> exceptionType("TASK", null, true));

        assertEquals(1, severity(null));
        assertEquals(3, severity(3));
        assertBadRequest(() -> severity(0));
        assertBadRequest(() -> severity(4));

        assertEquals("123e4567-e89b-12d3-a456-426614174000",
                requestId("123e4567-e89b-12d3-a456-426614174000"));
        assertEquals("a".repeat(64), requestId("a".repeat(64)));
        assertBadRequest(() -> requestId("a".repeat(65)));
        assertBadRequest(() -> requestId("has space"));
        assertBadRequest(() -> requestId("非ASCII"));

        String digest = "a".repeat(64);
        assertEquals(digest, expectedDigest(digest, true));
        assertNull(expectedDigest(" ", false));
        assertBadRequest(() -> expectedDigest("A".repeat(64), true));
        assertBadRequest(() -> expectedDigest(null, true));
    }

    @Test
    void stateMachineOnlyAllowsApprovedTransitions() {
        assertTransition(0, Action.START, 1, 1, 2);
        assertTransition(0, Action.DISMISS, 4, null, 2);
        assertTransition(1, Action.NOTE, 1, 1, 2);
        assertTransition(1, Action.RESOLVE, 2, 1, 2);
        assertTransition(1, Action.DISMISS, 4, null, 2);
        assertTransition(2, Action.RESUME, 1, 1, 2);
        assertTransition(2, Action.CLOSE, 3, null, 2);
        assertTransition(2, Action.DISMISS, 4, null, 2);

        assertConflict(() -> transition(0, 1, Action.NOTE));
        assertConflict(() -> transition(0, 1, Action.RESOLVE));
        assertConflict(() -> transition(0, 1, Action.CLOSE));
        assertConflict(() -> transition(0, 1, Action.RESUME));
        assertConflict(() -> transition(1, 1, Action.START));
        assertConflict(() -> transition(1, 1, Action.CLOSE));
        assertConflict(() -> transition(1, 1, Action.RESUME));
        assertConflict(() -> transition(2, 1, Action.START));
        assertConflict(() -> transition(2, 1, Action.NOTE));
        assertConflict(() -> transition(2, 1, Action.RESOLVE));
        for (Action action : Action.values()) {
            assertConflict(() -> transition(3, 1, action));
            assertConflict(() -> transition(4, 1, action));
        }
        assertConflict(() -> transition(0, Integer.MAX_VALUE, Action.START));
    }

    @Test
    void requestDigestsBindAllInputsAndUseStandardSha256() {
        String sourceDigest = "a".repeat(64);
        String create = createDigest(1301, 13201, 13401, "req-1", "WEIGHING", 21001L,
                "WEIGHING_QUALITY", sourceDigest, "标题", "描述", 2);
        assertEquals(64, create.length());
        assertEquals(create, createDigest(1301, 13201, 13401, "req-1", "WEIGHING", 21001L,
                "WEIGHING_QUALITY", sourceDigest, "标题", "描述", 2));
        assertNotEquals(create, createDigest(1301, 13201, 13402, "req-1", "WEIGHING", 21001L,
                "WEIGHING_QUALITY", sourceDigest, "标题", "描述", 2));
        assertNotEquals(create, createDigest(1301, 13201, 13401, "req-1", "WEIGHING", 21001L,
                "WEIGHING_QUALITY", sourceDigest, "标题", "描述", 3));
        assertNotEquals(create, createDigest(1301, 13201, 13401, "req-1", "WEIGHING", 21001L,
                "WEIGHING_QUALITY", "b".repeat(64), "标题", "描述", 2));

        String manual = createDigest(1301, 13201, 13401, "req-2", "MANUAL", null,
                "MANUAL", null, "人工问题", "人工描述", 1);
        assertNotEquals(create, manual);

        String transition = transitionDigest(1301, 13201, 13401, "req-3", 9001, 1,
                Action.RESOLVE, "已处理");
        assertEquals(transition, transitionDigest(1301, 13201, 13401, "req-3", 9001, 1,
                Action.RESOLVE, "已处理"));
        assertNotEquals(transition, transitionDigest(1301, 13201, 13401, "req-3", 9001, 2,
                Action.RESOLVE, "已处理"));
        assertNotEquals(transition, transitionDigest(1301, 13201, 13401, "req-3", 9001, 1,
                Action.CLOSE, "已处理"));

        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                sha256Hex("abc"));
    }

    private static void assertTransition(int status, Action action, int toStatus, Integer marker, int version) {
        Transition result = transition(status, 1, action);
        assertEquals(toStatus, result.toStatus());
        assertEquals(marker, result.activeMarker());
        assertEquals(version, result.version());
    }

    private static void assertBadRequest(org.junit.jupiter.api.function.Executable action) {
        ServiceException error = assertThrows(ServiceException.class, action);
        assertEquals(400, error.getCode());
    }

    private static void assertConflict(org.junit.jupiter.api.function.Executable action) {
        ServiceException error = assertThrows(ServiceException.class, action);
        assertEquals(409, error.getCode());
    }
}
