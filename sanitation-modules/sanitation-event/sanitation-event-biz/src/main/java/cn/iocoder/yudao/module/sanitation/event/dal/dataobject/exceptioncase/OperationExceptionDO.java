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
@TableName("sanitation_operation_exception")
public class OperationExceptionDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String sourceType;
    private Long sourceId;
    private String exceptionType;
    private String sourceVersion;
    private String sourceSnapshot;
    private String sourceSha256;
    private LocalDateTime observedAt;
    private String title;
    private String description;
    private Integer severity;
    private Integer status;
    private Integer version;
    private Integer activeMarker;
    private Long createdByUserId;
}
