package cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehiclehistory;

import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory.VehicleHistoryDO;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

@Mapper
public interface VehicleHistoryMapper extends BaseMapperX<VehicleHistoryDO> {

    @Select("""
            <script>
            SELECT ranked.id, ranked.vehicle_id AS vehicleId, ranked.plate_number AS plateNumber,
                   ranked.project_id AS projectId, ranked.valid_from AS validFrom
            FROM (
                SELECT h.id, h.vehicle_id, h.plate_number, h.project_id, h.valid_from,
                       ROW_NUMBER() OVER (
                           PARTITION BY h.vehicle_id
                           ORDER BY h.valid_from DESC, h.id DESC
                       ) AS row_num
                FROM sanitation_vehicle_history h
                WHERE h.tenant_id = #{tenantId}
                  AND h.deleted = 0
                  AND h.project_id IN
                  <foreach collection="projectIds" item="projectId" open="(" separator="," close=")">
                      #{projectId}
                  </foreach>
                  AND UPPER(TRIM(h.plate_number)) LIKE CONCAT('%', UPPER(TRIM(#{keyword})), '%')
            ) ranked
            WHERE ranked.row_num = 1
            ORDER BY ranked.valid_from DESC, ranked.vehicle_id ASC, ranked.project_id ASC
            LIMIT #{limit}
            </script>
            """)
    List<VehicleHistoryDO> searchDistinctHistory(@Param("tenantId") long tenantId,
                                                  @Param("projectIds") Collection<Long> projectIds,
                                                  @Param("keyword") String keyword,
                                                  @Param("limit") int limit);

    default boolean existsActivePlate(long tenantId, String plateNumber, Long excludeVehicleId) {
        return selectCount(Wrappers.<VehicleHistoryDO>lambdaQuery()
                .eq(VehicleHistoryDO::getTenantId, tenantId)
                .isNull(VehicleHistoryDO::getValidTo)
                .ne(excludeVehicleId != null, VehicleHistoryDO::getVehicleId, excludeVehicleId)
                .apply("UPPER(TRIM(plate_number)) = UPPER(TRIM({0}))", plateNumber)) > 0;
    }
}
