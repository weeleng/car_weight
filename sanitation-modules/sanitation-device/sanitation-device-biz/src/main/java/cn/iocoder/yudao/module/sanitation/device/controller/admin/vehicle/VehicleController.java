package cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle.vo.*;
import cn.iocoder.yudao.module.sanitation.device.service.vehicle.VehicleService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/vehicle")
public class VehicleController {
    private final VehicleService service;

    public VehicleController(VehicleService service) {
        this.service = service;
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('sanitation:vehicle:create')")
    public CommonResult<Long> create(@Valid @RequestBody VehicleSaveReqVO req) {
        return success(service.create(req));
    }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('sanitation:vehicle:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody VehicleSaveReqVO req) {
        service.update(req);
        return success(true);
    }

    @PostMapping("/assign")
    @PreAuthorize("@ss.hasPermission('sanitation:vehicle:assign')")
    public CommonResult<Boolean> assign(@Valid @RequestBody VehicleSaveReqVO req) {
        service.assign(req);
        return success(true);
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:vehicle:query')")
    public CommonResult<PageResult<VehicleRespVO>> page(@Valid VehiclePageReqVO req) {
        return success(service.page(req, false));
    }

    @GetMapping("/history-page")
    @PreAuthorize("@ss.hasPermission('sanitation:vehicle:query')")
    public CommonResult<PageResult<VehicleRespVO>> history(@Valid VehiclePageReqVO req) {
        return success(service.page(req, true));
    }

    @GetMapping("/search")
    @PreAuthorize("@ss.hasAnyPermissions('sanitation:vehicle:query','sanitation:vehicle:create','sanitation:vehicle:update','sanitation:vehicle:assign','sanitation:device:query','sanitation:device:create','sanitation:device:install','sanitation:weighing:query')")
    public CommonResult<List<VehicleSearchRespVO>> search(@RequestParam("keyword") String keyword,
                                                           @RequestParam(value = "projectId", required = false) Long projectId) {
        return success(service.search(keyword, projectId));
    }

    @GetMapping("/history-search")
    @PreAuthorize("@ss.hasPermission('sanitation:weighing:query')")
    public CommonResult<List<VehicleSearchRespVO>> historySearch(@RequestParam("keyword") String keyword,
                                                                  @RequestParam(value = "projectId", required = false) Long projectId) {
        return success(service.searchHistory(keyword, projectId));
    }
}
