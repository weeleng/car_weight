package cn.iocoder.yudao.module.sanitation.device.dal.dataobject.device;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("sanitation_device")
@Data
@EqualsAndHashCode(callSuper = true)
public class DeviceDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer status;
    private String deviceCode;
    private String deviceName;
    private String manufacturer;
    private String model;
    private String remark;
    private byte[] issuer;
    private byte[] deviceUid;
}
