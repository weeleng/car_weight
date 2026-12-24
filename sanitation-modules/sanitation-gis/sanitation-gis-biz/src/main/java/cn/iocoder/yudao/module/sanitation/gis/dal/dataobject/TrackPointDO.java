package cn.iocoder.yudao.module.sanitation.gis.dal.dataobject;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_track_point")
public class TrackPointDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sourceEventId;
    private byte[] sourceSha256;
    private Long projectId;
    private Long vehicleId;
    private Long vehicleHistoryId;
    private Long deviceId;
    private Long installationId;
    private Long terminalId;
    private Long sourceGrantId;
    private String plateNumberSnapshot;
    private String wasteTypeSnapshot;
    private Integer sourceKind;
    private LocalDateTime capturedAt;
    private LocalDateTime receivedAt;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private Integer coordinateSystem;
    private BigDecimal speedKmh;
    private BigDecimal headingDeg;
    private BigDecimal accuracyM;
}
