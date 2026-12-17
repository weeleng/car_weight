package cn.iocoder.yudao.module.sanitation.device.dal.dataobject.deviceinstallation;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("sanitation_device_installation")
@Data
@EqualsAndHashCode(callSuper = true)
public class DeviceInstallationDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    private Long vehicleId;
    private Long projectId;
    private Long terminalId;
    private Long sourceGrantId;
    private Long version;
    private String remark;
    private java.time.LocalDateTime validFrom;
    private java.time.LocalDateTime validTo;
}
