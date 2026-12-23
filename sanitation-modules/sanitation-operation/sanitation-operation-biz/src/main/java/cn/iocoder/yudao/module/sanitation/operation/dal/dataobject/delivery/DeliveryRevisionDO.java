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
@TableName("sanitation_delivery_revision")
public class DeliveryRevisionDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deliveryId;
    private Integer revision;
    private Integer actionType;
    private Integer resultStatus;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long facilityId;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime businessTime;
    private Integer weightMode;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal grossWeight;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal tareWeight;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal receivedNetWeight;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime grossAt;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime tareAt;
    private String ticketNumber;
    private LocalDate ticketDate;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private byte[] ticketClaim;
    private String receiverName;
    private Integer sourceType;
    private String reason;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long actorUserId;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime actedAt;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime basisAt;
    private String basisData;
    private String attachmentData;
    private Integer recordCount;
    private Integer effectiveCount;
    private Integer pendingCount;
    private Integer excludedCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal effectiveKg;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal differenceKg;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal differenceRate;
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal reminderPct;
    private Integer reconciliationStatus;
    private String basisSha256;
}
