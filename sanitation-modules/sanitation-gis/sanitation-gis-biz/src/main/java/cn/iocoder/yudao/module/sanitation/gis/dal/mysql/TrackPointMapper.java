package cn.iocoder.yudao.module.sanitation.gis.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.TrackPointDO;
import org.apache.ibatis.annotations.*;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface TrackPointMapper extends BaseMapperX<TrackPointDO> {
    @Select(TrackSql.HISTORY)
    List<TrackPointDO> history(@Param("tenant") long tenant,@Param("project") long project,@Param("vehicle") long vehicle,
            @Param("start") LocalDateTime start,@Param("end") LocalDateTime end,@Param("after") LocalDateTime after,
            @Param("event") Long event,@Param("limit") int limit);

    @Select(TrackSql.NEARBY)
    TrackPointDO nearby(@Param("tenant") long tenant,@Param("project") long project,@Param("vehicle") long vehicle,
            @Param("history") long history,@Param("start") LocalDateTime start,@Param("end") LocalDateTime end);

    @Select(TrackSql.LATEST)
    List<TrackPointDO> latest(@Param("tenant") long tenant,@Param("project") long project,
                              @Param("histories") List<Long> histories);
}
