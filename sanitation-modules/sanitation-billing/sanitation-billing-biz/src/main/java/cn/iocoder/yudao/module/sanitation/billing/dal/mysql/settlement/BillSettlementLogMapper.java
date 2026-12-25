package cn.iocoder.yudao.module.sanitation.billing.dal.mysql.settlement;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.settlement.BillSettlementLogDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BillSettlementLogMapper extends BaseMapperX<BillSettlementLogDO> {
    @Select("""
            SELECT * FROM sanitation_billing_bill_settlement_log
             WHERE tenant_id=#{tenant} AND project_id=#{project}
               AND request_id=#{requestId} AND deleted=0 LIMIT 1
            """)
    BillSettlementLogDO selectByRequest(@Param("tenant") long tenant, @Param("project") long project,
                                        @Param("requestId") String requestId);
}
