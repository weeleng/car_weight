package cn.iocoder.yudao.module.sanitation.gis.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.gis.controller.admin.vo.ExecutionReviewVO.ExecutionReviewResponse;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.ExecutionReviewService;
import cn.iocoder.yudao.module.sanitation.gis.service.geofence.GeofenceRules;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/geofence")
@RequiredArgsConstructor
public class GeofenceExecutionController {
    private static final String VERIFY_TRACK = "@ss.hasPermission('sanitation:geofence:query')"
            + " && @ss.hasPermission('sanitation:geofence:verify')"
            + " && @ss.hasPermission('sanitation:track:query')";

    private final ExecutionReviewService service;

    @PostMapping(value = "/verify/execution", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(VERIFY_TRACK)
    public CommonResult<ExecutionReviewResponse> execution(@RequestBody String body) {
        return success(service.review(GeofenceRules.parseExecutionReview(body)));
    }
}
