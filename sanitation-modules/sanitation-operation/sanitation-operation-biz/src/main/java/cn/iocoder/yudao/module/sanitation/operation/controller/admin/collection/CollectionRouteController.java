package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo.CollectionTemplateVO.*;
import cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionRouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/collection/route")
@RequiredArgsConstructor
public class CollectionRouteController {
    private static final String READ = "@ss.hasPermission('sanitation:collection:route-query')";
    private static final String WRITE = READ
            + " && @ss.hasPermission('sanitation:collection:route-manage')";

    private final CollectionRouteService service;

    @GetMapping("/page")
    @PreAuthorize(READ)
    public CommonResult<PageResult<RouteSummary>> page(@RequestParam String projectId,
                                                       @RequestParam(required = false) Integer pageNo,
                                                       @RequestParam(required = false) Integer pageSize,
                                                       @RequestParam(required = false) Integer enabled,
                                                       @RequestParam(required = false) String name) {
        return success(service.page(projectId, pageNo, pageSize, enabled, name));
    }

    @GetMapping("/get")
    @PreAuthorize(READ)
    public CommonResult<RouteDetail> get(@RequestParam String projectId, @RequestParam String id,
                                         @RequestParam(required = false) String versionId) {
        return success(service.get(projectId, id, versionId));
    }

    @GetMapping("/versions")
    @PreAuthorize(READ)
    public CommonResult<PageResult<RouteVersionSummary>> versions(@RequestParam String projectId,
                                                                  @RequestParam String id,
                                                                  @RequestParam(required = false) Integer pageNo,
                                                                  @RequestParam(required = false) Integer pageSize) {
        return success(service.versions(projectId, id, pageNo, pageSize));
    }

    @PostMapping("/create")
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> create(@RequestBody RouteCreateCommand command) {
        command.rejectUnknown();
        return success(service.create(command));
    }

    @PostMapping("/update")
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> update(@RequestBody RouteUpdateCommand command) {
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
