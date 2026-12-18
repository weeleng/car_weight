package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
@TableName("sanitation_weighing_detail")
public class WeighingDetailDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long weighingId;
    private Integer detailNo;
    private String binPosition;
    private String identificationType;
    private byte[] identificationValue;
    private String identificationStatus;
    private Long producerId;
    private Long servicePointId;
    private String attributionStatus;
    private BigDecimal grossWeight;
    private BigDecimal tareWeight;
    private BigDecimal netWeight;
    private String identificationNamespace;
    private byte[] normalizedIdentificationValue;
    private Long rfidBindingId;
    private Integer capacityLiter;
    private String producerNameSnapshot;
    private String servicePointNameSnapshot;
}
