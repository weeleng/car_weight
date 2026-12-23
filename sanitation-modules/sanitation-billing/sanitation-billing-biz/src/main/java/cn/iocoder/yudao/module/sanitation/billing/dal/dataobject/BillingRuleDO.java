package cn.iocoder.yudao.module.sanitation.billing.dal.dataobject;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_billing_rule")
public class BillingRuleDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String ruleCode;
    private Integer revision;
    private Integer sourceType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long producerId;
    private String producerNameSnapshot;
    private String wasteType;
    private Integer pricingMode;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal unitPrice;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal monthlyAmount;
    private Integer deliveryRequired;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private String evidenceRef;
    private String reason;
}
