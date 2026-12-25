package cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.CandidateRow;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.CreateReq;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.EventDetail;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.EventRow;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.LogRow;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.Result;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.TransitionReq;
import cn.iocoder.yudao.module.sanitation.event.service.exceptioncase.OperationExceptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/exception")
@RequiredArgsConstructor
public class OperationExceptionController {
    private final OperationExceptionService service;

    @GetMapping("/candidates")
    @PreAuthorize("@ss.hasPermission('sanitation:exception:query')")
    public CommonResult<PageResult<CandidateRow>> candidates(@RequestParam String projectId,
                                                             @RequestParam String sourceType,
                                                             @RequestParam String from,
                                                             @RequestParam String to,
                                                             @RequestParam(defaultValue = "1") int pageNo,
                                                             @RequestParam(defaultValue = "20") int pageSize) {
        return success(service.candidates(projectId, sourceType, from, to, pageNo, pageSize));
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:exception:query')")
    public CommonResult<PageResult<EventRow>> page(@RequestParam String projectId,
                                                   @RequestParam String sourceType,
                                                   @RequestParam String from,
                                                   @RequestParam String to,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) String exceptionType,
                                                   @RequestParam(defaultValue = "1") int pageNo,
                                                   @RequestParam(defaultValue = "20") int pageSize) {
        return success(service.page(projectId, sourceType, from, to, status, exceptionType, pageNo, pageSize));
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('sanitation:exception:query')")
    public CommonResult<EventDetail> get(@RequestParam String projectId, @RequestParam String id) {
        return success(service.get(projectId, id));
    }

    @GetMapping("/logs")
    @PreAuthorize("@ss.hasPermission('sanitation:exception:query')")
    public CommonResult<PageResult<LogRow>> logs(@RequestParam String projectId, @RequestParam String id,
                                                 @RequestParam(defaultValue = "1") int pageNo,
                                                 @RequestParam(defaultValue = "20") int pageSize) {
        return success(service.logs(projectId, id, pageNo, pageSize));
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('sanitation:exception:query') && @ss.hasPermission('sanitation:exception:create')")
    public CommonResult<Result> create(@RequestBody CreateReq req) {
        return success(service.create(req));
    }

    @PostMapping("/transition")
    @PreAuthorize("@ss.hasPermission('sanitation:exception:query')")
    public CommonResult<Result> transition(@RequestBody TransitionReq req) {
        return success(service.transition(req));
    }
}
