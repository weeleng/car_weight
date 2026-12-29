package cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehiclehistory;

import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory.VehicleHistoryDO;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface VehicleHistoryMapper extends BaseMapperX<VehicleHistoryDO> {

    default boolean existsActivePlate(long tenantId, String plateNumber, Long excludeVehicleId) {
        return selectCount(Wrappers.<VehicleHistoryDO>lambdaQuery()
                .eq(VehicleHistoryDO::getTenantId, tenantId)
                .isNull(VehicleHistoryDO::getValidTo)
                .ne(excludeVehicleId != null, VehicleHistoryDO::getVehicleId, excludeVehicleId)
                .apply("UPPER(TRIM(plate_number)) = UPPER(TRIM({0}))", plateNumber)) > 0;
    }
}
