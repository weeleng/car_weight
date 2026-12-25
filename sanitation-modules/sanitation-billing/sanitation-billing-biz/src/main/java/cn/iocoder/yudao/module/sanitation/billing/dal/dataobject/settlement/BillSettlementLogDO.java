package cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.settlement;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_billing_bill_settlement_log")
public class BillSettlementLogDO extends TenantBaseDO {
    @TableId
    private Long id;
    private Long projectId;
    private Long billId;
    private String requestId;
    private String requestSha256;
    private Long actorUserId;
    private Integer action;
    private BigDecimal billAmount;
    private Long fromVersion;
    private Long toVersion;
    private String beforeSnapshot;
    private String afterSnapshot;
    private String reason;
    private LocalDateTime actedAt;
}
