package cn.iocoder.yudao.module.sanitation.billing.service.settlement;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.settlement.CustomerBillMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class CustomerBillService {
    private final BillingSettlementPermissions permissions;
    private final CustomerBillMapper bills;
    private final BillingSettlementCommandSupport commands;

    public record ScopeRow(String projectId, String projectName, String producerId, String producerName) {}
    public record ScopePage(List<ScopeRow> list, long total) {}
    public record BillRow(String id, String projectId, String producerId, String producerNameSnapshot,
                          String month, int runType, String amount, Integer paidStatus, Integer invoiceStatus,
                          String receiptDate, String invoiceDate, boolean applicable) {}
    public record BillPage(List<BillRow> list, long total, String confirmedOriginal,
                           String confirmedAdjustment, String confirmedReceivable) {}
    public record LineRow(String id, int lineType, String wasteType, String weightKg,
                          String unitPrice, String amount) {}
    public record LinePage(List<LineRow> list, long total) {}
    public record BillDetail(BillRow customerBill, LinePage lines) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public ScopePage scopes(Integer pageNo, Integer pageSize) {
        BillingSettlementRules.Paging paging = BillingSettlementRules.paging(pageNo, pageSize);
        long tenant = permissions.requireCustomer();
        long user = permissions.actor();
        var asOf = commands.nowUtc();
        long total = bills.scopesCount(tenant, user, asOf);
        var rows = bills.scopesPage(tenant, user, asOf, paging.pageSize(), paging.offset()).stream()
                .map(row -> new ScopeRow(Long.toString(row.projectId()), row.projectName(),
                        Long.toString(row.producerId()), row.producerName()))
                .toList();
        return new ScopePage(rows, total);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public BillPage bills(String projectText, String producerText, String monthText,
                          Integer pageNo, Integer pageSize) {
        long project = BillingSettlementRules.id(projectText, "项目编号");
        long producer = BillingSettlementRules.id(producerText, "责任主体编号");
        LocalDate month = BillingSettlementRules.month(monthText);
        BillingSettlementRules.Paging paging = BillingSettlementRules.paging(pageNo, pageSize);
        long tenant = permissions.requireCustomer();
        long user = permissions.actor();
        var asOf = commands.nowUtc();
        requireGrant(tenant, project, producer, user, asOf);
        long total = bills.billsCount(tenant, project, producer, user, asOf, month);
        var totals = bills.billsTotals(tenant, project, producer, user, asOf, month);
        var rows = bills.bills(tenant, project, producer, user, asOf, month,
                        paging.pageSize(), paging.offset()).stream()
                .map(this::billRow).toList();
        BigDecimal original = totals.confirmedOriginal().setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal adjustment = totals.confirmedAdjustment().setScale(2, RoundingMode.UNNECESSARY);
        return new BillPage(rows, total, original.toPlainString(), adjustment.toPlainString(),
                original.add(adjustment).setScale(2, RoundingMode.UNNECESSARY).toPlainString());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public BillDetail billDetail(String projectText, String producerText, String billText,
                                 Integer pageNo, Integer pageSize) {
        long project = BillingSettlementRules.id(projectText, "项目编号");
        long producer = BillingSettlementRules.id(producerText, "责任主体编号");
        long bill = BillingSettlementRules.id(billText, "账单编号");
        BillingSettlementRules.Paging paging = BillingSettlementRules.paging(pageNo, pageSize);
        long tenant = permissions.requireCustomer();
        long user = permissions.actor();
        var asOf = commands.nowUtc();
        requireGrant(tenant, project, producer, user, asOf);
        var selected = bills.billDetail(tenant, project, producer, user, asOf, bill);
        if (selected == null) throw exception(GlobalErrorCodeConstants.NOT_FOUND);
        long total = bills.linesCount(tenant, project, producer, user, asOf, bill);
        var lines = bills.lines(tenant, project, producer, user, asOf, bill,
                        paging.pageSize(), paging.offset()).stream()
                .map(line -> new LineRow(Long.toString(line.id()), line.lineType(), line.wasteType(),
                        decimal(line.weightKg(), 3), decimal(line.unitPrice(), 6), decimal(line.amount(), 2)))
                .toList();
        return new BillDetail(billRow(selected), new LinePage(lines, total));
    }

    private void requireGrant(long tenant, long project, long producer, long user, java.time.LocalDateTime asOf) {
        if (bills.activeGrant(tenant, project, producer, user, asOf) != 1L) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        }
    }

    private BillRow billRow(CustomerBillMapper.BillRow row) {
        boolean applicable = row.amount().signum() > 0;
        Integer paid = applicable ? (row.stateVersion() == null ? 0 : row.paidStatus()) : null;
        Integer invoice = applicable ? (row.stateVersion() == null ? 0 : row.invoiceStatus()) : null;
        return new BillRow(Long.toString(row.id()), Long.toString(row.projectId()),
                Long.toString(row.producerId()), row.producerNameSnapshot(),
                YearMonth.from(row.serviceMonth()).toString(), row.runType(), decimal(row.amount(), 2),
                paid, invoice, paid != null && paid == 1 && row.receiptDate() != null ? row.receiptDate().toString() : null,
                invoice != null && invoice == 1 && row.invoiceDate() != null ? row.invoiceDate().toString() : null,
                applicable);
    }

    private static String decimal(BigDecimal value, int scale) {
        return value == null ? null : value.setScale(scale, RoundingMode.UNNECESSARY).toPlainString();
    }
}
