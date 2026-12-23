package cn.iocoder.yudao.module.sanitation.billing.dal.dataobject;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_billing_run")
public class BillingRunDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private LocalDate serviceMonth;
    private Integer runType;
    private Integer status;
    private Integer draftMarker;
    private Integer version;
    private String blockSummary;
    private String reason;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long actorUserId;
    private LocalDateTime confirmedAt;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long confirmedBy;
    private String basisSha256;
}
