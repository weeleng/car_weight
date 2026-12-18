package cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("sanitation_service_point")
@Data
@EqualsAndHashCode(callSuper = true)
public class ServicePointDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Long producerId;
    private Integer status;
    private String pointCode;
    private String pointName;
    private String pointType;
    private String address;
    private String remark;
}
