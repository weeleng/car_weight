package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingRecordDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface WeighingRecordMapper extends BaseMapperX<WeighingRecordDO> {
}
