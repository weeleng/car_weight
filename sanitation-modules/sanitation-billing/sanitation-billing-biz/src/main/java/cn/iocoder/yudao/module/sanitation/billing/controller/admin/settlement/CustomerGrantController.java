package cn.iocoder.yudao.module.sanitation.billing.controller.admin.settlement;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.billing.controller.admin.settlement.vo.BillingSettlementVO.GrantCommand;
import cn.iocoder.yudao.module.sanitation.billing.service.settlement.CustomerGrantService;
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
@RequestMapping("/sanitation/billing/customer-grant")
@RequiredArgsConstructor
public class CustomerGrantController {
    private static final String GRANT_QUERY = "@ss.hasPermission('sanitation:billing:grant-query')";

    private final CustomerGrantService service;

    @GetMapping("/page")
    @PreAuthorize(GRANT_QUERY)
    public CommonResult<?> page(@RequestParam String projectId,
                                @RequestParam String producerId,
                                @RequestParam(required = false) String userId,
                                @RequestParam(required = false) Integer pageNo,
                                @RequestParam(required = false) Integer pageSize) {
        return success(service.history(projectId, producerId, userId, pageNo, pageSize));
    }

    @PostMapping("/grant")
    @PreAuthorize(GRANT_QUERY)
    public CommonResult<?> grant(@RequestBody GrantCommand command) {
        command.rejectUnknown();
        return success(service.grant(command.getProjectId(), command.getProducerId(), command.getUserId(),
                command.getExpectedVersion(), command.getRequestId(), command.getReason()));
    }

    @PostMapping("/revoke")
    @PreAuthorize(GRANT_QUERY)
    public CommonResult<?> revoke(@RequestBody GrantCommand command) {
        command.rejectUnknown();
        return success(service.revoke(command.getProjectId(), command.getProducerId(), command.getUserId(),
                command.getExpectedVersion(), command.getRequestId(), command.getReason()));
    }
}
