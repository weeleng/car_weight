package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.*;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_delivery_log")
public class DeliveryLogDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private Integer targetType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long targetId;
    private String actionCode;
    private String requestId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long actorUserId;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime actedAt;
    private String beforeData;
    private String afterData;
    private String reason;
    private String requestSha256;
}
