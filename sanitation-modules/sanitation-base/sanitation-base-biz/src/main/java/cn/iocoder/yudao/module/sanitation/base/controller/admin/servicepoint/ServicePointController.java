package cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.service.servicepoint.ServicePointService;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointRespVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointSaveReqVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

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
        var page = service.page(filter);
        return success(new PageResult<>(page.getList().stream().map(ServicePointRespVO::from).toList(), page.getTotal()));
    }
}
