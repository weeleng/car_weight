package cn.iocoder.yudao.module.sanitation.device.api;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory.VehicleHistoryDO;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehiclehistory.VehicleHistoryMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class VehicleAttributionApiImpl implements VehicleAttributionApi {
    private final VehicleHistoryMapper histories;
    private final ProjectAccessApi access;

    public VehicleAttributionApiImpl(VehicleHistoryMapper histories, ProjectAccessApi access) {
        this.histories = histories;
        this.access = access;
    }

    @Override
    public Assignment findAt(long tenant, long project, long vehicle, Instant occurredAt) {
        if (TenantContextHolder.isIgnore() || !Long.valueOf(tenant).equals(TenantContextHolder.getTenantId())) {
            throw new IllegalStateException("Vehicle history requires the trusted tenant");
        }
        var at = LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC);
        var rows = histories.selectList(Wrappers.<VehicleHistoryDO>lambdaQuery()
                .eq(VehicleHistoryDO::getTenantId, tenant).eq(VehicleHistoryDO::getVehicleId, vehicle)
                .le(VehicleHistoryDO::getValidFrom, at)
                .and(q -> q.isNull(VehicleHistoryDO::getValidTo).or().gt(VehicleHistoryDO::getValidTo, at)).last("LIMIT 2"));
        if (rows.size() > 1) throw new IllegalStateException("Overlapping vehicle history");
        if (rows.isEmpty() || rows.get(0).getProjectId() != project) return null;
        var row = rows.get(0);
        return new Assignment(row.getId(), row.getWasteType(), row.getPlateNumber(), access.historicalProjectName(tenant, project));
    }
}
