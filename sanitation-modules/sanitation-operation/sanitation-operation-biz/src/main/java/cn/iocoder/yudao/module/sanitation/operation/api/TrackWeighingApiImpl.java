package cn.iocoder.yudao.module.sanitation.operation.api;

import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingRecordMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class TrackWeighingApiImpl implements TrackWeighingApi {
    private final ProjectAccessApi access;
    private final WeighingRecordMapper mapper;

    @Override
    public Optional<Weighing> find(long tenant,long project,long weighingId) {
        if (tenant!=access.requireTenant()) throw exception(FORBIDDEN);
        access.requireProject(project);
        var row=mapper.selectOne(Wrappers.<WeighingRecordDO>lambdaQuery()
                .select(WeighingRecordDO::getVehicleId,WeighingRecordDO::getVehicleHistoryId,
                        WeighingRecordDO::getOccurredAt,WeighingRecordDO::getTimeQuality,WeighingRecordDO::getLongitude,
                        WeighingRecordDO::getLatitude,WeighingRecordDO::getCoordinateSystem)
                .eq(WeighingRecordDO::getTenantId,tenant).eq(WeighingRecordDO::getProjectId,project)
                .eq(WeighingRecordDO::getId,weighingId));
        return Optional.ofNullable(row).map(r -> new Weighing(r.getVehicleId(),r.getVehicleHistoryId(),r.getOccurredAt(),
                r.getTimeQuality(),r.getLongitude(),r.getLatitude(),r.getCoordinateSystem()));
    }
}
