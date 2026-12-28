package cn.iocoder.yudao.module.sanitation.gis.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.GeofenceVersionDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface GeofenceVersionMapper extends BaseMapperX<GeofenceVersionDO> {
    String AREA_PAGE = """
            <script>
            SELECT g.project_id AS projectId, g.id AS geofenceId, g.geofence_code AS geofenceCode,
                   g.area_type AS areaType, v.id AS versionId, v.version AS version,
                   v.area_name AS areaName, v.area_status AS areaStatus, v.action_type AS actionType,
                   v.coordinate_system AS coordinateSystem, v.vertex_count AS vertexCount,
                   v.polygon_json AS polygonJson, v.source_provider AS sourceProvider,
                   v.source_reference AS sourceReference, v.reason AS reason,
                   v.actor_user_id AS actorUserId, v.effective_from AS effectiveFrom,
                   (SELECT n.effective_from FROM sanitation_geofence_version n
                     WHERE n.tenant_id = v.tenant_id AND n.project_id = v.project_id
                       AND n.geofence_id = v.geofence_id AND n.version = v.version + 1
                       AND n.deleted = 0 LIMIT 1) AS effectiveTo
              FROM sanitation_geofence g
              JOIN (SELECT geofence_id, MAX(version) AS max_version
                      FROM sanitation_geofence_version
                     WHERE tenant_id = #{tenant} AND project_id = #{project} AND deleted = 0
                     GROUP BY geofence_id) latest
                ON latest.geofence_id = g.id
              JOIN sanitation_geofence_version v
                ON v.tenant_id = g.tenant_id AND v.project_id = g.project_id
               AND v.geofence_id = g.id AND v.version = latest.max_version AND v.deleted = 0
             WHERE g.tenant_id = #{tenant} AND g.project_id = #{project} AND g.deleted = 0
               <if test="areaType != null">AND g.area_type = #{areaType}</if>
               <if test="areaStatus != null">AND v.area_status = #{areaStatus}</if>
               <if test="namePattern != null">AND v.area_name LIKE CONCAT('%', #{namePattern}, '%') ESCAPE '|'</if>
             ORDER BY g.id ASC LIMIT #{limit} OFFSET #{offset}
            </script>
            """;

    String AREA_COUNT = """
            <script>
            SELECT COUNT(*)
              FROM sanitation_geofence g
              JOIN (SELECT geofence_id, MAX(version) AS max_version
                      FROM sanitation_geofence_version
                     WHERE tenant_id = #{tenant} AND project_id = #{project} AND deleted = 0
                     GROUP BY geofence_id) latest
                ON latest.geofence_id = g.id
              JOIN sanitation_geofence_version v
                ON v.tenant_id = g.tenant_id AND v.project_id = g.project_id
               AND v.geofence_id = g.id AND v.version = latest.max_version AND v.deleted = 0
             WHERE g.tenant_id = #{tenant} AND g.project_id = #{project} AND g.deleted = 0
               <if test="areaType != null">AND g.area_type = #{areaType}</if>
               <if test="areaStatus != null">AND v.area_status = #{areaStatus}</if>
               <if test="namePattern != null">AND v.area_name LIKE CONCAT('%', #{namePattern}, '%') ESCAPE '|'</if>
            </script>
            """;

    record VersionRow(Long versionId, Integer version, String areaName, Integer areaStatus,
                       Integer actionType, Integer coordinateSystem, Integer vertexCount,
                       String polygonJson, String sourceProvider, String sourceReference, String reason,
                       Long actorUserId, LocalDateTime effectiveFrom, LocalDateTime effectiveTo) {}

    record AreaRow(Long projectId, Long geofenceId, String geofenceCode, Integer areaType,
                   Long versionId, Integer version, String areaName, Integer areaStatus,
                   Integer actionType, Integer coordinateSystem, Integer vertexCount,
                   String polygonJson, String sourceProvider, String sourceReference, String reason,
                   Long actorUserId, LocalDateTime effectiveFrom, LocalDateTime effectiveTo) {
        public VersionRow latestVersion() {
            return new VersionRow(versionId, version, areaName, areaStatus, actionType, coordinateSystem,
                    vertexCount, polygonJson, sourceProvider, sourceReference, reason, actorUserId,
                    effectiveFrom, effectiveTo);
        }
    }

    @Select(AREA_PAGE)
    List<AreaRow> pageAreas(@Param("tenant") long tenant, @Param("project") long project,
                            @Param("areaType") Integer areaType, @Param("areaStatus") Integer areaStatus,
                            @Param("namePattern") String namePattern, @Param("limit") int limit,
                            @Param("offset") long offset);

    @Select(AREA_COUNT)
    long countAreas(@Param("tenant") long tenant, @Param("project") long project,
                    @Param("areaType") Integer areaType, @Param("areaStatus") Integer areaStatus,
                    @Param("namePattern") String namePattern);

    @Select("""
            SELECT g.project_id AS projectId, g.id AS geofenceId, g.geofence_code AS geofenceCode,
                   g.area_type AS areaType, v.id AS versionId, v.version AS version,
                   v.area_name AS areaName, v.area_status AS areaStatus, v.action_type AS actionType,
                   v.coordinate_system AS coordinateSystem, v.vertex_count AS vertexCount,
                   v.polygon_json AS polygonJson, v.source_provider AS sourceProvider,
                   v.source_reference AS sourceReference, v.reason AS reason,
                   v.actor_user_id AS actorUserId, v.effective_from AS effectiveFrom,
                   (SELECT n.effective_from FROM sanitation_geofence_version n
                     WHERE n.tenant_id = v.tenant_id AND n.project_id = v.project_id
                       AND n.geofence_id = v.geofence_id AND n.version = v.version + 1
                       AND n.deleted = 0 LIMIT 1) AS effectiveTo
              FROM sanitation_geofence g
              JOIN sanitation_geofence_version v
                ON v.tenant_id = g.tenant_id AND v.project_id = g.project_id
               AND v.geofence_id = g.id AND v.deleted = 0
               AND v.version = (SELECT MAX(m.version) FROM sanitation_geofence_version m
                                  WHERE m.tenant_id = v.tenant_id AND m.project_id = v.project_id
                                    AND m.geofence_id = v.geofence_id AND m.deleted = 0)
             WHERE g.tenant_id = #{tenant} AND g.project_id = #{project}
               AND g.id = #{geofenceId} AND g.deleted = 0 LIMIT 1
            """)
    AreaRow getArea(@Param("tenant") long tenant, @Param("project") long project,
                    @Param("geofenceId") long geofenceId);

    @Select("""
            SELECT id, project_id AS projectId, geofence_id AS geofenceId, version,
                   area_name AS areaName, area_status AS areaStatus, action_type AS actionType,
                   coordinate_system AS coordinateSystem, vertex_count AS vertexCount,
                   polygon_json AS polygonJson, source_provider AS sourceProvider,
                   source_reference AS sourceReference, reason, effective_from AS effectiveFrom,
                   actor_user_id AS actorUserId, request_id AS requestId,
                   request_sha256 AS requestSha256, tenant_id AS tenantId
              FROM sanitation_geofence_version
             WHERE tenant_id = #{tenant} AND project_id = #{project}
               AND geofence_id = #{geofenceId} AND deleted = 0
             ORDER BY version DESC LIMIT 1
            """)
    GeofenceVersionDO latest(@Param("tenant") long tenant, @Param("project") long project,
                             @Param("geofenceId") long geofenceId);

    @Select("""
            SELECT id, project_id AS projectId, geofence_id AS geofenceId, version,
                   area_name AS areaName, area_status AS areaStatus, action_type AS actionType,
                   coordinate_system AS coordinateSystem, vertex_count AS vertexCount,
                   polygon_json AS polygonJson, source_provider AS sourceProvider,
                   source_reference AS sourceReference, reason, effective_from AS effectiveFrom,
                   actor_user_id AS actorUserId, request_id AS requestId,
                   request_sha256 AS requestSha256, tenant_id AS tenantId
              FROM sanitation_geofence_version
             WHERE tenant_id = #{tenant} AND project_id = #{project}
               AND request_id = #{requestId} AND deleted = 0 LIMIT 1
            """)
    GeofenceVersionDO selectByRequest(@Param("tenant") long tenant, @Param("project") long project,
                                      @Param("requestId") String requestId);

    @Select("""
            SELECT v.id AS versionId, v.version, v.area_name AS areaName, v.area_status AS areaStatus,
                   v.action_type AS actionType, v.coordinate_system AS coordinateSystem,
                   v.vertex_count AS vertexCount, v.polygon_json AS polygonJson,
                   v.source_provider AS sourceProvider, v.source_reference AS sourceReference,
                   v.reason, v.actor_user_id AS actorUserId, v.effective_from AS effectiveFrom,
                   (SELECT n.effective_from FROM sanitation_geofence_version n
                     WHERE n.tenant_id = v.tenant_id AND n.project_id = v.project_id
                       AND n.geofence_id = v.geofence_id AND n.version = v.version + 1
                       AND n.deleted = 0 LIMIT 1) AS effectiveTo
              FROM sanitation_geofence_version v
             WHERE v.tenant_id = #{tenant} AND v.project_id = #{project}
               AND v.geofence_id = #{geofenceId} AND v.version = #{version} AND v.deleted = 0
            """)
    VersionRow getVersion(@Param("tenant") long tenant, @Param("project") long project,
                          @Param("geofenceId") long geofenceId, @Param("version") int version);

    @Select("""
            SELECT v.id AS versionId, v.version, v.area_name AS areaName, v.area_status AS areaStatus,
                   v.action_type AS actionType, v.coordinate_system AS coordinateSystem,
                   v.vertex_count AS vertexCount, v.polygon_json AS polygonJson,
                   v.source_provider AS sourceProvider, v.source_reference AS sourceReference,
                   v.reason, v.actor_user_id AS actorUserId, v.effective_from AS effectiveFrom,
                   n.effective_from AS effectiveTo
              FROM sanitation_geofence_version v
              LEFT JOIN sanitation_geofence_version n
                ON n.tenant_id = v.tenant_id AND n.project_id = v.project_id
               AND n.geofence_id = v.geofence_id AND n.version = v.version + 1 AND n.deleted = 0
             WHERE v.tenant_id = #{tenant} AND v.project_id = #{project}
               AND v.geofence_id = #{geofenceId} AND v.deleted = 0
               AND v.effective_from < #{to}
               AND (n.effective_from IS NULL OR n.effective_from > #{from})
             ORDER BY v.effective_from, v.version LIMIT #{limit}
            """)
    List<VersionRow> windowVersions(@Param("tenant") long tenant, @Param("project") long project,
                                    @Param("geofenceId") long geofenceId,
                                    @Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                    @Param("limit") int limit);

    @Select("""
            SELECT v.id AS versionId, v.version, v.area_name AS areaName, v.area_status AS areaStatus,
                   v.action_type AS actionType, v.coordinate_system AS coordinateSystem,
                   v.vertex_count AS vertexCount, v.polygon_json AS polygonJson,
                   v.source_provider AS sourceProvider, v.source_reference AS sourceReference,
                   v.reason, v.actor_user_id AS actorUserId, v.effective_from AS effectiveFrom,
                   (SELECT n.effective_from FROM sanitation_geofence_version n
                     WHERE n.tenant_id = v.tenant_id AND n.project_id = v.project_id
                       AND n.geofence_id = v.geofence_id AND n.version = v.version + 1
                       AND n.deleted = 0 LIMIT 1) AS effectiveTo
              FROM sanitation_geofence_version v
             WHERE v.tenant_id = #{tenant} AND v.project_id = #{project}
               AND v.geofence_id = #{geofenceId} AND v.deleted = 0
             ORDER BY v.version DESC LIMIT #{limit} OFFSET #{offset}
            """)
    List<VersionRow> history(@Param("tenant") long tenant, @Param("project") long project,
                             @Param("geofenceId") long geofenceId, @Param("limit") int limit,
                             @Param("offset") long offset);

    @Select("""
            SELECT COUNT(*) FROM sanitation_geofence_version
             WHERE tenant_id = #{tenant} AND project_id = #{project}
               AND geofence_id = #{geofenceId} AND deleted = 0
            """)
    long historyCount(@Param("tenant") long tenant, @Param("project") long project,
                      @Param("geofenceId") long geofenceId);

    @Select("""
            <script>
            SELECT COUNT(*)
              FROM sanitation_geofence g
              LEFT JOIN (SELECT geofence_id, MIN(version) AS min_version,
                                MAX(version) AS max_version, COUNT(*) AS version_count
                           FROM sanitation_geofence_version
                          WHERE tenant_id = #{tenant} AND project_id = #{project} AND deleted = 0
                          GROUP BY geofence_id) s ON s.geofence_id = g.id
             WHERE g.tenant_id = #{tenant} AND g.project_id = #{project} AND g.deleted = 0
               AND g.id IN
               <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
               AND (s.max_version IS NULL OR s.min_version &lt;&gt; 1 OR s.version_count &lt;&gt; s.max_version
                    OR EXISTS (SELECT 1 FROM sanitation_geofence_version a
                                 JOIN sanitation_geofence_version b
                                   ON b.tenant_id = a.tenant_id AND b.project_id = a.project_id
                                  AND b.geofence_id = a.geofence_id AND b.version = a.version + 1
                                  AND b.deleted = 0
                                WHERE a.tenant_id = g.tenant_id AND a.project_id = g.project_id
                                  AND a.geofence_id = g.id AND a.deleted = 0
                                  AND b.effective_from &lt;= a.effective_from))
            </script>
            """)
    long countInvalidSequences(@Param("tenant") long tenant, @Param("project") long project,
                               @Param("ids") List<Long> ids);
}
