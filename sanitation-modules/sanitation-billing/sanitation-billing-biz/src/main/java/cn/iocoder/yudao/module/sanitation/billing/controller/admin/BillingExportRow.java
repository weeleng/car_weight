package cn.iocoder.yudao.module.sanitation.billing.controller.admin;

import lombok.Value;
import org.apache.fesod.sheet.annotation.ExcelProperty;

@Value
public class BillingExportRow {
    @ExcelProperty("账单编号") String id;
    @ExcelProperty("责任主体") String producer;
    @ExcelProperty("服务月") String month;
    @ExcelProperty("批次状态") String status;
    @ExcelProperty("原计费金额") String amount;
    @ExcelProperty("签名调整金额") String adjustment;

    static String safeText(String value) {
        var stripped = value.stripLeading();
        return !stripped.isEmpty() && "=+-@".indexOf(stripped.charAt(0)) >= 0 ? "'" + value : value;
    }
}
