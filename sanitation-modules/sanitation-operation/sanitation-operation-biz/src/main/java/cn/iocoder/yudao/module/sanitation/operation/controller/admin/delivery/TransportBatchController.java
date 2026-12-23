package cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.time.OffsetDateTime;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import cn.iocoder.yudao.module.sanitation.operation.service.delivery.TransportBatchService;
import cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryLedgerService;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.TransportBatchDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.TransportBatchWeighingDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryLogDO;
import cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryCommandSupport;
import cn.iocoder.yudao.module.sanitation.device.api.DeliveryVehicleApi;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryRules.utc;

@RestController
@RequestMapping("/sanitation/delivery/batch")
@RequiredArgsConstructor
@Validated
public class TransportBatchController {
    static final String READ = "@ss.hasPermission('sanitation:delivery:query')"
            + " && @ss.hasPermission('sanitation:weighing:query')"
            + " && @ss.hasPermission('sanitation:weighing-review:query')";
    private final TransportBatchService transport;
    private final DeliveryLedgerService ledger;
    private final DeliveryVehicleApi vehicleHistory;

    @GetMapping("/page")
    @PreAuthorize(TransportBatchController.READ)
    public CommonResult<PageResult<TransportBatchDO>> page(@Valid DeliveryVO.Page req) {
        return success(ledger.batches(req));
    }

    @GetMapping("/get")
    @PreAuthorize(TransportBatchController.READ)
    public CommonResult<TransportBatchDO> get(@RequestParam @Positive long id) {
        return success(ledger.batch(id));
    }

    @GetMapping("/logs")
    @PreAuthorize(TransportBatchController.READ)
    public CommonResult<PageResult<DeliveryLogDO>> logs(@RequestParam @Positive long id, @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return success(ledger.logs(id,page,size));
    }

    @GetMapping("/links")
    @PreAuthorize(TransportBatchController.READ)
    public CommonResult<PageResult<TransportBatchWeighingDO>> links(@RequestParam @Positive long id, @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return success(ledger.links(id,page,size));
    }

    @GetMapping("/candidates")
    @PreAuthorize(TransportBatchController.READ)
    public CommonResult<PageResult<DeliveryLedgerService.Line>> candidates(@RequestParam @Positive long id, @Valid DeliveryVO.Page req) {
        return success(ledger.candidates(id,req));
    }

    @GetMapping("/vehicles")
    @PreAuthorize(READ)
    public CommonResult<DeliveryVehicleApi.Options> vehicles(@RequestParam @Positive long projectId,
            @RequestParam OffsetDateTime windowStart, @RequestParam OffsetDateTime windowEnd,
            @RequestParam OffsetDateTime departedAt, @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var start = utc(windowStart);
        var end = utc(windowEnd);
        var depart = utc(departedAt);
        if (!start.isBefore(end) || end.isAfter(depart) || java.time.Duration.between(start,end).compareTo(java.time.Duration.ofDays(1))>0)
            throw exception(BAD_REQUEST);
        return success(vehicleHistory.options(projectId,start,depart,page,size));
    }

    @PostMapping("/create")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:manage')")
    public CommonResult<DeliveryCommandSupport.Result> create(@Valid @RequestBody DeliveryVO.BatchSave req) {
        return success(transport.save(req,true));
    }

    @PostMapping("/update")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:manage')")
    public CommonResult<DeliveryCommandSupport.Result> update(@Valid @RequestBody DeliveryVO.BatchSave req) {
        return success(transport.save(req,false));
    }

    @PostMapping("/dispatch")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:manage')")
    public CommonResult<DeliveryCommandSupport.Result> dispatch(@Valid @RequestBody DeliveryVO.Command req) {
        return success(transport.transition(req,true));
    }

    @PostMapping("/cancel")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:manage')")
    public CommonResult<DeliveryCommandSupport.Result> cancel(@Valid @RequestBody DeliveryVO.Command req) {
        return success(transport.transition(req,false));
    }

    @PostMapping("/link")
    @PreAuthorize(TransportBatchController.READ +
            " && ((!#adjust && @ss.hasPermission('sanitation:delivery:link'))"
            + " || (#adjust && @ss.hasPermission('sanitation:delivery:adjust')))")
    public CommonResult<DeliveryCommandSupport.Result> link(@Valid @RequestBody DeliveryVO.Link req, @RequestParam(defaultValue = "false") boolean adjust) {
        return success(transport.associate(req,true,adjust));
    }

    @PostMapping("/unlink")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:adjust')")
    public CommonResult<DeliveryCommandSupport.Result> unlink(@Valid @RequestBody DeliveryVO.Link req) {
        return success(transport.associate(req,false,true));
    }

}
