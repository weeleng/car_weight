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
@TableName("sanitation_terminal")
public class TerminalDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private byte[] terminalUid;
    private byte[] tokenSha256;
    private Long credentialVersion;
    private LocalDateTime expiresAt;
    private Boolean enabled;
}
