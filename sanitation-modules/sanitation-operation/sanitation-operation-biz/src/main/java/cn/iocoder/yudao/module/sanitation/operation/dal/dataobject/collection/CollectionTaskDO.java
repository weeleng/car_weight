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
@TableName("sanitation_collection_task")
public class CollectionTaskDO extends TenantBaseDO {

    @TableId
    private Long id;
    private Long projectId;
    private Long planId;
    private Long vehicleId;
    private Long plannedVehicleHistoryId;
    private Long startVehicleHistoryId;
    private String taskName;
    private String plannedPlateSnapshot;
    private String plannedWasteType;
    private String startPlateSnapshot;
    private String startWasteType;
    @com.baomidou.mybatisplus.annotation.TableField(updateStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
    private String remark;
    private LocalDate workDate;
    private LocalDateTime plannedStart;
    private LocalDateTime plannedEnd;
    private LocalDateTime actualStart;
    private LocalDateTime actualEnd;
    private Integer taskType;
    private Integer status;
    private Integer version;
}
