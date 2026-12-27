package cn.iocoder.yudao.module.sanitation.base.dal.dataobject.location;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("sanitation_service_point_location_version")
@Data
@EqualsAndHashCode(callSuper = true)
public class ServicePointLocationVersionDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Long producerId;
    private Long servicePointId;
    private Integer version;
    private Integer positionStatus;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private Integer coordinateSystem;
    private Integer sourceKind;
    private String sourceProvider;
    private String sourceReference;
    private BigDecimal accuracyM;
    private String objectNameSnapshot;
    private String addressSnapshot;
    private Long actorUserId;
    private LocalDateTime actedAt;
    private String reason;
    private String requestId;
    private String requestSha256;
}
