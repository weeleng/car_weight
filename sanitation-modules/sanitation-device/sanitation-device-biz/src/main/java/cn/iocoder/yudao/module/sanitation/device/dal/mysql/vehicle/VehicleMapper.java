package cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehicle;

import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehicle.VehicleDO;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface VehicleMapper extends BaseMapperX<VehicleDO> {

    @org.apache.ibatis.annotations.Select("SELECT UTC_TIMESTAMP(3)")
    java.time.LocalDateTime databaseTime();

    default VehicleDO lock(long vehicle, long tenant) {
        return selectOne(com.baomidou.mybatisplus.core.toolkit.Wrappers.<VehicleDO>lambdaQuery()
                .eq(VehicleDO::getTenantId, tenant).eq(VehicleDO::getId, vehicle).last("FOR UPDATE"));
    }
}
