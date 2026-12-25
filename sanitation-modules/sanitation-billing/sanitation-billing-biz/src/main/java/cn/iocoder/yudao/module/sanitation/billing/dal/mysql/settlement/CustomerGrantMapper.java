package cn.iocoder.yudao.module.sanitation.billing.dal.mysql.settlement;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.settlement.CustomerGrantDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface CustomerGrantMapper extends BaseMapperX<CustomerGrantDO> {
    @Select("SELECT UTC_TIMESTAMP(3)")
    LocalDateTime databaseTime();

    @Select("""
            SELECT COUNT(*) FROM system_users
             WHERE tenant_id=#{tenant} AND id=#{user} AND status=0 AND deleted=0
            """)
    long enabledTenantUser(@Param("tenant") long tenant, @Param("user") long user);

    @Select("""
            SELECT COUNT(*) FROM sanitation_producer
             WHERE tenant_id=#{tenant} AND project_id=#{project} AND id=#{producer} AND deleted=0
            """)
    long producer(@Param("tenant") long tenant, @Param("project") long project,
                  @Param("producer") long producer);

    @Select("""
            SELECT producer_name FROM sanitation_producer
             WHERE tenant_id=#{tenant} AND project_id=#{project} AND id=#{producer} AND deleted=0
            """)
    String producerName(@Param("tenant") long tenant, @Param("project") long project,
                        @Param("producer") long producer);

    @Select("""
            SELECT COUNT(*)
              FROM sanitation_billing_customer_grant
             WHERE tenant_id=#{tenant} AND project_id=#{project} AND producer_id=#{producer}
               AND user_id=#{user} AND deleted=0 AND valid_to IS NULL AND valid_from<=#{asOf}
            """)
    long activeGrant(@Param("tenant") long tenant, @Param("project") long project,
                     @Param("producer") long producer, @Param("user") long user,
                     @Param("asOf") LocalDateTime asOf);

    @Select("""
            SELECT * FROM sanitation_billing_customer_grant
             WHERE tenant_id=#{tenant} AND project_id=#{project} AND producer_id=#{producer}
               AND user_id=#{user} AND deleted=0 AND valid_to IS NULL
             LIMIT 1 FOR UPDATE
            """)
    CustomerGrantDO selectActiveForUpdate(@Param("tenant") long tenant, @Param("project") long project,
                                          @Param("producer") long producer, @Param("user") long user);

    @Select("""
            SELECT * FROM sanitation_billing_customer_grant
             WHERE tenant_id=#{tenant} AND project_id=#{project} AND producer_id=#{producer}
               AND user_id=#{user} AND deleted=0
             ORDER BY version DESC LIMIT 1 FOR UPDATE
            """)
    CustomerGrantDO selectLatestForUpdate(@Param("tenant") long tenant, @Param("project") long project,
                                          @Param("producer") long producer, @Param("user") long user);

    @Select("""
            SELECT * FROM sanitation_billing_customer_grant
             WHERE tenant_id=#{tenant} AND project_id=#{project}
               AND grant_request_id=#{requestId} AND deleted=0 LIMIT 1
            """)
    CustomerGrantDO selectByGrantRequest(@Param("tenant") long tenant, @Param("project") long project,
                                         @Param("requestId") String requestId);

    @Select("""
            SELECT * FROM sanitation_billing_customer_grant
             WHERE tenant_id=#{tenant} AND project_id=#{project}
               AND revoke_request_id=#{requestId} AND deleted=0 LIMIT 1
            """)
    CustomerGrantDO selectByRevokeRequest(@Param("tenant") long tenant, @Param("project") long project,
                                          @Param("requestId") String requestId);
}
