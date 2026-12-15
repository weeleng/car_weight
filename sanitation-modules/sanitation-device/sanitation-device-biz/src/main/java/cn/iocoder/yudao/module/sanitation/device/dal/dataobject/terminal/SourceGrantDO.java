package cn.iocoder.yudao.module.sanitation.device.dal.dataobject.terminal;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("sanitation_source_grant")
public class SourceGrantDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long terminalId;
    private byte[] issuer;
    private byte[] deviceUid;
    private Long projectId;
    private Long vehicleId;
    private Long grantVersion;
    private LocalDateTime expiresAt;
    private Boolean enabled;
}
