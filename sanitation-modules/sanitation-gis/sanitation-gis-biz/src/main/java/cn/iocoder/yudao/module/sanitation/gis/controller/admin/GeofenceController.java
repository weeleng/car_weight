package cn.iocoder.yudao.module.sanitation.gis.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.GeofenceVO.*;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceRules;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceService;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceVerifyService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/geofence")
@RequiredArgsConstructor
public class GeofenceController {
    private static final String QUERY = "@ss.hasPermission('sanitation:geofence:query')";
    private static final String WRITE = QUERY
            + " && @ss.hasPermission('sanitation:geofence:manage')";
    private static final String VERIFY_TRACK = QUERY
            + " && @ss.hasPermission('sanitation:geofence:verify')"
            + " && @ss.hasPermission('sanitation:track:query')";
    private static final String VERIFY_LOCATION = QUERY
            + " && @ss.hasPermission('sanitation:geofence:verify')"
            + " && @ss.hasPermission('sanitation:spatial:query')"
            + " && @ss.hasPermission('sanitation:producer:query')";
    private static final Set<String> PAGE_PARAMS = Set.of(
            "projectId", "pageNo", "pageSize", "areaType", "areaStatus", "name");
    private static final Set<String> KEY_PARAMS = Set.of("projectId", "geofenceId");
    private static final Set<String> HISTORY_PARAMS = Set.of(
            "projectId", "geofenceId", "pageNo", "pageSize");
    private static final Set<String> VERSION_PARAMS = Set.of("projectId", "geofenceId", "version");

    private final GeofenceService service;
    private final GeofenceVerifyService verifyService;

    @GetMapping("/page")
    @PreAuthorize(QUERY)
    public CommonResult<PageResult<AreaView>> page(HttpServletRequest request) {
        return success(service.page(GeofenceRules.parsePageQuery(singleParams(request, PAGE_PARAMS))));
    }

    @GetMapping("/get")
    @PreAuthorize(QUERY)
    public CommonResult<AreaView> get(HttpServletRequest request) {
        return success(service.get(GeofenceRules.parseKeyQuery(singleParams(request, KEY_PARAMS))));
    }

    @GetMapping("/history")
    @PreAuthorize(QUERY)
    public CommonResult<PageResult<VersionView>> history(HttpServletRequest request) {
        return success(service.history(GeofenceRules.parseHistoryQuery(singleParams(request, HISTORY_PARAMS))));
    }

    @GetMapping("/version")
    @PreAuthorize(QUERY)
    public CommonResult<VersionView> version(HttpServletRequest request) {
        return success(service.version(GeofenceRules.parseVersionQuery(singleParams(request, VERSION_PARAMS))));
    }

    @PostMapping(value = "/create", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> create(@RequestBody String body) {
        return success(service.create(GeofenceRules.parseCreate(body)));
    }

    @PostMapping(value = "/revise", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> revise(@RequestBody String body) {
        return success(service.revise(GeofenceRules.parseRevise(body)));
    }

    @PostMapping(value = "/disable", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> disable(@RequestBody String body) {
        return success(service.changeStatus(GeofenceRules.parseDisable(body)));
    }

    @PostMapping(value = "/enable", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(WRITE)
    public CommonResult<VersionResult> enable(@RequestBody String body) {
        return success(service.changeStatus(GeofenceRules.parseEnable(body)));
    }

    @PostMapping(value = "/verify/latest", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(VERIFY_TRACK)
    public CommonResult<VerificationResponse> verifyLatest(@RequestBody String body) {
        return success(verifyService.latest(GeofenceRules.parseVerifyLatest(body)));
    }

    @PostMapping(value = "/verify/history", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(VERIFY_TRACK)
    public CommonResult<VerificationResponse> verifyHistory(@RequestBody String body) {
        return success(verifyService.history(GeofenceRules.parseVerifyHistory(body)));
    }

    @PostMapping(value = "/verify/location", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(VERIFY_LOCATION)
    public CommonResult<VerificationResponse> verifyLocation(@RequestBody String body) {
        return success(verifyService.location(GeofenceRules.parseVerifyLocation(body)));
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
