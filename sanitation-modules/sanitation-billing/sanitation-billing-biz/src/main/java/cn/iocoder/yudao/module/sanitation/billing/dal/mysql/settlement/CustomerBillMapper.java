package cn.iocoder.yudao.module.sanitation.billing.dal.mysql.settlement;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CustomerBillMapper {
    record ScopeRow(long projectId, String projectName, long producerId, String producerName) {}
    record BillRow(long id, long projectId, long producerId, String producerNameSnapshot,
                   LocalDate serviceMonth, int runType, BigDecimal amount, Long stateVersion,
                   Integer paidStatus, LocalDate receiptDate, Integer receiptMethod, String receiptRef,
                   Integer invoiceStatus, LocalDate invoiceDate, String invoiceRef) {}
    record Totals(BigDecimal confirmedOriginal, BigDecimal confirmedAdjustment) {}
    record LineRow(long id, int lineType, String wasteType, BigDecimal weightKg,
                   BigDecimal unitPrice, BigDecimal amount) {}

    @Select(CustomerBillSql.SCOPES_PAGE)
    List<ScopeRow> scopesPage(@Param("tenant") long tenant, @Param("user") long user,
                              @Param("asOf") LocalDateTime asOf, @Param("size") int size,
                              @Param("offset") long offset);

    @Select(CustomerBillSql.SCOPES_COUNT)
    long scopesCount(@Param("tenant") long tenant, @Param("user") long user,
                     @Param("asOf") LocalDateTime asOf);

    @Select(CustomerBillSql.BILLS)
    List<BillRow> bills(@Param("tenant") long tenant, @Param("project") long project,
                        @Param("producer") long producer, @Param("user") long user,
                        @Param("asOf") LocalDateTime asOf, @Param("month") LocalDate month,
                        @Param("size") int size, @Param("offset") long offset);

    @Select(CustomerBillSql.BILLS_COUNT)
    long billsCount(@Param("tenant") long tenant, @Param("project") long project,
                    @Param("producer") long producer, @Param("user") long user,
                    @Param("asOf") LocalDateTime asOf, @Param("month") LocalDate month);

    @Select(CustomerBillSql.BILLS_TOTALS)
    Totals billsTotals(@Param("tenant") long tenant, @Param("project") long project,
                       @Param("producer") long producer, @Param("user") long user,
                       @Param("asOf") LocalDateTime asOf, @Param("month") LocalDate month);

    @Select(CustomerBillSql.BILL_DETAIL)
    BillRow billDetail(@Param("tenant") long tenant, @Param("project") long project,
                       @Param("producer") long producer, @Param("user") long user,
                       @Param("asOf") LocalDateTime asOf, @Param("billId") long billId);

    @Select(CustomerBillSql.LINES)
    List<LineRow> lines(@Param("tenant") long tenant, @Param("project") long project,
                        @Param("producer") long producer, @Param("user") long user,
                        @Param("asOf") LocalDateTime asOf, @Param("billId") long billId,
                        @Param("size") int size, @Param("offset") long offset);

    @Select(CustomerBillSql.LINES_COUNT)
    long linesCount(@Param("tenant") long tenant, @Param("project") long project,
                    @Param("producer") long producer, @Param("user") long user,
                    @Param("asOf") LocalDateTime asOf, @Param("billId") long billId);

    @Select(CustomerBillSql.ACTIVE_GRANT_CHECK)
    long activeGrant(@Param("tenant") long tenant, @Param("project") long project,
                     @Param("producer") long producer, @Param("user") long user,
                     @Param("asOf") LocalDateTime asOf);
}
