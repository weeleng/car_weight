package cn.iocoder.yudao.module.sanitation.base.controller.admin.location;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.location.vo.SpatialLocationVO.*;
import cn.iocoder.yudao.module.sanitation.base.service.location.SpatialLocationRules;
import cn.iocoder.yudao.module.sanitation.base.service.location.SpatialLocationService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/spatial/location")
@RequiredArgsConstructor
public class SpatialLocationController {
    private static final String READ = "@ss.hasPermission('sanitation:spatial:query')";
    private static final String WRITE = READ
            + " && @ss.hasPermission('sanitation:spatial:manage')";
    private static final Set<String> PAGE_PARAMS = Set.of(
            "projectId", "type", "pageNo", "pageSize", "archiveStatus", "name");
    private static final Set<String> KEY_PARAMS = Set.of(
            "projectId", "type", "producerId", "servicePointId");
    private static final Set<String> HISTORY_PARAMS = Set.of(
            "projectId", "type", "producerId", "servicePointId", "pageNo", "pageSize");

    private final SpatialLocationService service;

    @GetMapping("/page")
    @PreAuthorize(READ)
    public CommonResult<PageResult<LocationView>> page(@RequestParam Map<String, String> params,
                                                       HttpServletRequest request) {
        return success(service.page(SpatialLocationRules.parsePageQuery(singleParams(request, PAGE_PARAMS))));
    }

    @GetMapping("/get")
    @PreAuthorize(READ)
    public CommonResult<LocationView> get(@RequestParam Map<String, String> params, HttpServletRequest request) {
        return success(service.get(SpatialLocationRules.parseKeyQuery(singleParams(request, KEY_PARAMS))));
    }

    @GetMapping("/history")
    @PreAuthorize(READ)
    public CommonResult<PageResult<VersionView>> history(@RequestParam Map<String, String> params,
                                                         HttpServletRequest request) {
        return success(service.history(SpatialLocationRules.parseHistoryQuery(singleParams(request, HISTORY_PARAMS))));
    }

    @PostMapping(value = "/resolve", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(READ)
    public CommonResult<List<LocationView>> resolve(@RequestBody String body) {
        return success(service.resolve(SpatialLocationRules.parseResolve(body)));
    }

    @PostMapping(value = "/save", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> save(@RequestBody String body) {
        return success(service.save(SpatialLocationRules.parseSave(body)));
    }

    @PostMapping(value = "/withdraw", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> withdraw(@RequestBody String body) {
        return success(service.withdraw(SpatialLocationRules.parseWithdraw(body)));
    }

    private static Map<String, String> singleParams(HttpServletRequest request, Set<String> allowed) {
        Map<String, String> result = new HashMap<>();
        for (Map.Entry<String, String[]> entry : request.getParameterMap().entrySet()) {
            if (!allowed.contains(entry.getKey()) || entry.getValue().length != 1) throw exception(BAD_REQUEST);
            result.put(entry.getKey(), entry.getValue()[0]);
        }
        return result;
    }
}
