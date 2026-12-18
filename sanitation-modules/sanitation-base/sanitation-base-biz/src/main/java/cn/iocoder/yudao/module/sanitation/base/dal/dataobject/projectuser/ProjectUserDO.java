package cn.iocoder.yudao.module.sanitation.base.dal.dataobject.projectuser;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("sanitation_project_user")
@Data
@EqualsAndHashCode(callSuper = true)
public class ProjectUserDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Long userId;
    private Long version;
    private Integer accessRole;
    private java.time.LocalDateTime validFrom;
    private java.time.LocalDateTime validTo;
}
