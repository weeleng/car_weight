package cn.iocoder.yudao.module.sanitation.billing.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.sanitation.billing.controller.admin.vo.BillingVO.Query;
import cn.iocoder.yudao.module.sanitation.billing.service.*;
import cn.iocoder.yudao.module.sanitation.billing.service.BillingCommandSupport.Command;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.module.sanitation.billing.service.BillingCommandSupport.id;
import static cn.iocoder.yudao.module.sanitation.billing.service.BillingRunService.month;

@RestController
@RequestMapping("/sanitation/billing")
@RequiredArgsConstructor
@Validated
public class BillingController {
    private static final String QUERY = "@ss.hasPermission('sanitation:billing:query')";
    private final BillingContractService config;
    private final BillingRunService workbench;
    private final BillingLedgerService ledger;

    @GetMapping("/contracts") @PreAuthorize(QUERY)
    public CommonResult<?> contracts(@Valid Query q) {
        return success(config.contracts(id(q.getProjectId()), q.getPageNo(), q.getPageSize()));
    }

    @GetMapping("/rules") @PreAuthorize(QUERY)
    public CommonResult<?> rules(@Valid Query q) {
        return success(config.rules(id(q.getProjectId()), q.getPageNo(), q.getPageSize()));
    }

    @GetMapping("/preview") @PreAuthorize(QUERY + " && @ss.hasPermission('sanitation:billing:preview')")
    public CommonResult<?> preview(@Valid Query q, @RequestParam int runType,
                                   @RequestParam(required=false) String runId,
                                   @RequestParam(required=false) String originalLineId,
                                   @RequestParam(required=false) String weightDifference) {
        if (runType == 2) return success(workbench.adjustmentPreview(id(q.getProjectId()), id(originalLineId), weightDifference));
        return success(workbench.preview(id(q.getProjectId()), month(q.getMonth()), runType, q.getPageNo(),
                q.getPageSize(), runId == null ? null : id(runId)));
    }

    @GetMapping("/runs") @PreAuthorize(QUERY)
    public CommonResult<?> runs(@Valid Query q) {
        return success(ledger.runs(id(q.getProjectId()), month(q.getMonth()), q.getPageNo(), q.getPageSize()));
    }

    @GetMapping("/bills") @PreAuthorize(QUERY)
    public CommonResult<?> bills(@Valid Query q) {
        return success(ledger.bills(id(q.getProjectId()), month(q.getMonth()), producer(q), q.getPageNo(), q.getPageSize(), false));
    }

    @GetMapping("/bill-detail") @PreAuthorize(QUERY)
    public CommonResult<?> bill(@Valid Query q, @RequestParam String id) {
        return success(ledger.bill(id(q.getProjectId()), id(id), q.getPageNo(), q.getPageSize()));
    }

    @GetMapping("/basis") @PreAuthorize(QUERY)
    public CommonResult<?> basis(@Valid Query q, @RequestParam String lineId) {
        return success(ledger.basis(id(q.getProjectId()), id(lineId), q.getPageNo(), q.getPageSize()));
    }

    @GetMapping("/export") @PreAuthorize(QUERY + " && @ss.hasPermission('sanitation:billing:export')")
    public void export(@Valid Query q, HttpServletResponse response) throws IOException {
        var rows = ledger.bills(id(q.getProjectId()), month(q.getMonth()), producer(q), 1, 100, true).list()
                .stream().map(x -> new BillingExportRow(x.id(), BillingExportRow.safeText(x.producer()), x.month(),
                    switch (x.status()) { case 0 -> "草稿"; case 1 -> "确认"; default -> "作废"; },
                    x.originalAmount(), x.adjustmentAmount())).toList();
        ExcelUtils.write(response,"计费应收台账.xlsx","账单",BillingExportRow.class,rows);
    }

    @PostMapping("/contract/save") @PreAuthorize("@ss.hasPermission('sanitation:billing:contract')")
    public CommonResult<?> saveContract(@RequestBody BillingContractService.ContractInput input) {
        return success(config.saveContract(input, false));
    }

    @PostMapping("/contract/replace") @PreAuthorize("@ss.hasPermission('sanitation:billing:contract')")
    public CommonResult<?> replaceContract(@RequestBody BillingContractService.ContractInput input) {
        return success(config.saveContract(input, true));
    }

    @PostMapping("/rule/save") @PreAuthorize("@ss.hasPermission('sanitation:billing:rule')")
    public CommonResult<?> saveRule(@RequestBody BillingContractService.RuleInput input) {
        return success(config.saveRule(input, false));
    }

    @PostMapping("/rule/replace") @PreAuthorize("@ss.hasPermission('sanitation:billing:rule')")
    public CommonResult<?> replaceRule(@RequestBody BillingContractService.RuleInput input) {
        return success(config.saveRule(input, true));
    }

    @PostMapping("/run/generate") @PreAuthorize("@ss.hasPermission('sanitation:billing:generate')")
    public CommonResult<?> generate(@RequestBody BillingRunService.Generation input) {
        return success(workbench.generate(input));
    }

    @PostMapping("/run/confirm") @PreAuthorize("@ss.hasPermission('sanitation:billing:confirm')")
    public CommonResult<?> confirm(@RequestBody Command input) {
        return success(workbench.transition(input, true));
    }

    @PostMapping("/run/void") @PreAuthorize("@ss.hasPermission('sanitation:billing:void')")
    public CommonResult<?> voidRun(@RequestBody Command input) {
        return success(workbench.transition(input, false));
    }

    @PostMapping("/run/adjust") @PreAuthorize("@ss.hasPermission('sanitation:billing:adjust')")
    public CommonResult<?> adjust(@RequestBody BillingRunService.Adjustment input) {
        return success(workbench.adjust(input));
    }

    private static Long producer(Query query) {
        return query.getProducerId() == null ? null : id(query.getProducerId());
    }
}
