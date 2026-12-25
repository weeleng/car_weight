package cn.iocoder.yudao.module.sanitation.event.dal.mysql.exceptioncase;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.event.dal.dataobject.exceptioncase.OperationExceptionDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OperationExceptionMapper extends BaseMapperX<OperationExceptionDO> {

    record ActiveKey(long id, Long sourceId, String exceptionType) {}

    @Select("SELECT UTC_TIMESTAMP(3)")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    LocalDateTime databaseTime();

    @Select("SELECT * FROM sanitation_operation_exception WHERE tenant_id=#{tenant} "
            + "AND project_id=#{project} AND id=#{id} AND deleted=0")
    OperationExceptionDO selectScoped(@Param("tenant") long tenant, @Param("project") long project,
                                      @Param("id") long id);

    @Select("SELECT * FROM sanitation_operation_exception WHERE tenant_id=#{tenant} "
            + "AND project_id=#{project} AND id=#{id} AND deleted=0 FOR UPDATE")
    OperationExceptionDO selectScopedForUpdate(@Param("tenant") long tenant, @Param("project") long project,
                                               @Param("id") long id);

    @Select("SELECT * FROM sanitation_operation_exception WHERE tenant_id=#{tenant} "
            + "AND project_id=#{project} AND source_type=#{sourceType} AND source_id=#{sourceId} "
            + "AND exception_type=#{exceptionType} AND active_marker=1 AND deleted=0 FOR UPDATE")
    OperationExceptionDO selectActiveForUpdate(@Param("tenant") long tenant, @Param("project") long project,
                                               @Param("sourceType") String sourceType,
                                               @Param("sourceId") long sourceId,
                                               @Param("exceptionType") String exceptionType);

    @Select("<script>SELECT id,source_id AS sourceId,exception_type AS exceptionType "
            + "FROM sanitation_operation_exception WHERE tenant_id=#{tenant} AND project_id=#{project} "
            + "AND source_type=#{sourceType} AND active_marker=1 AND deleted=0 AND source_id IN "
            + "<foreach collection=\"sourceIds\" item=\"sourceId\" open=\"(\" separator=\",\" close=\")\">"
            + "#{sourceId}</foreach></script>")
    List<ActiveKey> activeForCandidates(@Param("tenant") long tenant, @Param("project") long project,
                                        @Param("sourceType") String sourceType,
                                        @Param("sourceIds") List<Long> sourceIds);

    @Select("<script>SELECT * FROM sanitation_operation_exception "
            + "WHERE tenant_id=#{tenant} AND project_id=#{project} AND deleted=0 "
            + "AND source_type=#{sourceType} AND observed_at &gt;= #{fromUtc} AND observed_at &lt; #{toUtc} "
            + "<if test=\"status != null\">AND status=#{status}</if> "
            + "<if test=\"exceptionType != null\">AND exception_type=#{exceptionType}</if> "
            + "ORDER BY observed_at DESC, id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<OperationExceptionDO> page(@Param("tenant") long tenant, @Param("project") long project,
                                    @Param("sourceType") String sourceType,
                                    @Param("fromUtc") LocalDateTime fromUtc,
                                    @Param("toUtc") LocalDateTime toUtc,
                                    @Param("status") Integer status,
                                    @Param("exceptionType") String exceptionType,
                                    @Param("limit") int limit, @Param("offset") long offset);

    @Select("<script>SELECT COUNT(*) FROM sanitation_operation_exception "
            + "WHERE tenant_id=#{tenant} AND project_id=#{project} AND deleted=0 "
            + "AND source_type=#{sourceType} AND observed_at &gt;= #{fromUtc} AND observed_at &lt; #{toUtc} "
            + "<if test=\"status != null\">AND status=#{status}</if> "
            + "<if test=\"exceptionType != null\">AND exception_type=#{exceptionType}</if></script>")
    long pageCount(@Param("tenant") long tenant, @Param("project") long project,
                   @Param("sourceType") String sourceType,
                   @Param("fromUtc") LocalDateTime fromUtc,
                   @Param("toUtc") LocalDateTime toUtc,
                   @Param("status") Integer status,
                   @Param("exceptionType") String exceptionType);

    @Update("UPDATE sanitation_operation_exception SET status=#{toStatus}, version=#{newVersion}, "
            + "active_marker=#{activeMarker,jdbcType=INTEGER}, updater=#{updater} "
            + "WHERE tenant_id=#{tenant} AND project_id=#{project} AND id=#{id} "
            + "AND status=#{fromStatus} AND version=#{expectedVersion} AND deleted=0")
    int updateStatus(@Param("tenant") long tenant, @Param("project") long project, @Param("id") long id,
                     @Param("fromStatus") int fromStatus, @Param("expectedVersion") int expectedVersion,
                     @Param("toStatus") int toStatus, @Param("newVersion") int newVersion,
                     @Param("activeMarker") Integer activeMarker, @Param("updater") String updater);
}
