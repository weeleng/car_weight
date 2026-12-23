package cn.iocoder.yudao.module.sanitation.billing.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.BillingLineDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BillingLineMapper extends BaseMapperX<BillingLineDO> {
    record Prior(long producerId, long ruleId, java.math.BigDecimal kg, java.math.BigDecimal amount) {}

    @org.apache.ibatis.annotations.Select("""
            SELECT b.producer_id,l.rule_id,SUM(l.weight_kg) AS kg,SUM(l.amount) AS amount
            FROM sanitation_billing_run r
            JOIN sanitation_billing_bill b ON b.tenant_id=r.tenant_id AND b.project_id=r.project_id
                AND b.run_id=r.id AND b.deleted=0
            JOIN sanitation_billing_line l ON l.tenant_id=b.tenant_id AND l.project_id=b.project_id
                AND l.bill_id=b.id AND l.deleted=0
            WHERE r.tenant_id=#{tenant} AND r.project_id=#{project} AND r.service_month=#{month}
              AND r.status=1 AND r.run_type IN (0,1) AND l.line_type=0 AND r.deleted=0
            GROUP BY b.producer_id,l.rule_id
            """)
    java.util.List<Prior> confirmedTotals(@org.apache.ibatis.annotations.Param("tenant") long tenant,
            @org.apache.ibatis.annotations.Param("project") long project,
            @org.apache.ibatis.annotations.Param("month") java.time.LocalDate month);
    record Adjusted(long id, java.math.BigDecimal amount) {}

    @org.apache.ibatis.annotations.Select("""
            SELECT l.id,l.amount FROM sanitation_billing_line l
            JOIN sanitation_billing_bill b ON b.tenant_id=l.tenant_id AND b.project_id=l.project_id
                AND b.id=l.bill_id AND b.deleted=0
            JOIN sanitation_billing_run r ON r.tenant_id=b.tenant_id AND r.project_id=b.project_id
                AND r.id=b.run_id AND r.deleted=0
            WHERE l.tenant_id=#{tenant} AND l.project_id=#{project} AND l.original_line_id=#{original}
              AND l.line_type=2 AND l.adjustment_active=1 AND r.run_type=2 AND r.status=1 AND l.deleted=0
            ORDER BY l.id
            """)
    java.util.List<Adjusted> confirmedAdjustments(@org.apache.ibatis.annotations.Param("tenant") long tenant,
            @org.apache.ibatis.annotations.Param("project") long project,
            @org.apache.ibatis.annotations.Param("original") long original);
}
