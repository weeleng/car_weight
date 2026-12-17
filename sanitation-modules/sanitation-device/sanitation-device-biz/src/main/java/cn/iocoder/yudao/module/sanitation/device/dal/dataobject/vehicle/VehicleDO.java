package cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehicle;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("sanitation_vehicle")
@Data
@EqualsAndHashCode(callSuper = true)
public class VehicleDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer status;
    private String vehicleCode;
    private String remark;
}
