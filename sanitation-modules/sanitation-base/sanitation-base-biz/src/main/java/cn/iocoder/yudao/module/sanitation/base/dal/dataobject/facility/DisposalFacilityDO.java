package cn.iocoder.yudao.module.sanitation.base.dal.dataobject.facility;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.*;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_disposal_facility")
public class DisposalFacilityDO extends TenantBaseDO {
    @TableId
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String facilityCode;
    private String facilityName;
    private Integer facilityType;
    private String operatorName;
    private Integer wasteMask;
    private String address;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String contactName;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String contactPhone;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String receivingHours;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal longitude;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal latitude;
    private Integer status;
    private Integer version;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;
}
