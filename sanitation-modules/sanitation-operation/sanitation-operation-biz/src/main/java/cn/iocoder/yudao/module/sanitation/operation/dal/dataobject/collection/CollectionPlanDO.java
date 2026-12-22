package cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sanitation_collection_plan")
public class CollectionPlanDO extends TenantBaseDO {

    @TableId
    private Long id;
    private Long projectId;
    private String planName;
    @com.baomidou.mybatisplus.annotation.TableField(updateStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
    private String remark;
    private LocalDate workDate;
    private Integer planType;
    private Integer status;
    private Integer version;
}
