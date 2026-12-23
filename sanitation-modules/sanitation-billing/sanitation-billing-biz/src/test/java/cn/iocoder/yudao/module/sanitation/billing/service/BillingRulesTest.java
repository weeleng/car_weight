package cn.iocoder.yudao.module.sanitation.billing.service;

import cn.iocoder.yudao.module.sanitation.operation.api.BillingSourceApi.Detail;
import cn.iocoder.yudao.module.sanitation.operation.api.BillingSourceApi.Header;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BillingRulesTest {
    @Test
    void supplementsRoundTheCumulativeAmountOnce() {
        var price = d("5.000000");
        var increment = d("0.001");
        assertEquals(d("0.01"), BillingRules.incremental(d("0"), d("0"), increment, price));
        assertEquals(d("0.00"), BillingRules.incremental(increment, d("0.01"), increment, price));
        assertEquals(d("0.01"), BillingRules.incremental(d("0.002"), d("0.01"), increment, price));
        assertThrows(IllegalArgumentException.class,
                () -> BillingRules.incremental(d("0.001"), d("0.00"), increment, price));
        assertThrows(IllegalArgumentException.class, () -> BillingRules.decimal("1e2", 18, 6, false));
        assertThrows(IllegalArgumentException.class, () -> BillingRules.decimal("0.001", 18, 2, true));
        assertEquals(LocalDateTime.parse("2026-11-30T16:00"), BillingRules.utcStart(YearMonth.of(2026, 12)));
    }

    @Test
    void aggregateIsChargedOnceAndCannotBeSplitAmongProducers() {
        var first = detail(1, 1, 5, null);
        var second = detail(2, 2, 5, null);
        var allocation = BillingRules.classify(header("DOUBLE_BIN_AGGREGATE", first, second)).allocations();
        assertEquals(1, allocation.size());
        assertEquals(0, allocation.get(0).detailId());
        assertEquals(2, allocation.get(0).sources().size());
        assertTrue(BillingRules.classify(header("DOUBLE_BIN_AGGREGATE", first, detail(2, 2, 6, null))).blocked());
    }

    @Test
    void independentDetailsMustReconcileWithTheParent() {
        var first = detail(1, 1, 5, d("1.000"));
        var second = detail(2, 2, 6, d("2.000"));
        assertEquals(2, BillingRules.classify(header("DOUBLE_BIN_INDEPENDENT", first, second)).allocations().size());
        assertTrue(BillingRules.classify(header("DOUBLE_BIN_INDEPENDENT", first, detail(2, 2, 6, d("1")))).blocked());
    }

    private static Header header(String mode, Detail... rows) {
        return new Header(1, LocalDateTime.parse("2026-11-15T00:00"), null, "VERIFIED_DEVICE_TIME",
                true, "OTHER", mode, 10L, 1, "CONFIRMED", d("3.000"), rows.length, null, List.of(rows));
    }

    private static Detail detail(long id, int no, long producer, BigDecimal weight) {
        return new Detail(id, no, no, weight, "CONFIRMED", producer, "隔离测试主体", null, null);
    }

    private static BigDecimal d(String value) {
        return new BigDecimal(value);
    }
}
