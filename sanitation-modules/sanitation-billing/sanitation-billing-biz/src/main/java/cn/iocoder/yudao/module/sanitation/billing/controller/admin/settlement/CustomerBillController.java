package cn.iocoder.yudao.module.sanitation.billing.controller.admin.settlement;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.billing.service.settlement.CustomerBillService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/billing")
@RequiredArgsConstructor
public class CustomerBillController {
    private static final String CUSTOMER_QUERY =
            "@ss.hasPermission('sanitation:billing:customer-query')";

    private final CustomerBillService service;

    @GetMapping("/customer/scopes")
    @PreAuthorize(CUSTOMER_QUERY)
    public CommonResult<?> scopes(@RequestParam(required = false) Integer pageNo,
                                  @RequestParam(required = false) Integer pageSize) {
        return success(service.scopes(pageNo, pageSize));
    }

    @GetMapping("/customer/bills")
    @PreAuthorize(CUSTOMER_QUERY)
    public CommonResult<?> bills(@RequestParam String projectId,
                                 @RequestParam String producerId,
                                 @RequestParam String month,
                                 @RequestParam(required = false) Integer pageNo,
                                 @RequestParam(required = false) Integer pageSize) {
        return success(service.bills(projectId, producerId, month, pageNo, pageSize));
    }

    @GetMapping("/customer/bill-detail")
    @PreAuthorize(CUSTOMER_QUERY)
    public CommonResult<?> billDetail(@RequestParam String projectId,
                                      @RequestParam String producerId,
                                      @RequestParam String billId,
                                      @RequestParam(required = false) Integer pageNo,
                                      @RequestParam(required = false) Integer pageSize) {
        return success(service.billDetail(projectId, producerId, billId, pageNo, pageSize));
    }
}
