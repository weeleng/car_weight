package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OperationExceptionSourceMapper {

    record WeighingRow(long sourceId, int reviewRevision, String reviewDecision,
                       LocalDateTime receivedAt, LocalDateTime occurredAt, String timeQuality,
                       String measurementStatus, String weighingMode, BigDecimal netWeight,
                       Long vehicleHistoryId, boolean measurementProblem, boolean timeProblem,
                       boolean attributionProblem, boolean unallocatable, boolean accepted,
                       boolean unresolved, String exceptionType) {}

    record TaskRow(long sourceId, int taskVersion, int taskStatus, LocalDate workDate,
                   LocalDateTime plannedStart, LocalDateTime plannedEnd) {}

    record TaskPointRow(long sourceId, long taskId, int taskVersion, int taskStatus,
                        LocalDate workDate, int resultStatus, LocalDateTime resultAt) {}

    record DeliveryRow(long sourceId, int deliveryStatus, int revision, int resultStatus,
                       Integer reconciliationStatus, Integer pendingCount, BigDecimal effectiveKg,
                       BigDecimal receivedNetWeight, BigDecimal differenceKg, BigDecimal reminderPct,
                       LocalDateTime businessTime, LocalDateTime basisAt, String basisSha256,
                       String exceptionType) {}

    @Select(OperationExceptionSourceSql.WEIGHING_PAGE)
    List<WeighingRow> weighingPage(@Param("tenant") long tenant, @Param("project") long project,
                                   @Param("sourceId") Long sourceId,
                                   @Param("fromUtc") LocalDateTime fromUtc,
                                   @Param("toUtc") LocalDateTime toUtc,
                                   @Param("exceptionType") String exceptionType,
                                   @Param("limit") int limit, @Param("offset") long offset);

    @Select(OperationExceptionSourceSql.WEIGHING_COUNT)
    long weighingCount(@Param("tenant") long tenant, @Param("project") long project,
                       @Param("sourceId") Long sourceId,
                       @Param("fromUtc") LocalDateTime fromUtc,
                       @Param("toUtc") LocalDateTime toUtc,
                       @Param("exceptionType") String exceptionType);

    default WeighingRow weighingById(long tenant, long project, long sourceId, String exceptionType) {
        var rows = weighingPage(tenant, project, sourceId, null, null, exceptionType, 1, 0);
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Select(OperationExceptionSourceSql.TASK_PAGE)
    List<TaskRow> taskPage(@Param("tenant") long tenant, @Param("project") long project,
                           @Param("fromUtc") LocalDateTime fromUtc, @Param("toUtc") LocalDateTime toUtc,
                           @Param("dbCutoff") LocalDateTime dbCutoff,
                           @Param("limit") int limit, @Param("offset") long offset);

    @Select(OperationExceptionSourceSql.TASK_COUNT)
    long taskCount(@Param("tenant") long tenant, @Param("project") long project,
                   @Param("fromUtc") LocalDateTime fromUtc, @Param("toUtc") LocalDateTime toUtc,
                   @Param("dbCutoff") LocalDateTime dbCutoff);

    @Select(OperationExceptionSourceSql.TASK_BY_ID)
    TaskRow taskById(@Param("tenant") long tenant, @Param("project") long project,
                     @Param("sourceId") long sourceId, @Param("dbCutoff") LocalDateTime dbCutoff);

    @Select(OperationExceptionSourceSql.TASK_POINT_PAGE)
    List<TaskPointRow> taskPointPage(@Param("tenant") long tenant, @Param("project") long project,
                                     @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate,
                                     @Param("limit") int limit, @Param("offset") long offset);

    @Select(OperationExceptionSourceSql.TASK_POINT_COUNT)
    long taskPointCount(@Param("tenant") long tenant, @Param("project") long project,
                        @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    @Select(OperationExceptionSourceSql.TASK_POINT_BY_ID)
    TaskPointRow taskPointById(@Param("tenant") long tenant, @Param("project") long project,
                               @Param("sourceId") long sourceId);

    @Select(OperationExceptionSourceSql.DELIVERY_PAGE)
    List<DeliveryRow> deliveryPage(@Param("tenant") long tenant, @Param("project") long project,
                                   @Param("fromUtc") LocalDateTime fromUtc, @Param("toUtc") LocalDateTime toUtc,
                                   @Param("limit") int limit, @Param("offset") long offset);

    @Select(OperationExceptionSourceSql.DELIVERY_COUNT)
    long deliveryCount(@Param("tenant") long tenant, @Param("project") long project,
                       @Param("fromUtc") LocalDateTime fromUtc, @Param("toUtc") LocalDateTime toUtc);

    @Select(OperationExceptionSourceSql.DELIVERY_BY_ID)
    DeliveryRow deliveryById(@Param("tenant") long tenant, @Param("project") long project,
                             @Param("sourceId") long sourceId,
                             @Param("exceptionType") String exceptionType);

    @Select("SELECT UTC_TIMESTAMP(3)")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    LocalDateTime databaseTime();
}
