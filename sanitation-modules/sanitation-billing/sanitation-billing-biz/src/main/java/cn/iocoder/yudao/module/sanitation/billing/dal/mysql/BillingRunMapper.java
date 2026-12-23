package cn.iocoder.yudao.module.sanitation.billing.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.BillingRunDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BillingRunMapper extends BaseMapperX<BillingRunDO> {
    @org.apache.ibatis.annotations.Select("""
            SELECT COUNT(*) FROM sanitation_billing_run r
            JOIN sanitation_billing_bill b ON b.tenant_id=r.tenant_id AND b.project_id=r.project_id
                 AND b.run_id=r.id AND b.deleted=0
            JOIN sanitation_billing_line l ON l.tenant_id=r.tenant_id AND l.project_id=r.project_id
                 AND l.bill_id=b.id AND l.deleted=0
            WHERE l.rule_id=#{id}
            AND r.tenant_id=#{tenant} AND r.project_id=#{project} AND r.status=1 AND r.deleted=0
            AND DATE_ADD(r.service_month, INTERVAL 1 MONTH) > #{cutoff}
            """)
    long confirmedRuleCoverage(@org.apache.ibatis.annotations.Param("tenant") long tenant,
                               @org.apache.ibatis.annotations.Param("project") long project,
                               @org.apache.ibatis.annotations.Param("id") long id,
                               @org.apache.ibatis.annotations.Param("cutoff") java.time.LocalDate cutoff);
    @org.apache.ibatis.annotations.Select("""
            SELECT COUNT(*) FROM sanitation_billing_run r
            JOIN sanitation_billing_bill b ON b.tenant_id=r.tenant_id AND b.project_id=r.project_id
                 AND b.run_id=r.id AND b.deleted=0
            JOIN sanitation_billing_line l ON l.tenant_id=r.tenant_id AND l.project_id=r.project_id
                 AND l.bill_id=b.id AND l.deleted=0
            JOIN sanitation_billing_rule p ON p.tenant_id=r.tenant_id AND p.project_id=r.project_id
                 AND p.id=l.rule_id AND p.deleted=0
            WHERE p.contract_id=#{id}
            AND r.tenant_id=#{tenant} AND r.project_id=#{project} AND r.status=1 AND r.deleted=0
            AND DATE_ADD(r.service_month, INTERVAL 1 MONTH) > #{cutoff}
            """)
    long confirmedContractCoverage(@org.apache.ibatis.annotations.Param("tenant") long tenant,
                               @org.apache.ibatis.annotations.Param("project") long project,
                               @org.apache.ibatis.annotations.Param("id") long id,
                               @org.apache.ibatis.annotations.Param("cutoff") java.time.LocalDate cutoff);
}
