package cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.settlement;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_billing_customer_grant")
public class CustomerGrantDO extends TenantBaseDO {
    @TableId
    private Long id;
    private Long projectId;
    private Long producerId;
    private Long userId;
    private Long version;
    private LocalDateTime validFrom;
    private LocalDateTime validTo;
    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private Integer activeMarker;
    private Long grantActorUserId;
    private String grantRequestId;
    private String grantRequestSha256;
    private String grantReason;
    private Long revokeActorUserId;
    private String revokeRequestId;
    private String revokeRequestSha256;
    private String revokeReason;
}
