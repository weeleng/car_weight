package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_collection_route_version")
public class CollectionRouteVersionDO extends TenantBaseDO {
    @TableId
    private Long id;
    private Long projectId;
    private Long routeId;
    private Integer version;
    private Integer enabled;
    private String requestId;
    private String requestSha256;
    private Long actorUserId;
    private LocalDateTime actedAt;
    private String reason;
    private String routeName;
    private String wasteType;
    private String remark;
}
