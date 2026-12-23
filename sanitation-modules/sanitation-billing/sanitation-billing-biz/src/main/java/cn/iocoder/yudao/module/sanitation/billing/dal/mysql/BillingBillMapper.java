package cn.iocoder.yudao.module.sanitation.billing.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.BillingBillDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BillingBillMapper extends BaseMapperX<BillingBillDO> {
    record Row(long id, long producerId, String producer, long runId, int runType, int status,
               java.time.LocalDate serviceMonth, java.math.BigDecimal amount) {}

    @org.apache.ibatis.annotations.Select(BillingSql.BILLS)
    java.util.List<Row> pageRows(@org.apache.ibatis.annotations.Param("tenant") long tenant,
                                @org.apache.ibatis.annotations.Param("project") long project,
                                @org.apache.ibatis.annotations.Param("month") java.time.LocalDate month,
                                @org.apache.ibatis.annotations.Param("producer") Long producer,
                                @org.apache.ibatis.annotations.Param("size") int size,
                                @org.apache.ibatis.annotations.Param("offset") long offset);

    @org.apache.ibatis.annotations.Select(BillingSql.COUNT)
    long countRows(@org.apache.ibatis.annotations.Param("tenant") long tenant,
                   @org.apache.ibatis.annotations.Param("project") long project,
                   @org.apache.ibatis.annotations.Param("month") java.time.LocalDate month,
                   @org.apache.ibatis.annotations.Param("producer") Long producer);
    record Totals(java.math.BigDecimal original, java.math.BigDecimal adjustment) {}

    @org.apache.ibatis.annotations.Select(BillingSql.TOTALS)
    Totals totals(@org.apache.ibatis.annotations.Param("tenant") long tenant,
                  @org.apache.ibatis.annotations.Param("project") long project,
                  @org.apache.ibatis.annotations.Param("month") java.time.LocalDate month,
                  @org.apache.ibatis.annotations.Param("producer") Long producer);
}
