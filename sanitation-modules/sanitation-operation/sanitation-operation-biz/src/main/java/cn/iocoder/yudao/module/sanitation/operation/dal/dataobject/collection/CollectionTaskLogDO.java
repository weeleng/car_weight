package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_collection_task_log")
public class CollectionTaskLogDO extends TenantBaseDO {

    @TableId
    private Long id;
    private Long projectId;
    private Long targetId;
    private Long actorUserId;
    private String actionCode;
    private String requestId;
    private String requestSha256;
    private String beforeData;
    private String afterData;
    private String reason;
    private Integer targetType;
    private LocalDateTime actedAt;
}
