package cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("sanitation_producer")
@Data
@EqualsAndHashCode(callSuper = true)
public class ProducerDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Integer status;
    private String producerCode;
    private String producerName;
    private String producerType;
    private String creditCode;
    private String contactName;
    private String contactPhone;
    private String address;
    private String remark;
}
