package cn.iocoder.yudao.module.sanitation.device.controller.admin.device;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.device.vo.*;
import cn.iocoder.yudao.module.sanitation.device.service.device.DeviceService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/device")
public class DeviceController {
    private final DeviceService service;

    public DeviceController(DeviceService service) {
        this.service = service;
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('sanitation:device:create')")
    public CommonResult<Long> create(@Valid @RequestBody DeviceSaveReqVO req) {
        return success(service.create(req));
    }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('sanitation:device:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody DeviceSaveReqVO req) {
        service.update(req);
        return success(true);
    }

    @PostMapping("/install")
    @PreAuthorize("@ss.hasPermission('sanitation:device:install')")
    public CommonResult<Long> install(@Valid @RequestBody DeviceSaveReqVO req) {
        return success(service.install(req));
    }

    @PostMapping("/uninstall")
    @PreAuthorize("@ss.hasPermission('sanitation:device:install')")
    public CommonResult<Boolean> uninstall(@Valid @RequestBody DeviceSaveReqVO req) {
        service.uninstall(req);
        return success(true);
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:device:query')")
    public CommonResult<PageResult<DeviceRespVO>> page(@Valid DevicePageReqVO req) {
        return success(service.page(req, false));
    }

    @GetMapping("/history-page")
    @PreAuthorize("@ss.hasPermission('sanitation:device:query')")
    public CommonResult<PageResult<DeviceRespVO>> history(@Valid DevicePageReqVO req) {
        return success(service.page(req, true));
    }
}
