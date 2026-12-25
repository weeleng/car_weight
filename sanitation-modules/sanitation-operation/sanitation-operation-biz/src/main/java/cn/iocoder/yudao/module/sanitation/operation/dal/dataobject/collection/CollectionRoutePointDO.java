package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_collection_route_point")
public class CollectionRoutePointDO extends TenantBaseDO {
    @TableId
    private Long id;
    private Long projectId;
    private Long routeId;
    private Long routeVersionId;
    private String pointKey;
    private Long producerId;
    private Long servicePointId;
    private String producerNameSnapshot;
    private String servicePointNameSnapshot;
    private Integer sequenceNo;
}
