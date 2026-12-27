package cn.iocoder.yudao.module.sanitation.base.dal.mysql.location;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.location.ServicePointLocationVersionDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ServicePointLocationVersionMapper extends BaseMapperX<ServicePointLocationVersionDO> {
    @Select("SELECT 1")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Integer flushAuthorizationCache();

    record LocationRow(Long projectId, Long producerId, Long servicePointId, String name, String address,
                       Integer archiveStatus, Integer parentStatus, Long versionId, Integer version,
                       Integer positionStatus, BigDecimal longitude, BigDecimal latitude, Integer coordinateSystem,
                       Integer sourceKind, String sourceProvider, String sourceReference, BigDecimal accuracyM,
                       String objectNameSnapshot, String addressSnapshot, Long actorUserId,
                       LocalDateTime actedAt, String reason) {}

    default ServicePointLocationVersionDO latest(long tenant, long project, long producerId, long servicePointId) {
        return selectOne(Wrappers.<ServicePointLocationVersionDO>lambdaQuery()
                .eq(ServicePointLocationVersionDO::getTenantId, tenant)
                .eq(ServicePointLocationVersionDO::getProjectId, project)
                .eq(ServicePointLocationVersionDO::getProducerId, producerId)
                .eq(ServicePointLocationVersionDO::getServicePointId, servicePointId)
                .orderByDesc(ServicePointLocationVersionDO::getVersion)
                .last("LIMIT 1"));
    }

    default ServicePointLocationVersionDO selectByRequest(long tenant, long project, String requestId) {
        return selectOne(Wrappers.<ServicePointLocationVersionDO>lambdaQuery()
                .eq(ServicePointLocationVersionDO::getTenantId, tenant)
                .eq(ServicePointLocationVersionDO::getProjectId, project)
                .eq(ServicePointLocationVersionDO::getRequestId, requestId)
                .last("LIMIT 1"));
    }

    @Select("""
            <script>
            SELECT sp.project_id AS projectId, sp.producer_id AS producerId, sp.id AS servicePointId,
                   sp.point_name AS name, sp.address AS address, sp.status AS archiveStatus,
                   p.status AS parentStatus, lv.id AS versionId, lv.version AS version,
                   lv.position_status AS positionStatus, lv.longitude AS longitude, lv.latitude AS latitude,
                   lv.coordinate_system AS coordinateSystem, lv.source_kind AS sourceKind,
                   lv.source_provider AS sourceProvider, lv.source_reference AS sourceReference,
                   lv.accuracy_m AS accuracyM, lv.object_name_snapshot AS objectNameSnapshot,
                   lv.address_snapshot AS addressSnapshot, lv.actor_user_id AS actorUserId,
                   lv.acted_at AS actedAt, lv.reason AS reason
              FROM sanitation_service_point sp
              JOIN sanitation_producer p ON p.tenant_id = sp.tenant_id AND p.project_id = sp.project_id
               AND p.id = sp.producer_id AND p.deleted = 0
              LEFT JOIN sanitation_service_point_location_version lv
                ON lv.tenant_id = sp.tenant_id AND lv.project_id = sp.project_id
               AND lv.producer_id = sp.producer_id AND lv.service_point_id = sp.id AND lv.deleted = 0
               AND lv.version = (SELECT MAX(m.version) FROM sanitation_service_point_location_version m
                                  WHERE m.tenant_id = sp.tenant_id AND m.project_id = sp.project_id
                                    AND m.producer_id = sp.producer_id AND m.service_point_id = sp.id AND m.deleted = 0)
             WHERE sp.tenant_id = #{tenant} AND sp.project_id = #{project} AND sp.deleted = 0
               <if test="archiveStatus != null">AND sp.status = #{archiveStatus}</if>
               <if test="namePattern != null">AND sp.point_name LIKE CONCAT('%', #{namePattern}, '%') ESCAPE '|'</if>
             ORDER BY sp.id ASC LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<LocationRow> page(@Param("tenant") long tenant, @Param("project") long project,
                           @Param("archiveStatus") Integer archiveStatus, @Param("namePattern") String namePattern,
                           @Param("limit") int limit, @Param("offset") long offset);

    @Select("""
            <script>
            SELECT COUNT(*) FROM sanitation_service_point sp
              JOIN sanitation_producer p ON p.tenant_id = sp.tenant_id AND p.project_id = sp.project_id
               AND p.id = sp.producer_id AND p.deleted = 0
             WHERE sp.tenant_id = #{tenant} AND sp.project_id = #{project} AND sp.deleted = 0
               <if test="archiveStatus != null">AND sp.status = #{archiveStatus}</if>
               <if test="namePattern != null">AND sp.point_name LIKE CONCAT('%', #{namePattern}, '%') ESCAPE '|'</if>
            </script>
            """)
    long count(@Param("tenant") long tenant, @Param("project") long project,
               @Param("archiveStatus") Integer archiveStatus, @Param("namePattern") String namePattern);

    @Select("""
            SELECT sp.project_id AS projectId, sp.producer_id AS producerId, sp.id AS servicePointId,
                   sp.point_name AS name, sp.address AS address, sp.status AS archiveStatus,
                   p.status AS parentStatus, lv.id AS versionId, lv.version AS version,
                   lv.position_status AS positionStatus, lv.longitude AS longitude, lv.latitude AS latitude,
                   lv.coordinate_system AS coordinateSystem, lv.source_kind AS sourceKind,
                   lv.source_provider AS sourceProvider, lv.source_reference AS sourceReference,
                   lv.accuracy_m AS accuracyM, lv.object_name_snapshot AS objectNameSnapshot,
                   lv.address_snapshot AS addressSnapshot, lv.actor_user_id AS actorUserId,
                   lv.acted_at AS actedAt, lv.reason AS reason
              FROM sanitation_service_point sp
              JOIN sanitation_producer p ON p.tenant_id = sp.tenant_id AND p.project_id = sp.project_id
               AND p.id = sp.producer_id AND p.deleted = 0
              LEFT JOIN sanitation_service_point_location_version lv
                ON lv.tenant_id = sp.tenant_id AND lv.project_id = sp.project_id
               AND lv.producer_id = sp.producer_id AND lv.service_point_id = sp.id AND lv.deleted = 0
               AND lv.version = (SELECT MAX(m.version) FROM sanitation_service_point_location_version m
                                  WHERE m.tenant_id = sp.tenant_id AND m.project_id = sp.project_id
                                    AND m.producer_id = sp.producer_id AND m.service_point_id = sp.id AND m.deleted = 0)
             WHERE sp.tenant_id = #{tenant} AND sp.project_id = #{project}
               AND sp.id = #{servicePointId} AND sp.producer_id = #{producerId} AND sp.deleted = 0
            """)
    LocationRow byId(@Param("tenant") long tenant, @Param("project") long project,
                     @Param("producerId") long producerId, @Param("servicePointId") long servicePointId);

    @Select("""
            <script>
            SELECT sp.project_id AS projectId, sp.producer_id AS producerId, sp.id AS servicePointId,
                   sp.point_name AS name, sp.address AS address, sp.status AS archiveStatus,
                   p.status AS parentStatus, lv.id AS versionId, lv.version AS version,
                   lv.position_status AS positionStatus, lv.longitude AS longitude, lv.latitude AS latitude,
                   lv.coordinate_system AS coordinateSystem, lv.source_kind AS sourceKind,
                   lv.source_provider AS sourceProvider, lv.source_reference AS sourceReference,
                   lv.accuracy_m AS accuracyM, lv.object_name_snapshot AS objectNameSnapshot,
                   lv.address_snapshot AS addressSnapshot, lv.actor_user_id AS actorUserId,
                   lv.acted_at AS actedAt, lv.reason AS reason
              FROM sanitation_service_point sp
              JOIN sanitation_producer p ON p.tenant_id = sp.tenant_id AND p.project_id = sp.project_id
               AND p.id = sp.producer_id AND p.deleted = 0
              LEFT JOIN sanitation_service_point_location_version lv
                ON lv.tenant_id = sp.tenant_id AND lv.project_id = sp.project_id
               AND lv.producer_id = sp.producer_id AND lv.service_point_id = sp.id AND lv.deleted = 0
               AND lv.version = (SELECT MAX(m.version) FROM sanitation_service_point_location_version m
                                  WHERE m.tenant_id = sp.tenant_id AND m.project_id = sp.project_id
                                    AND m.producer_id = sp.producer_id AND m.service_point_id = sp.id AND m.deleted = 0)
             WHERE sp.tenant_id = #{tenant} AND sp.project_id = #{project} AND sp.deleted = 0
               AND sp.id IN
               <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
             ORDER BY sp.id ASC
            </script>
            """)
    List<LocationRow> resolve(@Param("tenant") long tenant, @Param("project") long project,
                              @Param("ids") List<Long> ids);

    @Select("""
            SELECT id, project_id AS projectId, producer_id AS producerId, service_point_id AS servicePointId,
                   version, position_status AS positionStatus, longitude, latitude,
                   coordinate_system AS coordinateSystem, source_kind AS sourceKind,
                   source_provider AS sourceProvider, source_reference AS sourceReference,
                   accuracy_m AS accuracyM, object_name_snapshot AS objectNameSnapshot,
                   address_snapshot AS addressSnapshot, actor_user_id AS actorUserId, acted_at AS actedAt,
                   reason, request_id AS requestId, request_sha256 AS requestSha256, tenant_id AS tenantId
              FROM sanitation_service_point_location_version
             WHERE tenant_id = #{tenant} AND project_id = #{project} AND producer_id = #{producerId}
               AND service_point_id = #{servicePointId} AND deleted = 0
             ORDER BY version DESC LIMIT #{limit} OFFSET #{offset}
            """)
    List<ServicePointLocationVersionDO> history(@Param("tenant") long tenant, @Param("project") long project,
                                                @Param("producerId") long producerId,
                                                @Param("servicePointId") long servicePointId,
                                                @Param("limit") int limit, @Param("offset") long offset);

    @Select("""
            SELECT COUNT(*) FROM sanitation_service_point_location_version
             WHERE tenant_id = #{tenant} AND project_id = #{project} AND producer_id = #{producerId}
               AND service_point_id = #{servicePointId} AND deleted = 0
            """)
    long historyCount(@Param("tenant") long tenant, @Param("project") long project,
                      @Param("producerId") long producerId, @Param("servicePointId") long servicePointId);
}
