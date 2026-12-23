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
@TableName("sanitation_delivery_attachment")
public class DeliveryAttachmentDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deliveryId;
    private String fileName;
    private String mediaType;
    private Integer byteLength;
    @TableField(select = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private byte[] fileContent;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long actorUserId;
    private String sha256;
}
