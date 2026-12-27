package cn.iocoder.yudao.module.sanitation.base.dal.mysql.location;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.location.ProducerLocationVersionDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ProducerLocationVersionMapper extends BaseMapperX<ProducerLocationVersionDO> {
    @Select("SELECT 1")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Integer flushAuthorizationCache();

    record LocationRow(Long projectId, Long producerId, String name, String address, Integer archiveStatus,
                       Long versionId, Integer version, Integer positionStatus, BigDecimal longitude,
                       BigDecimal latitude, Integer coordinateSystem, Integer sourceKind, String sourceProvider,
                       String sourceReference, BigDecimal accuracyM, String objectNameSnapshot,
                       String addressSnapshot, Long actorUserId, LocalDateTime actedAt, String reason) {}

    default ProducerLocationVersionDO latest(long tenant, long project, long producerId) {
        return selectOne(Wrappers.<ProducerLocationVersionDO>lambdaQuery()
                .eq(ProducerLocationVersionDO::getTenantId, tenant)
                .eq(ProducerLocationVersionDO::getProjectId, project)
                .eq(ProducerLocationVersionDO::getProducerId, producerId)
                .orderByDesc(ProducerLocationVersionDO::getVersion)
                .last("LIMIT 1"));
    }

    default ProducerLocationVersionDO selectByRequest(long tenant, long project, String requestId) {
        return selectOne(Wrappers.<ProducerLocationVersionDO>lambdaQuery()
                .eq(ProducerLocationVersionDO::getTenantId, tenant)
                .eq(ProducerLocationVersionDO::getProjectId, project)
                .eq(ProducerLocationVersionDO::getRequestId, requestId)
                .last("LIMIT 1"));
    }

    @Select("""
            <script>
            SELECT p.project_id AS projectId, p.id AS producerId, p.producer_name AS name, p.address AS address,
                   p.status AS archiveStatus, lv.id AS versionId, lv.version AS version,
                   lv.position_status AS positionStatus, lv.longitude AS longitude, lv.latitude AS latitude,
                   lv.coordinate_system AS coordinateSystem, lv.source_kind AS sourceKind,
                   lv.source_provider AS sourceProvider, lv.source_reference AS sourceReference,
                   lv.accuracy_m AS accuracyM, lv.object_name_snapshot AS objectNameSnapshot,
                   lv.address_snapshot AS addressSnapshot, lv.actor_user_id AS actorUserId,
                   lv.acted_at AS actedAt, lv.reason AS reason
              FROM sanitation_producer p
              LEFT JOIN sanitation_producer_location_version lv
                ON lv.tenant_id = p.tenant_id AND lv.project_id = p.project_id
               AND lv.producer_id = p.id AND lv.deleted = 0
               AND lv.version = (SELECT MAX(m.version) FROM sanitation_producer_location_version m
                                  WHERE m.tenant_id = p.tenant_id AND m.project_id = p.project_id
                                    AND m.producer_id = p.id AND m.deleted = 0)
             WHERE p.tenant_id = #{tenant} AND p.project_id = #{project} AND p.deleted = 0
               <if test="archiveStatus != null">AND p.status = #{archiveStatus}</if>
               <if test="namePattern != null">AND p.producer_name LIKE CONCAT('%', #{namePattern}, '%') ESCAPE '|'</if>
             ORDER BY p.id ASC LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<LocationRow> page(@Param("tenant") long tenant, @Param("project") long project,
                           @Param("archiveStatus") Integer archiveStatus, @Param("namePattern") String namePattern,
                           @Param("limit") int limit, @Param("offset") long offset);

    @Select("""
            <script>
            SELECT COUNT(*) FROM sanitation_producer p
             WHERE p.tenant_id = #{tenant} AND p.project_id = #{project} AND p.deleted = 0
               <if test="archiveStatus != null">AND p.status = #{archiveStatus}</if>
               <if test="namePattern != null">AND p.producer_name LIKE CONCAT('%', #{namePattern}, '%') ESCAPE '|'</if>
            </script>
            """)
    long count(@Param("tenant") long tenant, @Param("project") long project,
               @Param("archiveStatus") Integer archiveStatus, @Param("namePattern") String namePattern);

    @Select("""
            SELECT p.project_id AS projectId, p.id AS producerId, p.producer_name AS name, p.address AS address,
                   p.status AS archiveStatus, lv.id AS versionId, lv.version AS version,
                   lv.position_status AS positionStatus, lv.longitude AS longitude, lv.latitude AS latitude,
                   lv.coordinate_system AS coordinateSystem, lv.source_kind AS sourceKind,
                   lv.source_provider AS sourceProvider, lv.source_reference AS sourceReference,
                   lv.accuracy_m AS accuracyM, lv.object_name_snapshot AS objectNameSnapshot,
                   lv.address_snapshot AS addressSnapshot, lv.actor_user_id AS actorUserId,
                   lv.acted_at AS actedAt, lv.reason AS reason
              FROM sanitation_producer p
              LEFT JOIN sanitation_producer_location_version lv
                ON lv.tenant_id = p.tenant_id AND lv.project_id = p.project_id
               AND lv.producer_id = p.id AND lv.deleted = 0
               AND lv.version = (SELECT MAX(m.version) FROM sanitation_producer_location_version m
                                  WHERE m.tenant_id = p.tenant_id AND m.project_id = p.project_id
                                    AND m.producer_id = p.id AND m.deleted = 0)
             WHERE p.tenant_id = #{tenant} AND p.project_id = #{project}
               AND p.id = #{producerId} AND p.deleted = 0
            """)
    LocationRow byId(@Param("tenant") long tenant, @Param("project") long project,
                     @Param("producerId") long producerId);

    @Select("""
            <script>
            SELECT p.project_id AS projectId, p.id AS producerId, p.producer_name AS name, p.address AS address,
                   p.status AS archiveStatus, lv.id AS versionId, lv.version AS version,
                   lv.position_status AS positionStatus, lv.longitude AS longitude, lv.latitude AS latitude,
                   lv.coordinate_system AS coordinateSystem, lv.source_kind AS sourceKind,
                   lv.source_provider AS sourceProvider, lv.source_reference AS sourceReference,
                   lv.accuracy_m AS accuracyM, lv.object_name_snapshot AS objectNameSnapshot,
                   lv.address_snapshot AS addressSnapshot, lv.actor_user_id AS actorUserId,
                   lv.acted_at AS actedAt, lv.reason AS reason
              FROM sanitation_producer p
              LEFT JOIN sanitation_producer_location_version lv
                ON lv.tenant_id = p.tenant_id AND lv.project_id = p.project_id
               AND lv.producer_id = p.id AND lv.deleted = 0
               AND lv.version = (SELECT MAX(m.version) FROM sanitation_producer_location_version m
                                  WHERE m.tenant_id = p.tenant_id AND m.project_id = p.project_id
                                    AND m.producer_id = p.id AND m.deleted = 0)
             WHERE p.tenant_id = #{tenant} AND p.project_id = #{project} AND p.deleted = 0
               AND p.id IN
               <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
             ORDER BY p.id ASC
            </script>
            """)
    List<LocationRow> resolve(@Param("tenant") long tenant, @Param("project") long project,
                              @Param("ids") List<Long> ids);

    @Select("""
            SELECT id, project_id AS projectId, producer_id AS producerId, version,
                   position_status AS positionStatus, longitude, latitude, coordinate_system AS coordinateSystem,
                   source_kind AS sourceKind, source_provider AS sourceProvider, source_reference AS sourceReference,
                   accuracy_m AS accuracyM, object_name_snapshot AS objectNameSnapshot,
                   address_snapshot AS addressSnapshot, actor_user_id AS actorUserId, acted_at AS actedAt,
                   reason, request_id AS requestId, request_sha256 AS requestSha256, tenant_id AS tenantId
              FROM sanitation_producer_location_version
             WHERE tenant_id = #{tenant} AND project_id = #{project} AND producer_id = #{producerId}
               AND deleted = 0
             ORDER BY version DESC LIMIT #{limit} OFFSET #{offset}
            """)
    List<ProducerLocationVersionDO> history(@Param("tenant") long tenant, @Param("project") long project,
                                            @Param("producerId") long producerId, @Param("limit") int limit,
                                            @Param("offset") long offset);

    @Select("""
            SELECT COUNT(*) FROM sanitation_producer_location_version
             WHERE tenant_id = #{tenant} AND project_id = #{project} AND producer_id = #{producerId}
               AND deleted = 0
            """)
    long historyCount(@Param("tenant") long tenant, @Param("project") long project,
                      @Param("producerId") long producerId);
}
