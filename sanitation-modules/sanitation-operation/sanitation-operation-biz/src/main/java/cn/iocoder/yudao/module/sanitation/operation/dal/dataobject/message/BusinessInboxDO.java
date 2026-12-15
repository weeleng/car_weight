package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.message;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName("sanitation_business_inbox")
public class BusinessInboxDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sourceEventId;
    private byte[] consumerCode;
    private byte[] messageType;
    private String processingStatus;
    private LocalDateTime processedAt;
    private String failureCode;
}
