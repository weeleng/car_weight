package cn.iocoder.yudao.module.sanitation.billing.dal.mysql.settlement;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.settlement.BillSettlementDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface BillSettlementMapper extends BaseMapperX<BillSettlementDO> {
    record BillFact(long id, BigDecimal amount, int runStatus) {}
    record StatusFact(long billId, BigDecimal amount, int runStatus, Long version,
                      Integer paidStatus, LocalDate receiptDate, Integer receiptMethod, String receiptRef,
                      Integer invoiceStatus, LocalDate invoiceDate, String invoiceRef) {}

    @Select("SELECT UTC_TIMESTAMP(3)")
    LocalDateTime databaseTime();

    @Select("""
            SELECT COUNT(*)
              FROM sanitation_billing_customer_grant
             WHERE tenant_id=#{tenant} AND project_id=#{project} AND producer_id=#{producer}
               AND user_id=#{user} AND deleted=0 AND valid_from<=#{asOf} AND valid_to IS NULL
            """)
    long activeGrant(@Param("tenant") long tenant, @Param("project") long project,
                     @Param("producer") long producer, @Param("user") long user,
                     @Param("asOf") LocalDateTime asOf);

    @Select("""
            SELECT * FROM sanitation_billing_bill_settlement
             WHERE tenant_id=#{tenant} AND project_id=#{project} AND bill_id=#{bill}
               AND deleted=0 LIMIT 1 FOR UPDATE
            """)
    BillSettlementDO selectForUpdate(@Param("tenant") long tenant, @Param("project") long project,
                                     @Param("bill") long bill);

    @Select("""
            SELECT b.id, b.amount, r.status AS run_status
              FROM sanitation_billing_bill b
              JOIN sanitation_billing_run r
                ON r.tenant_id=b.tenant_id AND r.project_id=b.project_id
               AND r.id=b.run_id AND r.deleted=0
             WHERE b.tenant_id=#{tenant} AND b.project_id=#{project} AND b.id=#{bill}
               AND b.deleted=0 LIMIT 1
            """)
    BillFact selectBillFact(@Param("tenant") long tenant, @Param("project") long project,
                            @Param("bill") long bill);

    @Select("""
            <script>
            SELECT b.id AS bill_id, b.amount, r.status AS run_status,
                   s.version, s.paid_status, s.receipt_date, s.receipt_method, s.receipt_ref,
                   s.invoice_status, s.invoice_date, s.invoice_ref
              FROM sanitation_billing_bill b
              JOIN sanitation_billing_run r
                ON r.tenant_id=b.tenant_id AND r.project_id=b.project_id
               AND r.id=b.run_id AND r.deleted=0
              LEFT JOIN sanitation_billing_bill_settlement s
                ON s.tenant_id=b.tenant_id AND s.project_id=b.project_id
               AND s.bill_id=b.id AND s.deleted=0
             WHERE b.tenant_id=#{tenant} AND b.project_id=#{project} AND b.deleted=0
               AND b.id IN
               <foreach collection="billIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    List<StatusFact> selectStatuses(@Param("tenant") long tenant, @Param("project") long project,
                                    @Param("billIds") List<Long> billIds);

    @Update("""
            UPDATE sanitation_billing_bill_settlement
               SET version=#{version}, paid_status=#{paidStatus}, receipt_date=#{receiptDate,jdbcType=DATE},
                   receipt_method=#{receiptMethod,jdbcType=TINYINT}, receipt_ref=#{receiptRef,jdbcType=VARCHAR},
                   invoice_status=#{invoiceStatus}, invoice_date=#{invoiceDate,jdbcType=DATE},
                   invoice_ref=#{invoiceRef,jdbcType=VARCHAR}
             WHERE tenant_id=#{tenant} AND project_id=#{project} AND bill_id=#{bill}
               AND version=#{expectedVersion} AND deleted=0
            """)
    int casUpdate(@Param("tenant") long tenant, @Param("project") long project, @Param("bill") long bill,
                  @Param("expectedVersion") long expectedVersion, @Param("version") long version,
                  @Param("paidStatus") int paidStatus, @Param("receiptDate") LocalDate receiptDate,
                  @Param("receiptMethod") Integer receiptMethod, @Param("receiptRef") String receiptRef,
                  @Param("invoiceStatus") int invoiceStatus, @Param("invoiceDate") LocalDate invoiceDate,
                  @Param("invoiceRef") String invoiceRef);
}
