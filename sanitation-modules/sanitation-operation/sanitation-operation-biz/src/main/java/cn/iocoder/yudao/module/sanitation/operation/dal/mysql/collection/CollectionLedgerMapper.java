package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CollectionLedgerMapper {
    record Row(long id, LocalDateTime occurredAt, String review, BigDecimal kg) {}
    record Totals(long records, long effectiveRecords, long qualityCount, BigDecimal effectiveKg) {}

    @Select(CollectionLedgerSql.ROWS)
    List<Row> rows(@Param("tenant") long tenant, @Param("project") long project, @Param("task") long task,
                   @Param("limit") int limit, @Param("offset") long offset);

    @Select(CollectionLedgerSql.TOTALS)
    Totals totals(@Param("tenant") long tenant, @Param("project") long project, @Param("task") long task);
}
