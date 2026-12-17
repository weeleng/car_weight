package cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal;

import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.terminal.SourceGrantDO;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SourceGrantMapper extends BaseMapperX<SourceGrantDO> {
    default List<SourceGrantDO> findActive(long terminal, byte[] issuer, byte[] device, LocalDateTime now,
                                          boolean lock) {
        var query = Wrappers.<SourceGrantDO>lambdaQuery()
                .eq(SourceGrantDO::getTerminalId, terminal)
                .eq(SourceGrantDO::getIssuer, issuer)
                .eq(SourceGrantDO::getDeviceUid, device)
                .eq(SourceGrantDO::getEnabled, true)
                .gt(SourceGrantDO::getExpiresAt, now)
                .orderByAsc(SourceGrantDO::getId);
        return selectList(query.last(lock ? "LIMIT 2 FOR UPDATE" : "LIMIT 2"));
    }

    default boolean hasResource(long terminal, long project, long vehicle, LocalDateTime now) {
        return selectCount(Wrappers.<SourceGrantDO>lambdaQuery()
                .eq(SourceGrantDO::getTerminalId, terminal)
                .eq(SourceGrantDO::getProjectId, project)
                .eq(SourceGrantDO::getVehicleId, vehicle)
                .eq(SourceGrantDO::getEnabled, true)
                .gt(SourceGrantDO::getExpiresAt, now)) > 0;
    }

    default boolean activeForVehicle(long tenant, long vehicle, LocalDateTime now) {
        return exists(Wrappers.<SourceGrantDO>lambdaQuery()
                .eq(SourceGrantDO::getTenantId, tenant).eq(SourceGrantDO::getVehicleId, vehicle)
                .eq(SourceGrantDO::getEnabled, true).gt(SourceGrantDO::getExpiresAt, now));
    }
}
