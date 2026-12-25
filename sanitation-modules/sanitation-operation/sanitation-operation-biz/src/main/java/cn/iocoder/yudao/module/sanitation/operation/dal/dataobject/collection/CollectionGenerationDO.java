package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_collection_generation")
public class CollectionGenerationDO extends TenantBaseDO {
    @TableId
    private Long id;
    private Long projectId;
    private Long scheduleId;
    private Long scheduleVersionId;
    private Long routeId;
    private Long routeVersionId;
    private LocalDate workDate;
    private Long planId;
    private Long taskId;
    private String requestId;
    private Long actorUserId;
    private LocalDateTime generatedAt;
}
