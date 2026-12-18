package cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewPageReqVO;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewRespVO;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewSubmitReqVO;
import cn.iocoder.yudao.module.sanitation.operation.service.weighing.WeighingReviewService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewSubmitReqVO.requiredId;

@RestController
@RequestMapping("/sanitation/weighing/review")
public class WeighingReviewController {
    private static final String QUERY = "@ss.hasPermission('sanitation:weighing:query')"
            + " && @ss.hasPermission('sanitation:weighing-review:query')";
    private final WeighingReviewService service;

    public WeighingReviewController(WeighingReviewService service) {
        this.service = service;
    }

    @PreAuthorize(QUERY)
    @GetMapping("/page")
    public CommonResult<WeighingReviewRespVO.Page<WeighingReviewRespVO.Row>> page(WeighingReviewPageReqVO filters) {
        return success(service.page(filters));
    }

    @PreAuthorize(QUERY)
    @GetMapping("/get")
    public CommonResult<WeighingReviewRespVO.RecordView> get(@RequestParam("weighingId") String id) {
        return success(service.get(requiredId(id)));
    }

    @PreAuthorize(QUERY)
    @GetMapping("/history")
    public CommonResult<WeighingReviewRespVO.Page<WeighingReviewRespVO.Review>> history(
            @RequestParam("weighingId") String id, @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize) {
        return success(service.history(requiredId(id), pageNo, pageSize));
    }

    @PreAuthorize(QUERY)
    @GetMapping("/summary")
    public CommonResult<WeighingReviewRespVO.Summary> summary(WeighingReviewPageReqVO filters) {
        return success(service.summary(filters));
    }

    @PreAuthorize(QUERY + " && @ss.hasPermission('sanitation:weighing-review:submit')")
    @PostMapping("/submit")
    public CommonResult<WeighingReviewRespVO.Review> submit(@RequestBody JsonNode body) {
        return success(service.submit(WeighingReviewSubmitReqVO.parse(body)));
    }
}
