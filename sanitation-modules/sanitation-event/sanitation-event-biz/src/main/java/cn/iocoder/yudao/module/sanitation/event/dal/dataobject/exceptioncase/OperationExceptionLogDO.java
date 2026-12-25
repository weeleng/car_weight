package cn.iocoder.yudao.module.sanitation.event.dal.dataobject.exceptioncase;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_operation_exception_log")
public class OperationExceptionLogDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Long exceptionId;
    private String requestId;
    private String requestSha256;
    private String actionType;
    private Integer fromStatus;
    private Integer toStatus;
    private Integer resultVersion;
    private Long actorUserId;
    private LocalDateTime actedAt;
    private String reason;
}
