package cn.iocoder.yudao.module.sanitation.gis.dal.dataobject;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@TableName("sanitation_geofence_version")
@Data
@EqualsAndHashCode(callSuper = true)
public class GeofenceVersionDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Long geofenceId;
    private Integer version;
    private String areaName;
    private Integer areaStatus;
    private Integer actionType;
    private Integer coordinateSystem;
    private Integer vertexCount;
    private String polygonJson;
    private String sourceProvider;
    private String sourceReference;
    private String reason;
    private LocalDateTime effectiveFrom;
    private Long actorUserId;
    private String requestId;
    private String requestSha256;
}
