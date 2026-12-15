package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.message;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("sanitation_business_outbox")
public class BusinessOutboxDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long aggregateId;
    private byte[] messageType;
    private byte[] messagePayload;
    private String status;
}
