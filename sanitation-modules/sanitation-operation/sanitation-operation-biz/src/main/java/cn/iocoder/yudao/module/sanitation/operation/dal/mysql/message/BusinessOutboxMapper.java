package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.message;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.message.BusinessOutboxDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BusinessOutboxMapper extends BaseMapperX<BusinessOutboxDO> {
}
