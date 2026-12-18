package cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("sanitation_project")
@Data
@EqualsAndHashCode(callSuper = true)
public class ProjectDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer status;
    private String projectCode;
    private String projectName;
    private String remark;
}
