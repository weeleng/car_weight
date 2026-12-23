package cn.iocoder.yudao.module.sanitation.base.api;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.facility.DisposalFacilityDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.facility.DisposalFacilityMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class DisposalFacilityApiImpl implements DisposalFacilityApi {
    private final ProjectAccessApi access;
    private final DisposalFacilityMapper facilities;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Snapshot requireEnabled(long project, long facility) {
        long tenant = access.requireTenant();
        access.requireProject(project);
        var row = facilities.selectOne(Wrappers.<DisposalFacilityDO>lambdaQuery()
                .eq(DisposalFacilityDO::getTenantId, tenant).eq(DisposalFacilityDO::getProjectId, project)
                .eq(DisposalFacilityDO::getId, facility).eq(DisposalFacilityDO::getStatus, 0));
        if (row == null) throw exception(FORBIDDEN);
        return new Snapshot(row.getId(), row.getVersion(), row.getFacilityName(), row.getOperatorName(),
                row.getAddress(), row.getWasteMask());
    }
}
