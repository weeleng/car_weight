package cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("sanitation_vehicle_history")
@Data
@EqualsAndHashCode(callSuper = true)
public class VehicleHistoryDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Long vehicleId;
    private Long version;
    private String plateNumber;
    private String wasteType;
    private String remark;
    private java.time.LocalDateTime validFrom;
    private java.time.LocalDateTime validTo;
}
