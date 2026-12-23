package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryRecordDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DeliveryRecordMapper extends BaseMapperX<DeliveryRecordDO> {

    default DeliveryRecordDO lock(long project, long id) {
        return selectOne(Wrappers.<DeliveryRecordDO>lambdaQuery().eq(DeliveryRecordDO::getProjectId, project)
                .eq(DeliveryRecordDO::getId, id).last("FOR UPDATE"));
    }
}
