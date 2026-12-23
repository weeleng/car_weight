package cn.iocoder.yudao.module.sanitation.device.api;

import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.vehiclehistory.VehicleHistoryDO;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehicle.VehicleMapper;
import cn.iocoder.yudao.module.sanitation.device.dal.mysql.vehiclehistory.VehicleHistoryMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.mybatis.spring.SqlSessionHolder;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.LocalDateTime;
import java.util.ArrayList;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class DeliveryVehicleApiImpl implements DeliveryVehicleApi {
    private final CollectionVehicleApi vehicleLock;
    private final VehicleMapper vehicles;
    private final VehicleHistoryMapper histories;
    private final ProjectAccessApi access;
    private final SqlSessionTemplate sessions;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Snapshot lockWindow(long project, long vehicle, LocalDateTime start, LocalDateTime departed) {
        long tenant = access.requireTenant();
        vehicleLock.lockAssignedTaskVehicle(project, vehicle);
        if (!(TransactionSynchronizationManager.getResource(sessions.getSqlSessionFactory()) instanceof SqlSessionHolder holder))
            throw new IllegalStateException("Expected transaction-bound MyBatis session");
        holder.getSqlSession().clearCache();
        var row = covering(tenant,project,vehicle,start,departed);
        if (row == null) throw exception(FORBIDDEN);
        var current = histories.selectOne(Wrappers.<VehicleHistoryDO>lambdaQuery()
                .eq(VehicleHistoryDO::getTenantId, tenant).eq(VehicleHistoryDO::getVehicleId, vehicle)
                .isNull(VehicleHistoryDO::getValidTo));
        var v = vehicles.selectById(vehicle);
        boolean historical = v == null || v.getStatus() != 0 || current == null
                || current.getProjectId() != project || !current.getWasteType().equals(row.getWasteType());
        return new Snapshot(row.getId(), row.getPlateNumber(), row.getWasteType(), historical);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Options options(long project, LocalDateTime start, LocalDateTime departed, int page, int size) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        var selected = histories.selectPage(new Page<>(page,size), Wrappers.<VehicleHistoryDO>lambdaQuery()
                .eq(VehicleHistoryDO::getTenantId,tenant).eq(VehicleHistoryDO::getProjectId,project)
                .le(VehicleHistoryDO::getValidFrom,start)
                .and(w -> w.isNull(VehicleHistoryDO::getValidTo).or().gt(VehicleHistoryDO::getValidTo,start))
                .orderByAsc(VehicleHistoryDO::getVehicleId,VehicleHistoryDO::getId));
        var result = new ArrayList<Option>();
        for (var item : selected.getRecords()) {
            var row = covering(tenant,project,item.getVehicleId(),start,departed);
            if (row != null) result.add(new Option(row.getVehicleId().toString(),row.getPlateNumber(),row.getWasteType()));
        }
        return new Options(result,selected.getTotal());
    }

    private VehicleHistoryDO covering(long tenant,long project,long vehicle,LocalDateTime start,LocalDateTime departed) {
        var rows = histories.selectList(Wrappers.<VehicleHistoryDO>lambdaQuery()
                .eq(VehicleHistoryDO::getTenantId,tenant).eq(VehicleHistoryDO::getVehicleId,vehicle)
                .le(VehicleHistoryDO::getValidFrom,departed)
                .and(w -> w.isNull(VehicleHistoryDO::getValidTo).or().gt(VehicleHistoryDO::getValidTo,start))
                .orderByAsc(VehicleHistoryDO::getValidFrom,VehicleHistoryDO::getId));
        if (rows.isEmpty() || rows.get(0).getValidFrom().isAfter(start)) return null;
        var first=rows.get(0);
        LocalDateTime previous=null;
        for (int i=0;i<rows.size();i++) {
            var row=rows.get(i);
            if (row.getProjectId()!=project || !row.getWasteType().equals(first.getWasteType())
                    || i>0 && !row.getValidFrom().equals(previous)) return null;
            previous=row.getValidTo();
        }
        return previous==null || previous.isAfter(departed) ? first : null;
    }
}
