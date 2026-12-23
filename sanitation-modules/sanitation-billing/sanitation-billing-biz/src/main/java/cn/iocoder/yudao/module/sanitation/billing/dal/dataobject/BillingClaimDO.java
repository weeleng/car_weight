package cn.iocoder.yudao.module.sanitation.billing.dal.dataobject;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_billing_claim")
public class BillingClaimDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long runId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long weighingId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long reviewId;
    private Integer reviewRevision;
    private Integer allocationMode;
    private LocalDateTime occurredAt;
    private String wasteType;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal reviewedWeight;
    private String sourceSnapshot;
    private Integer status;
    private Integer activeMarker;
    private String sourceSha256;
}
