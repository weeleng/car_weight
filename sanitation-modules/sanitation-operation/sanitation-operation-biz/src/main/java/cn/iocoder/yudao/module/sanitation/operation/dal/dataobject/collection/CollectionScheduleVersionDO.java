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
@TableName("sanitation_collection_schedule_version")
public class CollectionScheduleVersionDO extends TenantBaseDO {
    @TableId
    private Long id;
    private Long projectId;
    private Long scheduleId;
    private Integer version;
    private Integer enabled;
    private String requestId;
    private String requestSha256;
    private Long actorUserId;
    private LocalDateTime actedAt;
    private String reason;
    private String scheduleName;
    private Long routeId;
    private Long routeVersionId;
    private Long vehicleId;
    private Integer weekMask;
    private LocalDate validFrom;
    private LocalDate validTo;
    private Integer startMinute;
    private Integer endMinute;
    private Integer endDayOffset;
    private String remark;
}
