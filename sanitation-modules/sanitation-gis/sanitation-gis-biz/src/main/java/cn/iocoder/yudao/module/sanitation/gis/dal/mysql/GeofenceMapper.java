package cn.iocoder.yudao.module.sanitation.gis.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.GeofenceDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface GeofenceMapper extends BaseMapperX<GeofenceDO> {
    @Select("SELECT 1")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Integer flushSessionCache();

    @Select("SELECT UTC_TIMESTAMP(3)")
    LocalDateTime databaseTime();

    @Select("""
            SELECT * FROM sanitation_geofence
             WHERE tenant_id = #{tenant} AND project_id = #{project}
               AND id = #{geofenceId} AND deleted = 0 LIMIT 1
            """)
    GeofenceDO selectScoped(@Param("tenant") long tenant, @Param("project") long project,
                            @Param("geofenceId") long geofenceId);

    @Select("""
            SELECT * FROM sanitation_geofence
             WHERE tenant_id = #{tenant} AND project_id = #{project}
               AND geofence_code = #{code} AND deleted = 0 LIMIT 1
            """)
    GeofenceDO selectByCode(@Param("tenant") long tenant, @Param("project") long project,
                            @Param("code") String code);
}
