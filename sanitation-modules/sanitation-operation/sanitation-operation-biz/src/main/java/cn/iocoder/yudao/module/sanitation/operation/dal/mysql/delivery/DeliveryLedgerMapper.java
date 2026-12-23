package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery;

import cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO;
import org.apache.ibatis.annotations.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Mapper
public interface DeliveryLedgerMapper {
    record CandidateReview(long weighingId, String reviewStatus) {}

    @Select(DeliveryLedgerSql.CANDIDATE_REVIEWS)
    List<CandidateReview> candidateReviews(@Param("tenant") long tenant, @Param("project") long project,
                                           @Param("ids") List<Long> ids);

    record BasisRow(long weighingId,long linkId,LocalDateTime occurredAt,Long reviewId,Integer revision,
                    String decision,BigDecimal weight) {}

    record Row(long batchId,long projectId,long vehicleId,String plate,String facility,String wasteType,
               LocalDate workDate,int batchStatus,Long deliveryId,Integer deliveryStatus,Integer deliveryVersion,
               LocalDateTime businessTime,BigDecimal receivedKg,BigDecimal snapshotKg,String snapshotDigest,
               Integer reconciliationStatus) {}

    @Select(DeliveryLedgerSql.BASIS)
    List<BasisRow> basis(@Param("tenant") long tenant,@Param("project") long project,@Param("batch") long batch);

    @Select(DeliveryLedgerSql.ROWS)
    List<Row> rows(@Param("tenant") long tenant,@Param("projects") Set<Long> projects,@Param("f") DeliveryVO.Page req,
                   @Param("start") LocalDateTime start,@Param("end") LocalDateTime end,@Param("limit") int limit,
                   @Param("offset") long offset);

    @Select(DeliveryLedgerSql.COUNT)
    long count(@Param("tenant") long tenant,@Param("projects") Set<Long> projects,@Param("f") DeliveryVO.Page req,
               @Param("start") LocalDateTime start,@Param("end") LocalDateTime end);
}
