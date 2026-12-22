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
@RequestMapping("/sanitation/collection/plan")
@RequiredArgsConstructor
@Validated
public class CollectionPlanController {
    private final CollectionPlanService plans;
    private final CollectionLedgerService reads;

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:query')")
    public CommonResult<cn.iocoder.yudao.framework.common.pojo.PageResult<CollectionPlanRespVO>> page(@Valid CollectionPageReqVO req) {
        return success(reads.plans(req));
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:query')")
    public CommonResult<CollectionPlanRespVO> get(@RequestParam @Positive long id) {
        return success(reads.plan(id));
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:plan')")
    public CommonResult<CollectionCommandSupport.Result> create(@Valid @RequestBody CollectionPlanSaveReqVO req) {
        return success(plans.save(req, true));
    }

    @PostMapping("/update")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:plan')")
    public CommonResult<CollectionCommandSupport.Result> update(@Valid @RequestBody CollectionPlanSaveReqVO req) {
        return success(plans.save(req, false));
    }

    @PostMapping("/copy")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:plan')")
    public CommonResult<CollectionCommandSupport.Result> copy(@Valid @RequestBody CollectionActionReqVO req) {
        return success(plans.copy(req));
    }

    @PostMapping("/publish")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:plan')")
    public CommonResult<CollectionCommandSupport.Result> publish(@Valid @RequestBody CollectionActionReqVO req) {
        return success(plans.transition(req, true));
    }

    @PostMapping("/cancel")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:plan')")
    public CommonResult<CollectionCommandSupport.Result> cancel(@Valid @RequestBody CollectionActionReqVO req) {
        return success(plans.transition(req, false));
    }

}
