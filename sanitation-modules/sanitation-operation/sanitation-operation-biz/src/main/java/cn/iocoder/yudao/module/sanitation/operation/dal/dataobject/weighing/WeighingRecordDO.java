package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName("sanitation_weighing_record")
public class WeighingRecordDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sourceEventId;
    private Long projectId;
    private Long vehicleId;
    private LocalDateTime occurredAt;
    private LocalDateTime sourceRecordAt;
    private LocalDateTime receivedAt;
    private String timeQuality;
    private BigDecimal grossWeight;
    private BigDecimal tareWeight;
    private BigDecimal netWeight;
    private String weighingMode;
    private String measurementStatus;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String coordinateSystem;
    private String sourceStatus;
    private String sourceErrorCode;
    private String projectionVersion;
    private Long vehicleHistoryId;
    private String wasteType;
    private String vehiclePlateSnapshot;
    private String projectNameSnapshot;
}
