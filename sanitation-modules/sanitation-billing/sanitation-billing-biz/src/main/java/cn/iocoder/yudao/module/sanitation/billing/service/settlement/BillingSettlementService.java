package cn.iocoder.yudao.module.sanitation.billing.service.settlement;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.settlement.BillSettlementDO;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.settlement.BillSettlementLogDO;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.settlement.BillSettlementLogMapper;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.settlement.BillSettlementMapper;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;
import static cn.iocoder.yudao.module.sanitation.billing.service.settlement.BillingSettlementRules.REQUEST_CONFLICT;
import static cn.iocoder.yudao.module.sanitation.billing.service.settlement.BillingSettlementRules.STATE_CONFLICT;
import static cn.iocoder.yudao.module.sanitation.billing.service.settlement.BillingSettlementRules.VERSION_CONFLICT;

@Service
@RequiredArgsConstructor
public class BillingSettlementService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final BillingSettlementPermissions permissions;
    private final ProjectAccessApi access;
    private final BillSettlementMapper settlements;
    private final BillSettlementLogMapper logs;
    private final BillingSettlementCommandSupport commands;

    public record StatusRow(String billId, boolean applicable, String version, Integer paidStatus,
                            String receiptDate, Integer receiptMethod, String receiptRef,
                            Integer invoiceStatus, String invoiceDate, String invoiceRef) {}
    public record LogRow(String id, String billId, int action, String actorUserId, String actedAt,
                         String billAmount, String fromVersion, String toVersion,
                         JsonNode before, JsonNode after, String reason) {}
    public record LogPage(List<LogRow> list, long total) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public List<StatusRow> statusBatch(String projectText, List<String> billTexts) {
        long project = BillingSettlementRules.id(projectText, "项目编号");
        if (billTexts == null || billTexts.isEmpty() || billTexts.size() > BillingSettlementRules.MAX_BATCH) {
            throw invalidParamException("无效账单批量");
        }
        List<Long> ids = new ArrayList<>(billTexts.size());
        var unique = new HashSet<Long>();
        for (String value : billTexts) {
            long id = BillingSettlementRules.id(value, "账单编号");
            if (!unique.add(id)) throw invalidParamException("账单编号不得重复");
            ids.add(id);
        }
        long tenant = permissions.requireProjectQuery(project);
        var facts = settlements.selectStatuses(tenant, project, ids);
        if (facts.size() != ids.size()) throw exception(GlobalErrorCodeConstants.NOT_FOUND);
        Map<Long, BillSettlementMapper.StatusFact> byId = new LinkedHashMap<>();
        facts.forEach(row -> byId.put(row.billId(), row));
        return ids.stream().map(byId::get).map(this::status).toList();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public LogPage history(String projectText, String billText, Integer pageNo, Integer pageSize) {
        long project = BillingSettlementRules.id(projectText, "项目编号");
        long bill = BillingSettlementRules.id(billText, "账单编号");
        BillingSettlementRules.Paging paging = BillingSettlementRules.paging(pageNo, pageSize);
        long tenant = permissions.requireProjectQuery(project);
        if (settlements.selectBillFact(tenant, project, bill) == null) {
            throw exception(GlobalErrorCodeConstants.NOT_FOUND);
        }
        var query = Wrappers.<BillSettlementLogDO>lambdaQuery()
                .eq(BillSettlementLogDO::getTenantId, tenant).eq(BillSettlementLogDO::getProjectId, project)
                .eq(BillSettlementLogDO::getBillId, bill)
                .orderByDesc(BillSettlementLogDO::getId);
        var result = logs.selectPage(new Page<>(paging.pageNo(), paging.pageSize()), query);
        return new LogPage(result.getRecords().stream().map(row -> new LogRow(
                row.getId().toString(), row.getBillId().toString(), row.getAction(),
                row.getActorUserId().toString(), commands.time(row.getActedAt()),
                row.getBillAmount().setScale(2, RoundingMode.UNNECESSARY).toPlainString(),
                row.getFromVersion().toString(), row.getToVersion().toString(),
                commands.decode(row.getBeforeSnapshot()), commands.decode(row.getAfterSnapshot()),
                row.getReason())).toList(), result.getTotal());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public StatusRow transition(String projectText, String billText, String expectedText,
                                String requestIdText, Integer action, String reasonText,
                                String receiptDateText, Integer receiptMethod, String receiptRefText,
                                String invoiceDateText, String invoiceRefText) {
        long project = BillingSettlementRules.id(projectText, "项目编号");
        if (action == null || action < BillingSettlementRules.ACTION_MARK_PAID
                || action > BillingSettlementRules.ACTION_RESET_INVOICED) {
            throw invalidParamException("无效动作");
        }

        long tenant = permissions.requireSettlementWrite(project, action);
        long actor = permissions.actor();
        access.lockProject(project);
        commands.requireLockTransaction();
        tenant = permissions.requireSettlementWrite(project, action);
        long lockedActor = permissions.actor();
        if (actor != lockedActor) throw exception(GlobalErrorCodeConstants.FORBIDDEN);

        long bill = BillingSettlementRules.id(billText, "账单编号");
        long expected = BillingSettlementRules.version(expectedText, "预期版本");
        String requestId = BillingSettlementRules.requestId(requestIdText);
        var now = commands.nowUtc();
        LocalDate today = now.atOffset(ZoneOffset.UTC).atZoneSameInstant(BUSINESS_ZONE).toLocalDate();
        var validated = BillingSettlementRules.action(action, reasonText,
                receiptDateText, receiptMethod, receiptRefText, invoiceDateText, invoiceRefText, today);

        String digest = commands.digest(
                Long.toString(tenant), Long.toString(project), Long.toString(actor),
                Integer.toString(validated.action()), Long.toString(bill), Long.toString(expected),
                validated.reason(),
                validated.receiptDate() == null ? null : validated.receiptDate().toString(),
                validated.receiptMethod(), validated.receiptRef(),
                validated.invoiceDate() == null ? null : validated.invoiceDate().toString(),
                validated.invoiceRef(), requestId);
        BillSettlementLogDO prior = logs.selectByRequest(tenant, project, requestId);
        if (prior != null) {
            if (!prior.getActorUserId().equals(actor) || !prior.getRequestSha256().equals(digest)
                    || !prior.getBillId().equals(bill) || !prior.getAction().equals(validated.action())) {
                throw exception(REQUEST_CONFLICT);
            }
            return status(bill, true, commands.decodeSnapshot(prior.getAfterSnapshot()));
        }

        BillSettlementMapper.BillFact fact = settlements.selectBillFact(tenant, project, bill);
        if (fact == null) throw exception(GlobalErrorCodeConstants.NOT_FOUND);
        if (fact.runStatus() != 1 || fact.amount().signum() <= 0) throw exception(STATE_CONFLICT);
        BillSettlementDO current = settlements.selectForUpdate(tenant, project, bill);
        long currentVersion = current == null ? 0L : current.getVersion();
        if (currentVersion != expected) throw exception(VERSION_CONFLICT);
        if (currentVersion == Long.MAX_VALUE) throw exception(VERSION_CONFLICT);
        int paid = current == null ? 0 : current.getPaidStatus();
        int invoice = current == null ? 0 : current.getInvoiceStatus();
        LocalDate receiptDate = current == null ? null : current.getReceiptDate();
        Integer method = current == null ? null : current.getReceiptMethod();
        String receiptRef = current == null ? null : current.getReceiptRef();
        LocalDate invoiceDate = current == null ? null : current.getInvoiceDate();
        String invoiceRef = current == null ? null : current.getInvoiceRef();
        var applied = BillingSettlementRules.apply(validated, paid, invoice);
        switch (applied.action()) {
            case BillingSettlementRules.ACTION_MARK_PAID -> {
                paid = 1;
                receiptDate = applied.receiptDate();
                method = applied.receiptMethod();
                receiptRef = applied.receiptRef();
            }
            case BillingSettlementRules.ACTION_RESET_PAID -> {
                paid = 0;
                receiptDate = null;
                method = null;
                receiptRef = null;
            }
            case BillingSettlementRules.ACTION_MARK_INVOICED -> {
                invoice = 1;
                invoiceDate = applied.invoiceDate();
                invoiceRef = applied.invoiceRef();
            }
            case BillingSettlementRules.ACTION_RESET_INVOICED -> {
                invoice = 0;
                invoiceDate = null;
                invoiceRef = null;
            }
            default -> throw exception(STATE_CONFLICT);
        }
        long nextVersion = currentVersion + 1L;
        String before = commands.encode(BillingSettlementRules.snapshotMap(currentVersion, current == null ? 0 : paidBefore(current),
                current == null ? null : current.getReceiptDate(), current == null ? null : current.getReceiptMethod(),
                current == null ? null : current.getReceiptRef(), current == null ? 0 : invoiceBefore(current),
                current == null ? null : current.getInvoiceDate(), current == null ? null : current.getInvoiceRef()));
        String after = commands.encode(BillingSettlementRules.snapshotMap(nextVersion, paid, receiptDate, method,
                receiptRef, invoice, invoiceDate, invoiceRef));

        if (current == null) {
            BillSettlementDO row = new BillSettlementDO();
            row.setTenantId(tenant);
            row.setProjectId(project);
            row.setBillId(bill);
            row.setVersion(nextVersion);
            row.setPaidStatus(paid);
            row.setReceiptDate(receiptDate);
            row.setReceiptMethod(method);
            row.setReceiptRef(receiptRef);
            row.setInvoiceStatus(invoice);
            row.setInvoiceDate(invoiceDate);
            row.setInvoiceRef(invoiceRef);
            row.setCreator(Long.toString(actor));
            row.setUpdater(Long.toString(actor));
            settlements.insert(row);
        } else if (settlements.casUpdate(tenant, project, bill, currentVersion, nextVersion,
                paid, receiptDate, method, receiptRef, invoice, invoiceDate, invoiceRef) != 1) {
            throw exception(VERSION_CONFLICT);
        }

        BillSettlementLogDO entry = new BillSettlementLogDO();
        entry.setTenantId(tenant);
        entry.setProjectId(project);
        entry.setBillId(bill);
        entry.setRequestId(requestId);
        entry.setRequestSha256(digest);
        entry.setActorUserId(actor);
        entry.setAction(applied.action());
        entry.setBillAmount(fact.amount().setScale(2, RoundingMode.UNNECESSARY));
        entry.setFromVersion(currentVersion);
        entry.setToVersion(nextVersion);
        entry.setBeforeSnapshot(before);
        entry.setAfterSnapshot(after);
        entry.setReason(applied.reason());
        entry.setActedAt(now);
        entry.setCreator(Long.toString(actor));
        entry.setUpdater(Long.toString(actor));
        logs.insert(entry);
        return new StatusRow(Long.toString(bill), true, Long.toString(nextVersion),
                paid, receiptDate == null ? null : receiptDate.toString(), method, receiptRef,
                invoice, invoiceDate == null ? null : invoiceDate.toString(), invoiceRef);
    }

    private static int paidBefore(BillSettlementDO row) {
        return row.getPaidStatus() == null ? 0 : row.getPaidStatus();
    }

    private static int invoiceBefore(BillSettlementDO row) {
        return row.getInvoiceStatus() == null ? 0 : row.getInvoiceStatus();
    }

    private StatusRow status(BillSettlementMapper.StatusFact row) {
        boolean applicable = row.runStatus() == 1 && row.amount().signum() > 0;
        if (!applicable) return new StatusRow(Long.toString(row.billId()), false, null,
                null, null, null, null, null, null, null);
        int paid = row.version() == null ? 0 : row.paidStatus();
        int invoice = row.version() == null ? 0 : row.invoiceStatus();
        return new StatusRow(Long.toString(row.billId()), true,
                row.version() == null ? "0" : row.version().toString(), paid,
                paid == 1 && row.receiptDate() != null ? row.receiptDate().toString() : null,
                paid == 1 ? row.receiptMethod() : null, paid == 1 ? row.receiptRef() : null,
                invoice, invoice == 1 && row.invoiceDate() != null ? row.invoiceDate().toString() : null,
                invoice == 1 ? row.invoiceRef() : null);
    }

    private static StatusRow status(long bill, boolean applicable, BillingSettlementRules.Snapshot value) {
        return new StatusRow(Long.toString(bill), applicable, Long.toString(value.version()), value.paidStatus(),
                value.receiptDate() == null ? null : value.receiptDate().toString(), value.receiptMethod(),
                value.receiptRef(), value.invoiceStatus(),
                value.invoiceDate() == null ? null : value.invoiceDate().toString(), value.invoiceRef());
    }
}
