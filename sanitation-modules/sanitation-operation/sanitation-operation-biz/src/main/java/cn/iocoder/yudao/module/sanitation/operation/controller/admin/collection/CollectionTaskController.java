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
@RequestMapping("/sanitation/collection/task")
@RequiredArgsConstructor
@Validated
public class CollectionTaskController {
    static final String WEIGHING = " && @ss.hasPermission('sanitation:weighing:query')"
            + " && @ss.hasPermission('sanitation:weighing-review:query')";
    private final CollectionTaskService tasks;
    private final CollectionLedgerService reads;
    private final CollectionAssociationService associations;
    private final cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService security;


    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:query')")
    public CommonResult<cn.iocoder.yudao.framework.common.pojo.PageResult<CollectionTaskRespVO>> page(@Valid CollectionPageReqVO req) {
        return success(reads.tasks(req));
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:query')")
    public CommonResult<CollectionLedgerRespVO> get(@RequestParam @Positive long id, @RequestParam(defaultValue = "1") @Min(1) int pageNo,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize) {
        return success(reads.detail(id, pageNo, pageSize, false));
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:dispatch')")
    public CommonResult<CollectionCommandSupport.Result> create(@Valid @RequestBody CollectionTaskSaveReqVO req) {
        return success(tasks.save(req, true));
    }

    @PostMapping("/update")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:dispatch')")
    public CommonResult<CollectionCommandSupport.Result> update(@Valid @RequestBody CollectionTaskSaveReqVO req) {
        return success(tasks.save(req, false));
    }

    @PostMapping("/start")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:execute')")
    public CommonResult<CollectionCommandSupport.Result> start(@Valid @RequestBody CollectionActionReqVO req) {
        return success(tasks.transition(req, 1));
    }

    @PostMapping("/complete")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:execute')")
    public CommonResult<CollectionCommandSupport.Result> complete(@Valid @RequestBody CollectionActionReqVO req) {
        return success(tasks.transition(req, 2));
    }

    @PostMapping("/cancel")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:dispatch')")
    public CommonResult<CollectionCommandSupport.Result> cancel(@Valid @RequestBody CollectionActionReqVO req) {
        return success(tasks.transition(req, 3));
    }

    @PostMapping("/point-result")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:execute')")
    public CommonResult<CollectionCommandSupport.Result> pointResult(@Valid @RequestBody CollectionPointResultReqVO req) {
        return success(tasks.result(req));
    }

    @GetMapping("/candidates")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:query')" + WEIGHING)
    public CommonResult<cn.iocoder.yudao.framework.common.pojo.PageResult<CollectionLedgerRespVO.Weighing>> candidates(@RequestParam @Positive long id, @Valid CollectionPageReqVO req) {
        return success(reads.candidates(id, req));
    }

    @GetMapping("/links")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:query')" + WEIGHING)
    public CommonResult<cn.iocoder.yudao.framework.common.pojo.PageResult<CollectionLedgerRespVO.Weighing>> links(@RequestParam @Positive long id, @RequestParam(defaultValue = "1") @Min(1) int pageNo,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize) {
        return success(reads.linked(id, pageNo, pageSize));
    }

    @GetMapping("/logs")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:query')")
    public CommonResult<cn.iocoder.yudao.framework.common.pojo.PageResult<java.util.Map<String, Object>>> logs(@RequestParam @Positive long id, @RequestParam(defaultValue = "1") @Min(1) int pageNo,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize, @RequestParam(defaultValue = "false") boolean plan) {
        return success(reads.logs(id, plan, pageNo, pageSize, security.hasPermission("sanitation:weighing:query")
                && security.hasPermission("sanitation:weighing-review:query")));
    }

    @PostMapping("/link")
    @PreAuthorize("((!#confirm && @ss.hasPermission('sanitation:collection:link'))"
            + " || (#confirm && @ss.hasPermission('sanitation:collection:adjust')))" + WEIGHING)
    public CommonResult<CollectionCommandSupport.Result> link(@Valid @RequestBody CollectionLinkReqVO req,
            @RequestParam(defaultValue = "false") boolean confirm) {
        return success(associations.change(req, confirm ? "CONFIRM" : "LINK"));
    }

    @PostMapping("/unlink")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:adjust')" + WEIGHING)
    public CommonResult<CollectionCommandSupport.Result> unlink(@Valid @RequestBody CollectionLinkReqVO req) {
        return success(associations.change(req, "UNLINK"));
    }

    @PostMapping("/reassign")
    @PreAuthorize("@ss.hasPermission('sanitation:collection:adjust')" + WEIGHING)
    public CommonResult<CollectionCommandSupport.Result> reassign(@Valid @RequestBody CollectionLinkReqVO req) {
        return success(associations.change(req, "REASSIGN"));
    }

}
