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
@TableName("sanitation_transport_batch_weighing")
public class TransportBatchWeighingDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long weighingId;
    private Integer status;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime linkedAt;
    private String reason;
}
