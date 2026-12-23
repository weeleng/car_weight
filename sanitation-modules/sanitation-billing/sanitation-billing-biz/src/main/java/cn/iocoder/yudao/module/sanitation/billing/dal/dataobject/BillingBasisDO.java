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
@TableName("sanitation_billing_basis")
public class BillingBasisDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long lineId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long claimId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long producerId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long weighingDetailId;
    private String sourceKey;
    private String sourceSnapshot;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal weightKg;
    private Integer status;
    private Integer activeMarker;
}
