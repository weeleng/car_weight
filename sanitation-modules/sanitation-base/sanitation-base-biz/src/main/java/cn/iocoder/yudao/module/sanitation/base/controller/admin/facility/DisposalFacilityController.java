package cn.iocoder.yudao.module.sanitation.base.controller.admin.facility;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.facility.DisposalFacilityDO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.facility.vo.DisposalFacilityVO;
import cn.iocoder.yudao.module.sanitation.base.service.facility.DisposalFacilityService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/facility")
@RequiredArgsConstructor
@Validated
public class DisposalFacilityController {
    private final DisposalFacilityService facilities;

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:facility:query')")
    public CommonResult<PageResult<DisposalFacilityDO>> page(@Valid DisposalFacilityVO.Page req) {
        return success(facilities.page(req, null));
    }

    @GetMapping("/options")
    @PreAuthorize("@ss.hasPermission('sanitation:facility:query')")
    public CommonResult<PageResult<DisposalFacilityDO>> options(@Valid DisposalFacilityVO.Page req,
            @RequestParam @Positive long projectId, @RequestParam(required = false)
            @Pattern(regexp = "OTHER|KITCHEN|RECYCLABLE|HAZARDOUS") String wasteType) {
        req.setProjectId(projectId);
        req.setStatus(0);
        return success(facilities.page(req, wasteType == null ? null
                : Map.of("OTHER",1,"KITCHEN",2,"RECYCLABLE",4,"HAZARDOUS",8).get(wasteType)));
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('sanitation:facility:query')")
    public CommonResult<DisposalFacilityDO> get(@RequestParam @Positive long id) {
        return success(facilities.get(id));
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('sanitation:facility:create')")
    public CommonResult<String> create(@Valid @RequestBody DisposalFacilityVO.Save req) {
        return success(facilities.save(req, true));
    }

    @PostMapping("/update")
    @PreAuthorize("@ss.hasPermission('sanitation:facility:update')")
    public CommonResult<String> update(@Valid @RequestBody DisposalFacilityVO.Save req) {
        return success(facilities.save(req, false));
    }
}
