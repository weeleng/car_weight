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
import cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryLedgerService;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO;

import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@RestController
@RequestMapping("/sanitation/delivery/ledger")
@RequiredArgsConstructor
@Validated
public class DeliveryLedgerController {
    private final DeliveryLedgerService ledger;

    @GetMapping("/page")
    @PreAuthorize(TransportBatchController.READ)
    public CommonResult<PageResult<DeliveryLedgerService.LedgerRow>> page(@Valid DeliveryVO.Page req) {
        return success(ledger.ledger(req,false));
    }

    @GetMapping("/detail")
    @PreAuthorize(TransportBatchController.READ)
    public CommonResult<DeliveryLedgerService.Detail> detail(@RequestParam @Positive long id, @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return success(ledger.detail(id,page,size));
    }

    @GetMapping("/export")
    @PreAuthorize(TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:export')")
    public void export(@Valid DeliveryVO.Page req, HttpServletResponse response) throws IOException {
        var rows=ledger.ledger(req,true).getList().stream().map(row -> new ExportRow(row.batchId(),row.deliveryId(),
                excelText(row.facility()),excelText(row.plate()),row.workDate().toString(),row.businessTime(),
                row.deliveryStatus()==null?"未交付":switch (row.deliveryStatus()) {
                    case 1 -> "拒收"; case 2 -> "接收"; case 3 -> "作废"; default -> "草稿";
                },row.receivedKg(),row.snapshotKg(),row.currentKg(),row.preview().differenceKg(),
                String.valueOf(row.preview().pending()),String.valueOf(row.preview().excluded()))).toList();
        ExcelUtils.write(response,"交付与计量对账.xlsx","交付台账",ExportRow.class,rows);
    }

    private static String excelText(String value) {
        if (value==null) return null;
        String prefix=value.stripLeading();
        return !prefix.isEmpty() && "=+-@".indexOf(prefix.charAt(0))>=0 ? "'"+value : value;
    }

    @lombok.Value
    public static class ExportRow {
        @ExcelProperty("批次编号") String batch;
        @ExcelProperty("交付编号") String delivery;
        @ExcelProperty("设施快照") String facility;
        @ExcelProperty("车牌快照") String plate;
        @ExcelProperty("装载开始业务日") String workDate;
        @ExcelProperty("接收时间 UTC") String businessTime;
        @ExcelProperty("状态") String status;
        @ExcelProperty("设施净重 kg") String receivedKg;
        @ExcelProperty("确认时收运 kg") String snapshotKg;
        @ExcelProperty("当前收运 kg") String currentKg;
        @ExcelProperty("正式差异 kg") String differenceKg;
        @ExcelProperty("待审核数") String pending;
        @ExcelProperty("排除数") String excluded;
    }

}
