package cn.iocoder.yudao.module.sanitation.billing.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.*;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.*;
import cn.iocoder.yudao.module.sanitation.operation.api.BillingSourceApi;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.module.sanitation.billing.service.BillingCommandSupport.require;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class BillingLedgerService {
    private final ProjectAccessApi access;
    private final BillingBillMapper bills;
    private final BillingRunMapper runs;
    private final BillingRunService runService;
    private final BillingLineMapper lines;
    private final BillingBasisMapper bases;
    private final BillingClaimMapper claims;
    private final BillingSourceApi source;
    private final BillingCommandSupport snapshots;

    public record BillRow(String id, String producerId, String producer, String runId, int runType, int status,
                          String month, String originalAmount, String adjustmentAmount) {}
    public record BillPage(List<BillRow> list, long total, String confirmedOriginal,
                           String confirmedAdjustment, String confirmedReceivable) {}
    public record BillDetail(BillingBillDO bill, BillingRunDO run, PageResult<BillingLineDO> lines) {}
    public record BasisRow(BillingBasisDO basis, String originalReviewId, Integer originalReviewVersion,
                           String currentReviewId, Integer currentReviewVersion, boolean changed) {}

    public PageResult<BillingRunDO> runs(long project, YearMonth month, int page, int size) {
        access.requireProject(project);
        var result = runs.selectPage(new Page<>(page,size), Wrappers.<BillingRunDO>lambdaQuery()
                .eq(BillingRunDO::getTenantId, access.requireTenant()).eq(BillingRunDO::getProjectId, project)
                .eq(BillingRunDO::getServiceMonth, month.atDay(1)).orderByDesc(BillingRunDO::getId));
        return new PageResult<>(result.getRecords(), result.getTotal());
    }

    public BillPage bills(long project, YearMonth month, Long producer, int page, int size, boolean export) {
        access.requireProject(project);
        long tenant = access.requireTenant();
        long total = bills.countRows(tenant, project, month.atDay(1), producer);
        require(!export || total <= 10000);
        var rows = bills.pageRows(tenant, project, month.atDay(1), producer, export ? 10001 : size,
                export ? 0 : (long) (page - 1) * size);
        require(!export || rows.size() <= 10000);
        var totals = bills.totals(tenant, project, month.atDay(1), producer);
        return new BillPage(rows.stream().map(r -> new BillRow(Long.toString(r.id()), Long.toString(r.producerId()),
                r.producer(), Long.toString(r.runId()), r.runType(), r.status(), YearMonth.from(r.serviceMonth()).toString(),
                r.runType() == 2 ? null : r.amount().toPlainString(), r.runType() == 2 ? r.amount().toPlainString() : null)).toList(), total,
                totals.original().setScale(2).toPlainString(), totals.adjustment().setScale(2).toPlainString(),
                totals.original().add(totals.adjustment()).setScale(2).toPlainString());
    }

    public BillDetail bill(long project, long id, int page, int size) {
        access.requireProject(project);
        long tenant = access.requireTenant();
        var bill = bills.selectOne(Wrappers.<BillingBillDO>lambdaQuery().eq(BillingBillDO::getTenantId, tenant)
                .eq(BillingBillDO::getProjectId, project).eq(BillingBillDO::getId, id));
        require(bill != null);
        var run = runService.run(tenant, project, bill.getRunId(), false);
        var rows = lines.selectPage(new Page<>(page,size), Wrappers.<BillingLineDO>lambdaQuery()
                .eq(BillingLineDO::getTenantId, tenant).eq(BillingLineDO::getProjectId, project)
                .eq(BillingLineDO::getBillId, id).orderByAsc(BillingLineDO::getId));
        return new BillDetail(bill, run, new PageResult<>(rows.getRecords(), rows.getTotal()));
    }

    public PageResult<BasisRow> basis(long project, long lineId, int page, int size) {
        access.requireProject(project);
        long tenant = access.requireTenant();
        var line = lines.selectOne(Wrappers.<BillingLineDO>lambdaQuery().eq(BillingLineDO::getTenantId, tenant)
                .eq(BillingLineDO::getProjectId, project).eq(BillingLineDO::getId, lineId));
        require(line != null);
        var rows = bases.selectPage(new Page<>(page,size), Wrappers.<BillingBasisDO>lambdaQuery()
                .eq(BillingBasisDO::getTenantId, tenant).eq(BillingBasisDO::getProjectId, project)
                .eq(BillingBasisDO::getLineId, lineId).orderByAsc(BillingBasisDO::getId));
        var claimIds = rows.getRecords().stream().map(BillingBasisDO::getClaimId).filter(Objects::nonNull).distinct().toList();
        var original = claimIds.isEmpty() ? Map.<Long,BillingClaimDO>of() : claims.selectList(
                Wrappers.<BillingClaimDO>lambdaQuery().eq(BillingClaimDO::getTenantId, tenant)
                        .eq(BillingClaimDO::getProjectId, project).in(BillingClaimDO::getId, claimIds))
                .stream().collect(Collectors.toMap(BillingClaimDO::getId, x -> x));
        var current = source.readClaims(tenant, project, original.values().stream().map(BillingClaimDO::getWeighingId).distinct().toList())
                .stream().collect(Collectors.toMap(BillingSourceApi.Header::weighingId, x -> x));
        return new PageResult<>(rows.getRecords().stream().map(row -> {
            if (row.getClaimId() == null) return new BasisRow(row, null, null, null, null, false);
            var claim = original.get(row.getClaimId());
            require(claim != null);
            var now = current.get(claim.getWeighingId());
            var prior = snapshots.decode(claim.getSourceSnapshot()).get("delivery");
            var delivery = now == null ? null : now.delivery();
            boolean changedDelivery = prior == null || prior.isNull() ? delivery != null : delivery == null
                    || !prior.get("revisionId").asText().equals(Long.toString(delivery.revisionId()))
                    || !prior.get("basis").asText().equals(delivery.basisDigest());
            return new BasisRow(row, claim.getReviewId().toString(), claim.getReviewRevision(),
                    now == null ? null : Objects.toString(now.reviewId(), null), now == null ? null : now.reviewRevision(),
                    now == null || !Objects.equals(claim.getReviewId(), now.reviewId()) || changedDelivery);
        }).toList(), rows.getTotal());
    }
}
