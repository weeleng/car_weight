package cn.iocoder.yudao.module.sanitation.billing.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.BillingBasisDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BillingBasisMapper extends BaseMapperX<BillingBasisDO> {
    @org.apache.ibatis.annotations.Select("""
            SELECT x.source_key FROM sanitation_billing_basis x
            JOIN sanitation_billing_line l ON l.tenant_id=x.tenant_id AND l.project_id=x.project_id
                AND l.id=x.line_id AND l.deleted=0
            JOIN sanitation_billing_bill b ON b.tenant_id=l.tenant_id AND b.project_id=l.project_id
                AND b.id=l.bill_id AND b.deleted=0
            JOIN sanitation_billing_run r ON r.tenant_id=b.tenant_id AND r.project_id=b.project_id
                AND r.id=b.run_id AND r.deleted=0
            WHERE x.tenant_id=#{tenant} AND x.project_id=#{project} AND x.active_marker=1 AND x.deleted=0
              AND l.line_type=1 AND r.service_month=#{month} AND (#{own} IS NULL OR r.id<>#{own})
            ORDER BY x.source_key
            """)
    java.util.List<String> activeFixedKeys(@org.apache.ibatis.annotations.Param("tenant") long tenant,
            @org.apache.ibatis.annotations.Param("project") long project,
            @org.apache.ibatis.annotations.Param("month") java.time.LocalDate month,
            @org.apache.ibatis.annotations.Param("own") Long own);
}
