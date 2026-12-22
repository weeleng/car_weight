package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.*;
import cn.iocoder.yudao.module.sanitation.operation.service.collection.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/collection/ledger")
@RequiredArgsConstructor
@Validated
public class CollectionLedgerController {
    private final CollectionLedgerService reads;
    static final String WEIGHING = " && @ss.hasPermission('sanitation:weighing:query')"
            + " && @ss.hasPermission('sanitation:weighing-review:query')";


    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:query')")
    public CommonResult<cn.iocoder.yudao.framework.common.pojo.PageResult<CollectionTaskRespVO>> page(@Valid CollectionPageReqVO req) {
        return success(reads.tasks(req));
    }

    @GetMapping("/detail")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:query')" + WEIGHING)
    public CommonResult<CollectionLedgerRespVO> detail(@RequestParam @Positive long id, @RequestParam(defaultValue = "1") @Min(1) int pageNo,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize) {
        return success(reads.detail(id, pageNo, pageSize, true));
    }

}
