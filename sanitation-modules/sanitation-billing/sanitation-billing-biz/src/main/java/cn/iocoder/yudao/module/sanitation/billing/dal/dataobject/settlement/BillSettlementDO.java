package cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.settlement;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_billing_bill_settlement")
public class BillSettlementDO extends TenantBaseDO {
    @TableId
    private Long id;
    private Long projectId;
    private Long billId;
    private Long version;
    private Integer paidStatus;
    private LocalDate receiptDate;
    private Integer receiptMethod;
    private String receiptRef;
    private Integer invoiceStatus;
    private LocalDate invoiceDate;
    private String invoiceRef;
}
