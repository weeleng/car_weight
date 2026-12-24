package cn.iocoder.yudao.module.sanitation.billing.dal.mysql;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Mapper
public interface AnalysisBillingMapper {

    String BREAKDOWN = """
            SELECT r.run_type AS runType, r.status AS status,
                   COUNT(*) AS billCount,
                   COUNT(b.amount) AS nonNullAmountCount,
                   COALESCE(SUM(b.amount),0) AS amountSum
            FROM sanitation_billing_bill b
            JOIN sanitation_billing_run r ON r.tenant_id=b.tenant_id AND r.project_id=b.project_id
                AND r.id=b.run_id AND r.deleted=0
            WHERE b.tenant_id=#{tenant} AND b.project_id=#{project} AND b.deleted=0
              AND r.service_month=#{month}
            GROUP BY r.run_type, r.status
            ORDER BY r.run_type, r.status
            """;

    record Breakdown(Integer runType, Integer status, Long billCount,
                     Long nonNullAmountCount, BigDecimal amountSum) {}

    @Select(BREAKDOWN)
    List<Breakdown> breakdown(@Param("tenant") long tenant, @Param("project") long project,
                              @Param("month") LocalDate month);
}
