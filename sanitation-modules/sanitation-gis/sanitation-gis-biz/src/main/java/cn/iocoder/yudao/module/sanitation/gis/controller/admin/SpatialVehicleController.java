package cn.iocoder.yudao.module.sanitation.gis.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.TrackVO.Latest;
import cn.iocoder.yudao.module.sanitation.gis.service.TrackQueryService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/spatial")
@RequiredArgsConstructor
public class SpatialVehicleController {
    private static final String READ = "@ss.hasPermission('sanitation:spatial:query')"
            + " && @ss.hasPermission('sanitation:track:query')";
    private static final Set<String> PARAMS = Set.of("projectId", "pageNo", "pageSize");

    private final TrackQueryService query;

    @GetMapping("/vehicles")
    @PreAuthorize(READ)
    public CommonResult<Latest> vehicles(@RequestParam Map<String, String> ignored,
                                         HttpServletRequest request) {
        Map<String, String> params = singleParams(request);
        long project = id(required(params, "projectId"));
        int pageNo = page(params.get("pageNo"), 1);
        int pageSize = page(params.get("pageSize"), 20);
        return success(query.latestKitchen(project, pageNo, pageSize));
    }

    private static Map<String, String> singleParams(HttpServletRequest request) {
        Map<String, String> result = new HashMap<>();
        for (Map.Entry<String, String[]> entry : request.getParameterMap().entrySet()) {
            if (!PARAMS.contains(entry.getKey()) || entry.getValue().length != 1) throw exception(BAD_REQUEST);
            result.put(entry.getKey(), entry.getValue()[0]);
        }
        return result;
    }

    private static String required(Map<String, String> params, String key) {
        String value = params.get(key);
        if (value == null || value.isEmpty()) throw exception(BAD_REQUEST);
        return value;
    }

    private static int page(String value, int defaultValue) {
        if (value == null) return defaultValue;
        if (!value.matches("[0-9]+")) throw exception(BAD_REQUEST);
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 1 || parsed > 10000) throw exception(BAD_REQUEST);
            return parsed;
        } catch (NumberFormatException invalid) {
            throw exception(BAD_REQUEST);
        }
    }

    private static long id(String value) {
        if (!value.matches("[1-9][0-9]{0,18}")) throw exception(BAD_REQUEST);
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException invalid) {
            throw exception(BAD_REQUEST);
        }
    }
}
