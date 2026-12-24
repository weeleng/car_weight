package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AnalysisOperationMapper {

    record WeighingCoverage(long effectiveCount, long knownCount, long unknownCount) {}

    @Select(AnalysisOperationSql.WEIGHING_COVERAGE)
    WeighingCoverage weighingCoverage(@Param("tenant") long tenant, @Param("project") long project,
                                      @Param("fromUtc") LocalDateTime fromUtc,
                                      @Param("toUtc") LocalDateTime toUtc);

    record TaskStatus(long totalCount, long waitingCount, long runningCount, long completedCount,
                      long cancelledCount, long invalidCount) {}

    @Select(AnalysisOperationSql.TASK_STATUS)
    TaskStatus taskStatus(@Param("tenant") long tenant, @Param("project") long project,
                          @Param("monthStart") LocalDate monthStart,
                          @Param("monthEnd") LocalDate monthEnd);

    record TaskPointResults(long eligibleCount, long pendingCount, long collectedCount,
                            long noWasteCount, long closedCount, long incompleteCount,
                            long invalidCount) {}

    @Select(AnalysisOperationSql.TASK_POINT_RESULTS)
    TaskPointResults taskPointResults(@Param("tenant") long tenant, @Param("project") long project,
                                      @Param("monthStart") LocalDate monthStart,
                                      @Param("monthEnd") LocalDate monthEnd);

    record DeliveryBatchStatus(long totalCount, long draftCount, long transitCount,
                               long deliveredCount, long cancelledCount, long invalidCount) {}

    @Select(AnalysisOperationSql.DELIVERY_BATCHES)
    DeliveryBatchStatus deliveryBatchStatus(@Param("tenant") long tenant, @Param("project") long project,
                                            @Param("monthStart") LocalDate monthStart,
                                            @Param("monthEnd") LocalDate monthEnd);

    record DeliveryAcceptedSummary(long acceptedCount, long receivedKnownCount, long receivedUnknownCount,
                                   BigDecimal receivedKnownKg, long reconciledCount,
                                   long pendingReconciliationCount, long uncomputableCount,
                                   long invalidReconciliationCount, BigDecimal reconciledEffectiveKg,
                                   BigDecimal reconciledReceivedKg, BigDecimal reconciledDifferenceKg) {}

    @Select(AnalysisOperationSql.DELIVERY_ACCEPTED)
    DeliveryAcceptedSummary deliveryAcceptedSummary(@Param("tenant") long tenant,
                                                    @Param("project") long project,
                                                    @Param("fromUtc") LocalDateTime fromUtc,
                                                    @Param("toUtc") LocalDateTime toUtc);

    record DeliveryFacilityRow(long facilityId, String facilityName, long acceptedCount,
                               long receivedKnownCount, long receivedUnknownCount,
                               BigDecimal receivedKnownKg) {}

    @Select(AnalysisOperationSql.DELIVERY_FACILITIES)
    List<DeliveryFacilityRow> deliveryFacilities(@Param("tenant") long tenant,
                                                 @Param("project") long project,
                                                 @Param("fromUtc") LocalDateTime fromUtc,
                                                 @Param("toUtc") LocalDateTime toUtc,
                                                 @Param("limit") int limit);
}
