package cn.iocoder.yudao.module.sanitation.billing.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.BillingRuleDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BillingRuleMapper extends BaseMapperX<BillingRuleDO> {
}
