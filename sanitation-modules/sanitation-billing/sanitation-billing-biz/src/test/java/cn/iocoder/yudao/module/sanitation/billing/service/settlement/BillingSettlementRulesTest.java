package cn.iocoder.yudao.module.sanitation.billing.service.settlement;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BillingSettlementRulesTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

    @Test
    void strictIdentifiersVersionsMonthsAndPagingAreBounded() {
        assertEquals(42L, BillingSettlementRules.id("42", "编号"));
        assertEquals(0L, BillingSettlementRules.version("0", "版本"));
        assertEquals(9223372036854775807L,
                BillingSettlementRules.version("9223372036854775807", "版本"));
        assertEquals(LocalDate.of(2026, 2, 1), BillingSettlementRules.month("2026-02"));
        assertEquals(99_999L, BillingSettlementRules.paging(100_000, 1).offset());
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.id("01", "编号"));
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.version("00", "版本"));
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.version("9223372036854775808", "版本"));
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.month("2026-13"));
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.month("0999-12"));
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.paging(100_001, 20));
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.paging(1, 101));
    }

    @Test
    void markingAndResetFieldsAreMutuallyStrict() {
        var paid = BillingSettlementRules.action(1, "  核实全额到账  ", "2026-12-20", 2, "  ", null, null, TODAY);
        assertEquals(1, paid.action());
        assertEquals(LocalDate.of(2026, 12, 20), paid.receiptDate());
        assertEquals(2, paid.receiptMethod());
        assertNull(paid.receiptRef());
        assertEquals("核实全额到账", paid.reason());

        var invoiced = BillingSettlementRules.action(3, "外部已开票", null, null, null, "2026-12-21", "INV-1", TODAY);
        assertEquals(LocalDate.of(2026, 12, 21), invoiced.invoiceDate());
        assertEquals("INV-1", invoiced.invoiceRef());

        assertThrows(RuntimeException.class,
                () -> BillingSettlementRules.action(1, "x", "2026-12-20", 1, null, "2026-12-20", null, TODAY));
        assertThrows(RuntimeException.class,
                () -> BillingSettlementRules.action(2, "x", null, null, "ref", null, null, TODAY));
        assertThrows(RuntimeException.class,
                () -> BillingSettlementRules.action(3, "x", null, null, null, "2026-12-26", null, TODAY));
        assertThrows(RuntimeException.class,
                () -> BillingSettlementRules.action(4, "x", null, null, null, "2026-12-20", null, TODAY));
        assertThrows(RuntimeException.class,
                () -> BillingSettlementRules.action(1, "x", "2026-12-20", 3, null, null, null, TODAY));
        assertThrows(RuntimeException.class,
                () -> BillingSettlementRules.optionalRef("line1\nline2"));
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.requestId("not-a-uuid"));
    }

    @Test
    void paidAndInvoiceTransitionsAreIndependentAndRejectInvalidStates() {
        var markPaid = BillingSettlementRules.action(1, "到账", "2026-12-20", 1, "BANK-1", null, null, TODAY);
        assertEquals(1, BillingSettlementRules.apply(markPaid, 0, 0).action());
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.apply(markPaid, 1, 0));

        var markInvoice = BillingSettlementRules.action(3, "已开票", null, null, null, "2026-12-21", null, TODAY);
        assertEquals(3, BillingSettlementRules.apply(markInvoice, 0, 0).action());
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.apply(markInvoice, 0, 1));

        var resetPaid = BillingSettlementRules.action(2, "录入错误", null, null, null, null, null, TODAY);
        assertNull(BillingSettlementRules.apply(resetPaid, 1, 1).receiptDate());
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.apply(resetPaid, 0, 1));

        var resetInvoice = BillingSettlementRules.action(4, "发票作废更正", null, null, null, null, null, TODAY);
        assertNull(BillingSettlementRules.apply(resetInvoice, 1, 1).invoiceDate());
        assertThrows(RuntimeException.class, () -> BillingSettlementRules.apply(resetInvoice, 1, 0));
    }

    @Test
    void snapshotUsesStableFieldsAndStringVersions() {
        Map<String, Object> value = BillingSettlementRules.snapshotMap(7, 1, LocalDate.of(2026, 12, 20), 1,
                "R-1", 0, null, null);
        assertEquals("7", value.get("version"));
        assertEquals(1, value.get("paidStatus"));
        assertEquals("2026-12-20", value.get("receiptDate"));
        assertNull(value.get("invoiceDate"));
        assertEquals(java.util.List.of("version", "paidStatus", "receiptDate", "receiptMethod", "receiptRef",
                "invoiceStatus", "invoiceDate", "invoiceRef"), java.util.List.copyOf(value.keySet()));
    }
}
