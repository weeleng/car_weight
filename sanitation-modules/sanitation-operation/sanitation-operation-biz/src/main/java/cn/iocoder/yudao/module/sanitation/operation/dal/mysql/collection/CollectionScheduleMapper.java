package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionScheduleDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface CollectionScheduleMapper extends BaseMapperX<CollectionScheduleDO> {

    record SummaryRow(long id, long projectId, int currentVersion, long currentVersionId, int enabled,
                      String name, long routeId, long routeVersionId, String routeName, String wasteType,
                      long vehicleId, int weekMask, LocalDate validFrom, LocalDate validTo,
                      int startMinute, int endMinute, int endDayOffset, String remark) {}

    record PreviewCandidate(long scheduleId, long scheduleVersionId, String scheduleName,
                            long routeId, long routeVersionId, String routeName, String wasteType,
                            long vehicleId, int weekMask, LocalDate validFrom, LocalDate validTo,
                            int startMinute, int endMinute, int endDayOffset, String remark,
                            long pointCount) {}

    default CollectionScheduleDO selectSchedule(long tenant, long project, long id) {
        return selectOne(Wrappers.<CollectionScheduleDO>lambdaQuery()
                .eq(CollectionScheduleDO::getTenantId, tenant).eq(CollectionScheduleDO::getProjectId, project)
                .eq(CollectionScheduleDO::getId, id));
    }

    default CollectionScheduleDO lockSchedule(long tenant, long project, long id) {
        return selectOne(Wrappers.<CollectionScheduleDO>lambdaQuery()
                .eq(CollectionScheduleDO::getTenantId, tenant).eq(CollectionScheduleDO::getProjectId, project)
                .eq(CollectionScheduleDO::getId, id).last("FOR UPDATE"));
    }

    default int advance(long tenant, long project, long id, int expectedVersion, int nextVersion,
                        int enabled, long actor) {
        return update(null, Wrappers.<CollectionScheduleDO>lambdaUpdate()
                .eq(CollectionScheduleDO::getTenantId, tenant).eq(CollectionScheduleDO::getProjectId, project)
                .eq(CollectionScheduleDO::getId, id).eq(CollectionScheduleDO::getCurrentVersion, expectedVersion)
                .set(CollectionScheduleDO::getCurrentVersion, nextVersion)
                .set(CollectionScheduleDO::getEnabled, enabled)
                .set(CollectionScheduleDO::getUpdater, Long.toString(actor)));
    }

    @Select("""
            <script>
            SELECT s.id AS id, s.project_id AS projectId, s.current_version AS currentVersion,
                   v.id AS currentVersionId, s.enabled AS enabled, v.schedule_name AS name,
                   v.route_id AS routeId, v.route_version_id AS routeVersionId,
                   rv.route_name AS routeName, rv.waste_type AS wasteType,
                   v.vehicle_id AS vehicleId, v.week_mask AS weekMask,
                   v.valid_from AS validFrom, v.valid_to AS validTo,
                   v.start_minute AS startMinute, v.end_minute AS endMinute,
                   v.end_day_offset AS endDayOffset, v.remark AS remark
              FROM sanitation_collection_schedule s
              JOIN sanitation_collection_schedule_version v
                ON v.tenant_id=s.tenant_id AND v.project_id=s.project_id
               AND v.schedule_id=s.id AND v.version=s.current_version AND v.deleted=0
              JOIN sanitation_collection_route_version rv
                ON rv.tenant_id=v.tenant_id AND rv.project_id=v.project_id
               AND rv.route_id=v.route_id AND rv.id=v.route_version_id AND rv.deleted=0
             WHERE s.tenant_id=#{tenant} AND s.project_id=#{project} AND s.deleted=0
               <if test="enabled != null">AND s.enabled=#{enabled}</if>
               <if test="name != null">AND LOCATE(#{name},v.schedule_name) &gt; 0</if>
             ORDER BY s.id DESC LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<SummaryRow> summaryPage(@Param("tenant") long tenant, @Param("project") long project,
                                 @Param("enabled") Integer enabled, @Param("name") String name,
                                 @Param("limit") int limit, @Param("offset") long offset);

    @Select("""
            <script>
            SELECT COUNT(*)
              FROM sanitation_collection_schedule s
              JOIN sanitation_collection_schedule_version v
                ON v.tenant_id=s.tenant_id AND v.project_id=s.project_id
               AND v.schedule_id=s.id AND v.version=s.current_version AND v.deleted=0
             WHERE s.tenant_id=#{tenant} AND s.project_id=#{project} AND s.deleted=0
               <if test="enabled != null">AND s.enabled=#{enabled}</if>
               <if test="name != null">AND LOCATE(#{name},v.schedule_name) &gt; 0</if>
            </script>
            """)
    long summaryCount(@Param("tenant") long tenant, @Param("project") long project,
                      @Param("enabled") Integer enabled, @Param("name") String name);

    @Select("""
            <script>
            SELECT s.id AS scheduleId, v.id AS scheduleVersionId, v.schedule_name AS scheduleName,
                   v.route_id AS routeId, v.route_version_id AS routeVersionId,
                   rv.route_name AS routeName, rv.waste_type AS wasteType,
                   v.vehicle_id AS vehicleId, v.week_mask AS weekMask,
                   v.valid_from AS validFrom, v.valid_to AS validTo,
                   v.start_minute AS startMinute, v.end_minute AS endMinute,
                   v.end_day_offset AS endDayOffset, v.remark AS remark,
                   (SELECT COUNT(*) FROM sanitation_collection_route_point p
                     WHERE p.tenant_id=v.tenant_id AND p.project_id=v.project_id
                       AND p.route_id=v.route_id AND p.route_version_id=v.route_version_id
                       AND p.deleted=0) AS pointCount
              FROM sanitation_collection_schedule s
              JOIN sanitation_collection_schedule_version v
                ON v.tenant_id=s.tenant_id AND v.project_id=s.project_id
               AND v.schedule_id=s.id AND v.version=s.current_version AND v.deleted=0
              JOIN sanitation_collection_route_version rv
                ON rv.tenant_id=v.tenant_id AND rv.project_id=v.project_id
               AND rv.route_id=v.route_id AND rv.id=v.route_version_id AND rv.deleted=0
             WHERE s.tenant_id=#{tenant} AND s.project_id=#{project}
               AND s.deleted=0 AND s.enabled=1 AND v.enabled=1
               AND v.valid_from &lt;= #{workDate}
               AND (v.valid_to IS NULL OR v.valid_to &gt;= #{workDate})
               AND (v.week_mask &amp; #{dayBit}) &gt; 0
             ORDER BY s.id ASC LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<PreviewCandidate> previewCandidates(@Param("tenant") long tenant, @Param("project") long project,
                                             @Param("workDate") LocalDate workDate, @Param("dayBit") int dayBit,
                                             @Param("limit") int limit, @Param("offset") long offset);

    @Select("""
            <script>
            SELECT COUNT(*)
              FROM sanitation_collection_schedule s
              JOIN sanitation_collection_schedule_version v
                ON v.tenant_id=s.tenant_id AND v.project_id=s.project_id
               AND v.schedule_id=s.id AND v.version=s.current_version AND v.deleted=0
             WHERE s.tenant_id=#{tenant} AND s.project_id=#{project}
               AND s.deleted=0 AND s.enabled=1 AND v.enabled=1
               AND v.valid_from &lt;= #{workDate}
               AND (v.valid_to IS NULL OR v.valid_to &gt;= #{workDate})
               AND (v.week_mask &amp; #{dayBit}) &gt; 0
            </script>
            """)
    long previewCandidateCount(@Param("tenant") long tenant, @Param("project") long project,
                               @Param("workDate") LocalDate workDate, @Param("dayBit") int dayBit);
}
