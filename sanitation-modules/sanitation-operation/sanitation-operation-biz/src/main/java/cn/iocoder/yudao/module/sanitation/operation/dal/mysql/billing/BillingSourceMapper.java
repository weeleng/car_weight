package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.billing;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface BillingSourceMapper {
    record Row(long weighingId, LocalDateTime occurredAt, LocalDateTime receivedAt, String timeQuality,
               boolean trustedVehicle, String wasteType, String mode, Long reviewId, Integer reviewRevision,
               String decision, BigDecimal reviewedWeight, int reviewDetailCount, Long detailId, Integer detailNo,
               Integer reviewedDetailNo, BigDecimal detailWeight, String attributionState, Long producerId,
               String producerName, Long servicePointId, String servicePointName, Long deliveryId,
               Long deliveryRevisionId, String deliveryBasisDigest) {}

    @Select(BillingSourceSql.SCOPE)
    List<Row> scope(@Param("tenant") long tenant, @Param("project") long project,
                    @Param("start") LocalDateTime start, @Param("end") LocalDateTime end, @Param("limit") int limit);

    @Select(BillingSourceSql.CLAIMS)
    List<Row> claims(@Param("tenant") long tenant, @Param("project") long project, @Param("ids") List<Long> ids);
}
