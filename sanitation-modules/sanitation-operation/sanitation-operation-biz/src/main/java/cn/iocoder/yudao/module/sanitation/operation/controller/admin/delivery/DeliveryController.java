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
import cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryService;
import cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryLedgerService;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryRevisionDO;
import cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryCommandSupport;

@RestController
@RequestMapping("/sanitation/delivery/record")
@RequiredArgsConstructor
@Validated
public class DeliveryController {
    private final DeliveryService delivery;
    private final DeliveryLedgerService ledger;

    @GetMapping("/page")
    @PreAuthorize(TransportBatchController.READ)
    public CommonResult<PageResult<DeliveryLedgerService.LedgerRow>> page(@Valid DeliveryVO.Page req) {
        return success(ledger.ledger(req,false));
    }

    @GetMapping("/get")
    @PreAuthorize(TransportBatchController.READ)
    public CommonResult<DeliveryLedgerService.Detail> get(@RequestParam @Positive long id) {
        return success(ledger.detail(ledger.record(id).getBatchId(),1,20));
    }

    @GetMapping("/revisions")
    @PreAuthorize(TransportBatchController.READ)
    public CommonResult<PageResult<DeliveryRevisionDO>> revisions(@RequestParam @Positive long id, @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return success(ledger.revisions(id,page,size));
    }

    @PostMapping("/create")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:manage')")
    public CommonResult<DeliveryCommandSupport.Result> create(@Valid @RequestBody DeliveryVO.RecordCommand req) {
        return success(delivery.write(req,DeliveryService.Action.DRAFT,true));
    }

    @PostMapping("/save-draft")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:manage')")
    public CommonResult<DeliveryCommandSupport.Result> saveDraft(@Valid @RequestBody DeliveryVO.RecordCommand req) {
        return success(delivery.write(req,DeliveryService.Action.DRAFT,false));
    }

    @PostMapping("/reject")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:confirm')")
    public CommonResult<DeliveryCommandSupport.Result> reject(@Valid @RequestBody DeliveryVO.RecordCommand req) {
        return success(delivery.write(req,DeliveryService.Action.REJECT,false));
    }

    @PostMapping("/accept")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:confirm')")
    public CommonResult<DeliveryCommandSupport.Result> accept(@Valid @RequestBody DeliveryVO.RecordCommand req) {
        return success(delivery.write(req,DeliveryService.Action.ACCEPT,false));
    }

    @PostMapping("/correct")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:adjust')")
    public CommonResult<DeliveryCommandSupport.Result> correct(@Valid @RequestBody DeliveryVO.RecordCommand req) {
        return success(delivery.write(req,DeliveryService.Action.CORRECT,false));
    }

    @PostMapping("/void")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:adjust')")
    public CommonResult<DeliveryCommandSupport.Result> voidDelivery(@Valid @RequestBody DeliveryVO.RecordCommand req) {
        return success(delivery.write(req,DeliveryService.Action.VOID,false));
    }

    @PostMapping("/reconcile")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:reconcile')")
    public CommonResult<DeliveryCommandSupport.Result> reconcile(@Valid @RequestBody DeliveryVO.RecordCommand req) {
        return success(delivery.write(req,DeliveryService.Action.RECONCILE,false));
    }

}
