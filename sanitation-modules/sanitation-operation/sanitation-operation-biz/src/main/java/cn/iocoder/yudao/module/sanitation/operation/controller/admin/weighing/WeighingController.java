package cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.*;
import cn.iocoder.yudao.module.sanitation.operation.service.weighing.WeighingQueryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/weighing")
@Validated
public class WeighingController {
    private final WeighingQueryService query;

    public WeighingController(WeighingQueryService query) {
        this.query = query;
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:weighing:query')")
    public CommonResult<PageResult<WeighingRespVO>> page(@Valid WeighingPageReqVO filters) {
        return success(query.page(filters));
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('sanitation:weighing:query')")
    public CommonResult<WeighingQueryService.Detail> get(@RequestParam("id") @Positive long id) {
        return success(query.get(id));
    }

    @GetMapping("/summary")
    @PreAuthorize("@ss.hasPermission('sanitation:weighing:query')")
    public CommonResult<WeighingSummaryRespVO> summary(@Valid WeighingPageReqVO filters) {
        return success(query.summary(filters));
    }

    @GetMapping("/original")
    @PreAuthorize("@ss.hasPermission('sanitation:weighing:original')")
    public CommonResult<WeighingOriginalRespVO> original(@RequestParam("id") @Positive long id) {
        return success(query.original(id));
    }
}
