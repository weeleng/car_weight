package cn.iocoder.yudao.module.sanitation.device.api;

import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory.VehicleHistoryDO;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehicle.VehicleMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehiclehistory.VehicleHistoryMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.mybatis.spring.SqlSessionHolder;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class CollectionVehicleApiImpl implements CollectionVehicleApi {

    private final ProjectAccessApi access;
    private final VehicleMapper vehicles;
    private final VehicleHistoryMapper histories;
    private final SqlSessionTemplate sessions;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockAssignedTaskVehicle(long projectId, long vehicleId) {
        long tenant = access.requireTenant();
        access.requireProject(projectId);
        var past = histories.selectCount(Wrappers.<VehicleHistoryDO>lambdaQuery()
                .eq(VehicleHistoryDO::getTenantId, tenant).eq(VehicleHistoryDO::getProjectId, projectId)
                .eq(VehicleHistoryDO::getVehicleId, vehicleId));
        if (past == 0 || vehicles.lock(vehicleId, tenant) == null) {
            throw exception(FORBIDDEN);
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Snapshot lockCurrent(long projectId, long vehicleId) {
        long tenant = access.requireTenant();
        access.requireProject(projectId);
        var vehicle = vehicles.lock(vehicleId, tenant);
        if (vehicle == null || vehicle.getStatus() != 0) {
            throw exception(FORBIDDEN);
        }
        var holder = TransactionSynchronizationManager.getResource(sessions.getSqlSessionFactory());
        if (!(holder instanceof SqlSessionHolder session)) {
            throw new IllegalStateException("Expected transaction-bound MyBatis session");
        }
        session.getSqlSession().clearCache();
        var now = vehicles.databaseTime();
        var rows = histories.selectList(Wrappers.<VehicleHistoryDO>lambdaQuery()
                .eq(VehicleHistoryDO::getTenantId, tenant).eq(VehicleHistoryDO::getVehicleId, vehicleId)
                .le(VehicleHistoryDO::getValidFrom, now)
                .and(w -> w.isNull(VehicleHistoryDO::getValidTo).or().gt(VehicleHistoryDO::getValidTo, now))
                .last("LIMIT 2"));
        if (rows.size() != 1 || rows.get(0).getProjectId() != projectId) {
            throw exception(FORBIDDEN);
        }
        var history = rows.get(0);
        return new Snapshot(history.getId(), history.getPlateNumber(), history.getWasteType(), now);
    }
}
