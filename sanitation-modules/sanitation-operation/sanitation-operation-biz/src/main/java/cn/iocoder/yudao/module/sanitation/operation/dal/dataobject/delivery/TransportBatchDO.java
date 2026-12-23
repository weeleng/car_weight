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
@TableName("sanitation_transport_batch")
public class TransportBatchDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long vehicleId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long startVehicleHistoryId;
    private String plateSnapshot;
    private String wasteType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long facilityId;
    private Integer facilityVersion;
    private String facilityNameSnapshot;
    private String facilityOperatorSnapshot;
    private String facilityAddressSnapshot;
    private Integer facilityWasteMask;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime facilitySnapshotAt;
    private LocalDate workDate;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime windowStart;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime windowEnd;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime departedAt;
    @JsonSerialize(using = cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO.UtcTime.class)
    private LocalDateTime dispatchedAt;
    private Integer status;
    private Integer version;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;
}
