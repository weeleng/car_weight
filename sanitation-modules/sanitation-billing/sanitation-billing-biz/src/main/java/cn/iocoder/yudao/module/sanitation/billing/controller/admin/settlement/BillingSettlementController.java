package cn.iocoder.yudao.module.sanitation.billing.controller.admin.settlement;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.billing.controller.admin.settlement.vo.BillingSettlementVO.BatchStatusCommand;
import cn.iocoder.yudao.module.sanitation.billing.controller.admin.settlement.vo.BillingSettlementVO.TransitionCommand;
import cn.iocoder.yudao.module.sanitation.billing.service.settlement.BillingSettlementService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/billing/settlement")
@RequiredArgsConstructor
public class BillingSettlementController {
    private static final String QUERY = "@ss.hasPermission('sanitation:billing:query')";

    private final BillingSettlementService service;

    @PostMapping("/status/batch")
    @PreAuthorize(QUERY)
    public CommonResult<?> statusBatch(@RequestBody BatchStatusCommand command) {
        command.rejectUnknown();
        return success(service.statusBatch(command.getProjectId(), command.getBillIds()));
    }

    @GetMapping("/logs")
    @PreAuthorize(QUERY)
    public CommonResult<?> logs(@RequestParam String projectId,
                                @RequestParam String billId,
                                @RequestParam(required = false) Integer pageNo,
                                @RequestParam(required = false) Integer pageSize) {
        return success(service.history(projectId, billId, pageNo, pageSize));
    }

    @PostMapping("/transition")
    @PreAuthorize(QUERY)
    public CommonResult<?> transition(@RequestBody TransitionCommand command) {
        command.rejectUnknown();
        return success(service.transition(command.getProjectId(), command.getBillId(),
                command.getExpectedVersion(), command.getRequestId(), command.getAction(), command.getReason(),
                command.getReceiptDate(), command.getReceiptMethod(), command.getReceiptRef(),
                command.getInvoiceDate(), command.getInvoiceRef()));
    }
}
