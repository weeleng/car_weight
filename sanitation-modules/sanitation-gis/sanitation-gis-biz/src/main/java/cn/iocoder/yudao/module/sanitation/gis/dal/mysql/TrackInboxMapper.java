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

    @Select(TrackSql.DIAGNOSTICS)
    List<Diagnostic> diagnostics(@Param("tenant") long tenant,@Param("project") long project,
                                  @Param("vehicles") List<Long> vehicles);
}
