package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionRouteDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CollectionRouteMapper extends BaseMapperX<CollectionRouteDO> {

    record SummaryRow(long id, long projectId, int currentVersion, long currentVersionId, int enabled,
                      String name, String wasteType, long pointCount, String remark) {}

    default CollectionRouteDO selectRoute(long tenant, long project, long id) {
        return selectOne(Wrappers.<CollectionRouteDO>lambdaQuery()
                .eq(CollectionRouteDO::getTenantId, tenant).eq(CollectionRouteDO::getProjectId, project)
                .eq(CollectionRouteDO::getId, id));
    }

    default CollectionRouteDO lockRoute(long tenant, long project, long id) {
        return selectOne(Wrappers.<CollectionRouteDO>lambdaQuery()
                .eq(CollectionRouteDO::getTenantId, tenant).eq(CollectionRouteDO::getProjectId, project)
                .eq(CollectionRouteDO::getId, id).last("FOR UPDATE"));
    }

    default int advance(long tenant, long project, long id, int expectedVersion, int nextVersion,
                        int enabled, long actor) {
        return update(null, Wrappers.<CollectionRouteDO>lambdaUpdate()
                .eq(CollectionRouteDO::getTenantId, tenant).eq(CollectionRouteDO::getProjectId, project)
                .eq(CollectionRouteDO::getId, id).eq(CollectionRouteDO::getCurrentVersion, expectedVersion)
                .set(CollectionRouteDO::getCurrentVersion, nextVersion)
                .set(CollectionRouteDO::getEnabled, enabled)
                .set(CollectionRouteDO::getUpdater, Long.toString(actor)));
    }

    @Select("""
            <script>
            SELECT r.id AS id, r.project_id AS projectId, r.current_version AS currentVersion,
                   v.id AS currentVersionId, r.enabled AS enabled, v.route_name AS name,
                   v.waste_type AS wasteType,
                   (SELECT COUNT(*) FROM sanitation_collection_route_point p
                     WHERE p.tenant_id=r.tenant_id AND p.project_id=r.project_id
                       AND p.route_id=r.id AND p.route_version_id=v.id AND p.deleted=0) AS pointCount,
                   v.remark AS remark
              FROM sanitation_collection_route r
              JOIN sanitation_collection_route_version v
                ON v.tenant_id=r.tenant_id AND v.project_id=r.project_id
               AND v.route_id=r.id AND v.version=r.current_version AND v.deleted=0
             WHERE r.tenant_id=#{tenant} AND r.project_id=#{project} AND r.deleted=0
               <if test="enabled != null">AND r.enabled=#{enabled}</if>
               <if test="name != null">AND LOCATE(#{name},v.route_name) &gt; 0</if>
             ORDER BY r.id DESC LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<SummaryRow> summaryPage(@Param("tenant") long tenant, @Param("project") long project,
                                 @Param("enabled") Integer enabled, @Param("name") String name,
                                 @Param("limit") int limit, @Param("offset") long offset);

    @Select("""
            <script>
            SELECT COUNT(*)
              FROM sanitation_collection_route r
              JOIN sanitation_collection_route_version v
                ON v.tenant_id=r.tenant_id AND v.project_id=r.project_id
               AND v.route_id=r.id AND v.version=r.current_version AND v.deleted=0
             WHERE r.tenant_id=#{tenant} AND r.project_id=#{project} AND r.deleted=0
               <if test="enabled != null">AND r.enabled=#{enabled}</if>
               <if test="name != null">AND LOCATE(#{name},v.route_name) &gt; 0</if>
            </script>
            """)
    long summaryCount(@Param("tenant") long tenant, @Param("project") long project,
                      @Param("enabled") Integer enabled, @Param("name") String name);
}
