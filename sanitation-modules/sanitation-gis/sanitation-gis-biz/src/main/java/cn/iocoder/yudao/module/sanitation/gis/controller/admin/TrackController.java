package cn.iocoder.yudao.module.sanitation.gis.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.TrackVO.*;
import cn.iocoder.yudao.module.sanitation.gis.service.TrackQueryService;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@RestController
@RequestMapping("/sanitation/track")
@Validated
@RequiredArgsConstructor
public class TrackController {
    private static final String READ="@ss.hasPermission('sanitation:track:query')";
    private final TrackQueryService query;

    @GetMapping("/latest")
    @PreAuthorize(READ)
    public CommonResult<Latest> latest(@RequestParam String projectId,
            @RequestParam(defaultValue="1") @Min(1) int pageNo,
            @RequestParam(defaultValue="20") @Min(1) @Max(100) int pageSize) {
        return success(query.latest(id(projectId),pageNo,pageSize));
    }

    @GetMapping("/history")
    @PreAuthorize(READ)
    public CommonResult<History> history(@RequestParam String projectId,@RequestParam String vehicleId,
            @RequestParam String from,@RequestParam String to,@RequestParam(required=false) String cursor,
            @RequestParam(defaultValue="200") @Min(1) @Max(500) int limit) {
        return success(query.history(id(projectId),id(vehicleId),from,to,cursor,limit));
    }

    @GetMapping("/weighing-location")
    @PreAuthorize(READ+" && @ss.hasPermission('sanitation:weighing:query')")
    public CommonResult<WeighingLocation> location(@RequestParam String projectId,@RequestParam String weighingId) {
        return success(query.location(id(projectId),id(weighingId)));
    }

    private static long id(String text) {
        if (text==null || !text.matches("[1-9][0-9]{0,18}")) throw exception(BAD_REQUEST);
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException invalid) {
            throw exception(BAD_REQUEST);
        }
    }
}
