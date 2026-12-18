package cn.iocoder.yudao.module.sanitation.base.dal.dataobject.rfidbinding;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("sanitation_rfid_binding")
@Data
@EqualsAndHashCode(callSuper = true)
public class RfidBindingDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Long producerId;
    private Long servicePointId;
    private Long version;
    private Integer capacityLiter;
    private String identificationType;
    private String identificationNamespace;
    private String remark;
    private java.time.LocalDateTime validFrom;
    private java.time.LocalDateTime validTo;
    private byte[] identificationValue;
}
