package cn.iocoder.yudao.module.sanitation.billing.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.BillingCommandDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BillingCommandMapper extends BaseMapperX<BillingCommandDO> {
    @org.apache.ibatis.annotations.Select("SELECT UTC_TIMESTAMP(3)")
    java.time.LocalDateTime databaseTime();
}
