package cn.iocoder.yudao.module.sanitation.gis.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.gis.dal.dataobject.VehicleLatestPositionDO;
import org.apache.ibatis.annotations.*;

@Mapper
public interface VehicleLatestPositionMapper extends BaseMapperX<VehicleLatestPositionDO> {
    @Insert("""
        INSERT INTO sanitation_vehicle_latest_position(tenant_id,project_id,vehicle_id,vehicle_history_id,source_kind,point_id)
        VALUES(#{tenantId},#{projectId},#{vehicleId},#{vehicleHistoryId},#{sourceKind},#{pointId})
        ON DUPLICATE KEY UPDATE id=id
        """)
    int createOrKeep(VehicleLatestPositionDO scope);

    @Select("""
        SELECT * FROM sanitation_vehicle_latest_position WHERE tenant_id=#{tenantId} AND project_id=#{projectId}
          AND vehicle_id=#{vehicleId} AND vehicle_history_id=#{vehicleHistoryId} AND source_kind=#{sourceKind}
          AND deleted=0 FOR UPDATE
        """)
    VehicleLatestPositionDO lock(VehicleLatestPositionDO scope);

    @Update("""
        UPDATE sanitation_vehicle_latest_position SET point_id=#{point}
         WHERE id=#{scope.id} AND tenant_id=#{scope.tenantId} AND project_id=#{scope.projectId}
           AND vehicle_id=#{scope.vehicleId} AND vehicle_history_id=#{scope.vehicleHistoryId}
           AND source_kind=#{scope.sourceKind} AND deleted=0
        """)
    int move(@Param("scope") VehicleLatestPositionDO scope,@Param("point") long point);
}
