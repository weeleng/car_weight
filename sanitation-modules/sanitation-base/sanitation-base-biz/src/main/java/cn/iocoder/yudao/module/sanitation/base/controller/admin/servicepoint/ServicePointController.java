package cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.service.servicepoint.ServicePointService;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointRespVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointSearchRespVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/service-point")
public class ServicePointController {
    private final ServicePointService service;

    public ServicePointController(ServicePointService service) {
        this.service = service;
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('sanitation:service-point:create')")
    public CommonResult<Long> create(@Valid @RequestBody ServicePointSaveReqVO input) {
        return success(service.create(input));
    }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('sanitation:service-point:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody ServicePointSaveReqVO input) {
        service.update(input);
        return success(true);
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('sanitation:service-point:query')")
    public CommonResult<ServicePointRespVO> get(@RequestParam long id) {
        return success(ServicePointRespVO.from(service.get(id)));
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:service-point:query')")
    public CommonResult<PageResult<ServicePointRespVO>> page(@Valid ServicePointPageReqVO filter) {
        var page = service.pageView(filter);
        return success(new PageResult<>(page.getList().stream().map(ServicePointRespVO::from).toList(), page.getTotal()));
    }

    @GetMapping("/search")
    @PreAuthorize("@ss.hasAnyPermissions('sanitation:service-point:query','sanitation:service-point:create','sanitation:service-point:update','sanitation:rfid:query','sanitation:rfid:bind','sanitation:weighing:query')")
    public CommonResult<List<ServicePointSearchRespVO>> search(@RequestParam("keyword") String keyword,
                                                                @RequestParam(value = "projectId", required = false) Long projectId,
                                                                @RequestParam(value = "producerId", required = false) Long producerId) {
        return success(service.search(keyword, projectId, producerId).stream().map(ServicePointSearchRespVO::from).toList());
    }
}
