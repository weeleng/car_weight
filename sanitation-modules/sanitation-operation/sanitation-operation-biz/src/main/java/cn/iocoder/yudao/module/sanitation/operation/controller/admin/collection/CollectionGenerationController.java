package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.CollectionTemplateVO.*;
import cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionCommandSupport;
import cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionGenerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/collection/generation")
@RequiredArgsConstructor
public class CollectionGenerationController {
    private static final String PREVIEW = "@ss.hasPermission('sanitation:collection:route-query')"
            + " && @ss.hasPermission('sanitation:collection:schedule-query')"
            + " && @ss.hasPermission('sanitation:collection:generation-query')"
            + " && @ss.hasPermission('sanitation:collection:generate')"
            + " && @ss.hasPermission('sanitation:collection:plan')"
            + " && @ss.hasPermission('sanitation:collection:dispatch')"
            + " && @ss.hasPermission('sanitation:collection:query')";
    private static final String READ = "@ss.hasPermission('sanitation:collection:generation-query')"
            + " && @ss.hasPermission('sanitation:collection:query')";

    private final CollectionGenerationService service;

    @GetMapping("/preview")
    @PreAuthorize(PREVIEW)
    public CommonResult<PageResult<PreviewRow>> preview(@RequestParam String projectId,
                                                       @RequestParam String workDate,
                                                       @RequestParam(required = false) Integer pageNo,
                                                       @RequestParam(required = false) Integer pageSize) {
        return success(service.preview(projectId, workDate, pageNo, pageSize));
    }

    @PostMapping("/generate")
    @PreAuthorize(PREVIEW)
    public CommonResult<CollectionCommandSupport.Result> generate(@RequestBody GenerationCommand command) {
        command.rejectUnknown();
        return success(service.generate(command));
    }

    @GetMapping("/page")
    @PreAuthorize(READ)
    public CommonResult<PageResult<GenerationRow>> page(@RequestParam String projectId,
                                                       @RequestParam(required = false) Integer pageNo,
                                                       @RequestParam(required = false) Integer pageSize,
                                                       @RequestParam(required = false) String workDate,
                                                       @RequestParam(required = false) String scheduleId,
                                                       @RequestParam(required = false) String planId,
                                                       @RequestParam(required = false) String taskId,
                                                       @RequestParam(required = false) String requestId) {
        return success(service.page(projectId, pageNo, pageSize, workDate, scheduleId, planId, taskId, requestId));
    }

    @GetMapping("/get")
    @PreAuthorize(READ)
    public CommonResult<GenerationRow> get(@RequestParam String projectId, @RequestParam String id) {
        return success(service.get(projectId, id));
    }
}
