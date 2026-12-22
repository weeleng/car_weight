package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.CollectionTaskSaveReqVO.Point;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CollectionRulesTest {
    @Test
    void matchingUsesTheUtcHalfOpenWindowAcrossMidnight() {
        var from = CollectionRules.utc(OffsetDateTime.parse("2026-12-22T23:30:00.125+08:00"));
        var to = CollectionRules.utc(OffsetDateTime.parse("2026-12-23T00:30:00.125+08:00"));
        assertEquals(LocalDateTime.parse("2026-12-22T15:30:00.125"), from);
        assertTrue(CollectionRules.contains(from, to, from));
        assertTrue(CollectionRules.contains(from, to, to.minusNanos(1_000_000)));
        assertFalse(CollectionRules.contains(from, to, to));
        assertFalse(CollectionRules.contains(from, to, null));
        assertThrows(ServiceException.class, () -> CollectionRules.utc(
                OffsetDateTime.parse("2026-12-22T23:30:00.125001+08:00")));
    }

    @Test
    void objectSelectionRejectsDuplicatesAndWholeProducerWithSource() {
        var parent = new Point(100L, null, 1);
        var first = new Point(100L, 101L, 2);
        var second = new Point(100L, 102L, 1);
        assertDoesNotThrow(() -> CollectionRules.distinctPoints(List.of(first, second)));
        assertThrows(ServiceException.class, () -> CollectionRules.distinctPoints(List.of(first, first)));
        assertThrows(ServiceException.class, () -> CollectionRules.distinctPoints(List.of(parent, first)));
        assertThrows(ServiceException.class, () -> CollectionRules.distinctPoints(List.of(first, parent)));
    }
}
