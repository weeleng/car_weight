package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionGenerationDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CollectionGenerationMapper extends BaseMapperX<CollectionGenerationDO> {

    record PageRow(long id, long projectId, long scheduleId, long scheduleVersionId, String scheduleName,
                   long routeId, long routeVersionId, String routeName, LocalDate workDate,
                   long planId, long taskId, String requestId, long actorId, LocalDateTime generatedAt) {}

    default CollectionGenerationDO selectByDay(long tenant, long project, long scheduleId, LocalDate workDate) {
        return selectOne(Wrappers.<CollectionGenerationDO>lambdaQuery()
                .eq(CollectionGenerationDO::getTenantId, tenant)
                .eq(CollectionGenerationDO::getProjectId, project)
                .eq(CollectionGenerationDO::getScheduleId, scheduleId)
                .eq(CollectionGenerationDO::getWorkDate, workDate));
    }

    default CollectionGenerationDO selectByTask(long tenant, long project, long taskId) {
        return selectOne(Wrappers.<CollectionGenerationDO>lambdaQuery()
                .eq(CollectionGenerationDO::getTenantId, tenant)
                .eq(CollectionGenerationDO::getProjectId, project)
                .eq(CollectionGenerationDO::getTaskId, taskId));
    }

    @Select("""
            <script>
            SELECT g.id AS id, g.project_id AS projectId, g.schedule_id AS scheduleId,
                   g.schedule_version_id AS scheduleVersionId, sv.schedule_name AS scheduleName,
                   g.route_id AS routeId, g.route_version_id AS routeVersionId, rv.route_name AS routeName,
                   g.work_date AS workDate, g.plan_id AS planId, g.task_id AS taskId,
                   g.request_id AS requestId, g.actor_user_id AS actorId, g.generated_at AS generatedAt
              FROM sanitation_collection_generation g
              JOIN sanitation_collection_schedule_version sv
                ON sv.tenant_id=g.tenant_id AND sv.project_id=g.project_id
               AND sv.schedule_id=g.schedule_id AND sv.id=g.schedule_version_id AND sv.deleted=0
              JOIN sanitation_collection_route_version rv
                ON rv.tenant_id=g.tenant_id AND rv.project_id=g.project_id
               AND rv.route_id=g.route_id AND rv.id=g.route_version_id AND rv.deleted=0
             WHERE g.tenant_id=#{tenant} AND g.project_id=#{project} AND g.deleted=0
               <if test="workDate != null">AND g.work_date=#{workDate}</if>
               <if test="scheduleId != null">AND g.schedule_id=#{scheduleId}</if>
               <if test="planId != null">AND g.plan_id=#{planId}</if>
               <if test="taskId != null">AND g.task_id=#{taskId}</if>
               <if test="requestId != null">AND g.request_id=#{requestId}</if>
             ORDER BY g.id DESC LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<PageRow> pageRows(@Param("tenant") long tenant, @Param("project") long project,
                           @Param("workDate") LocalDate workDate, @Param("scheduleId") Long scheduleId,
                           @Param("planId") Long planId, @Param("taskId") Long taskId,
                           @Param("requestId") String requestId, @Param("limit") int limit,
                           @Param("offset") long offset);

    @Select("""
            <script>
            SELECT COUNT(*)
              FROM sanitation_collection_generation g
              JOIN sanitation_collection_schedule_version sv
                ON sv.tenant_id=g.tenant_id AND sv.project_id=g.project_id
               AND sv.schedule_id=g.schedule_id AND sv.id=g.schedule_version_id AND sv.deleted=0
              JOIN sanitation_collection_route_version rv
                ON rv.tenant_id=g.tenant_id AND rv.project_id=g.project_id
               AND rv.route_id=g.route_id AND rv.id=g.route_version_id AND rv.deleted=0
             WHERE g.tenant_id=#{tenant} AND g.project_id=#{project} AND g.deleted=0
               <if test="workDate != null">AND g.work_date=#{workDate}</if>
               <if test="scheduleId != null">AND g.schedule_id=#{scheduleId}</if>
               <if test="planId != null">AND g.plan_id=#{planId}</if>
               <if test="taskId != null">AND g.task_id=#{taskId}</if>
               <if test="requestId != null">AND g.request_id=#{requestId}</if>
            </script>
            """)
    long pageCount(@Param("tenant") long tenant, @Param("project") long project,
                   @Param("workDate") LocalDate workDate, @Param("scheduleId") Long scheduleId,
                   @Param("planId") Long planId, @Param("taskId") Long taskId,
                   @Param("requestId") String requestId);

    @Select("""
            SELECT g.id AS id, g.project_id AS projectId, g.schedule_id AS scheduleId,
                   g.schedule_version_id AS scheduleVersionId, sv.schedule_name AS scheduleName,
                   g.route_id AS routeId, g.route_version_id AS routeVersionId, rv.route_name AS routeName,
                   g.work_date AS workDate, g.plan_id AS planId, g.task_id AS taskId,
                   g.request_id AS requestId, g.actor_user_id AS actorId, g.generated_at AS generatedAt
              FROM sanitation_collection_generation g
              JOIN sanitation_collection_schedule_version sv
                ON sv.tenant_id=g.tenant_id AND sv.project_id=g.project_id
               AND sv.schedule_id=g.schedule_id AND sv.id=g.schedule_version_id AND sv.deleted=0
              JOIN sanitation_collection_route_version rv
                ON rv.tenant_id=g.tenant_id AND rv.project_id=g.project_id
               AND rv.route_id=g.route_id AND rv.id=g.route_version_id AND rv.deleted=0
             WHERE g.tenant_id=#{tenant} AND g.project_id=#{project}
               AND g.id=#{id} AND g.deleted=0
            """)
    PageRow rowById(@Param("tenant") long tenant, @Param("project") long project, @Param("id") long id);
}
