package cn.iocoder.yudao.module.sanitation.billing.dal.dataobject;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_billing_line")
public class BillingLineDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long billId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long ruleId;
    private String wasteType;
    private Integer lineType;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal weightKg;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal unitPrice;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal amount;
    private String ruleSnapshot;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long originalLineId;
    private String adjustmentRef;
    private Integer adjustmentActive;
    private String reason;
}
