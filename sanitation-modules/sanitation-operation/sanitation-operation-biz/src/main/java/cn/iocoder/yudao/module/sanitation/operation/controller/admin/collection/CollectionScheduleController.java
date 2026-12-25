package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.CollectionTemplateVO.*;
import cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/collection/schedule")
@RequiredArgsConstructor
public class CollectionScheduleController {
    private static final String READ = "@ss.hasPermission('sanitation:collection:schedule-query')"
            + " && @ss.hasPermission('sanitation:collection:route-query')";
    private static final String WRITE = READ
            + " && @ss.hasPermission('sanitation:collection:schedule-manage')";

    private final CollectionScheduleService service;

    @GetMapping("/page")
    @PreAuthorize(READ)
    public CommonResult<PageResult<ScheduleSummary>> page(@RequestParam String projectId,
                                                          @RequestParam(required = false) Integer pageNo,
                                                          @RequestParam(required = false) Integer pageSize,
                                                          @RequestParam(required = false) Integer enabled,
                                                          @RequestParam(required = false) String name) {
        return success(service.page(projectId, pageNo, pageSize, enabled, name));
    }

    @GetMapping("/get")
    @PreAuthorize(READ)
    public CommonResult<ScheduleDetail> get(@RequestParam String projectId, @RequestParam String id,
                                            @RequestParam(required = false) String versionId) {
        return success(service.get(projectId, id, versionId));
    }

    @GetMapping("/versions")
    @PreAuthorize(READ)
    public CommonResult<PageResult<ScheduleVersionSummary>> versions(@RequestParam String projectId,
                                                                     @RequestParam String id,
                                                                     @RequestParam(required = false) Integer pageNo,
                                                                     @RequestParam(required = false) Integer pageSize) {
        return success(service.versions(projectId, id, pageNo, pageSize));
    }

    @PostMapping("/create")
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> create(@RequestBody ScheduleCreateCommand command) {
        command.rejectUnknown();
        return success(service.create(command));
    }

    @PostMapping("/update")
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> update(@RequestBody ScheduleUpdateCommand command) {
        command.rejectUnknown();
        return success(service.update(command));
    }

    @PostMapping("/set-enabled")
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> setEnabled(@RequestBody EnabledCommand command) {
        command.rejectUnknown();
        return success(service.setEnabled(command));
    }
}
