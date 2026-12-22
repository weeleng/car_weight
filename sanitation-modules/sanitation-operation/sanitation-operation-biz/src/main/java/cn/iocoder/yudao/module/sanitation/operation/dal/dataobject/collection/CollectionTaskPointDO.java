package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_collection_task_point")
public class CollectionTaskPointDO extends TenantBaseDO {

    @TableId
    private Long id;
    private Long projectId;
    private Long taskId;
    private Long producerId;
    private Long servicePointId;
    private String pointKey;
    private String producerNameSnapshot;
    private String servicePointNameSnapshot;
    @com.baomidou.mybatisplus.annotation.TableField(updateStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
    private String resultReason;
    private Integer sequenceNo;
    private Integer active;
    private Integer resultStatus;
    private LocalDateTime resultAt;
}
