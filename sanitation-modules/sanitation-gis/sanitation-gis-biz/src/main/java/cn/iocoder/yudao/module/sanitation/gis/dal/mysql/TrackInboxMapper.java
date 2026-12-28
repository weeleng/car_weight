package cn.iocoder.yudao.module.sanitation.gis.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.TrackInboxDO;
import org.apache.ibatis.annotations.*;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface TrackInboxMapper extends BaseMapperX<TrackInboxDO> {
    record Diagnostic(long vehicleId, int sourceKind, LocalDateTime receivedAt, LocalDateTime capturedAt,
                      String reasonCode) {}

    record Rejection(LocalDateTime capturedAt, String reasonCode) {}

    @Select(TrackSql.DIAGNOSTICS)
    List<Diagnostic> diagnostics(@Param("tenant") long tenant,@Param("project") long project,
                                  @Param("vehicles") List<Long> vehicles);

    @Select("""
            SELECT /*+ MAX_EXECUTION_TIME(3000) */ captured_at AS capturedAt, reason_code AS reasonCode
              FROM sanitation_track_inbox
             WHERE tenant_id = #{tenant} AND project_id = #{project} AND vehicle_id = #{vehicle}
               AND deleted = 0 AND outcome = 2
               AND captured_at >= #{from} AND captured_at < #{to}
               AND received_at >= #{from} AND received_at <= #{queriedAt}
               AND captured_at <= received_at
               AND reason_code IN ('INVALID_COORDINATE','UNSUPPORTED_COORDINATE_SYSTEM',
                     'INVALID_FIX','INVALID_QUALITY','UNRESOLVED_HISTORY','SCOPE_MISMATCH')
             ORDER BY received_at, id LIMIT #{limit}
            """)
    List<Rejection> scopedRejections(@Param("tenant") long tenant, @Param("project") long project,
                                     @Param("vehicle") long vehicle,
                                     @Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                     @Param("queriedAt") LocalDateTime queriedAt,
                                     @Param("limit") int limit);
}
