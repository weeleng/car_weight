package cn.iocoder.yudao.module.sanitation.base.service.facility;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.facility.DisposalFacilityDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.facility.DisposalFacilityMapper;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.facility.vo.DisposalFacilityVO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.mybatis.spring.SqlSessionHolder;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class DisposalFacilityService {
    private final ProjectAccessApi access;
    private final DisposalFacilityMapper facilities;
    private final SqlSessionTemplate sessions;

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public String save(DisposalFacilityVO.Save input, boolean create) {
        access.lockProject(input.projectId());
        if (!(TransactionSynchronizationManager.getResource(sessions.getSqlSessionFactory()) instanceof SqlSessionHolder holder))
            throw new IllegalStateException("Expected transaction-bound MyBatis session");
        holder.getSqlSession().clearCache();
        access.requireAdministrator(input.projectId());
        if (create != (input.id() == null) || create != (input.expectedVersion() == null)
                || (input.longitude() == null) != (input.latitude() == null)) throw exception(BAD_REQUEST);
        var row = create ? new DisposalFacilityDO() : facilities.lock(input.projectId(), input.id());
        if (!create && (row == null || !row.getVersion().equals(input.expectedVersion())
                || !row.getFacilityCode().equals(input.code()))) throw exception(BAD_REQUEST);
        if (create && facilities.selectCount(Wrappers.<DisposalFacilityDO>lambdaQuery()
                .eq(DisposalFacilityDO::getProjectId, input.projectId())
                .eq(DisposalFacilityDO::getFacilityCode, input.code())) != 0) throw exception(BAD_REQUEST);
        row.setProjectId(input.projectId());
        row.setFacilityCode(input.code());
        row.setFacilityName(input.name());
        row.setFacilityType(input.type());
        row.setOperatorName(input.operator());
        row.setWasteMask(input.mask());
        row.setAddress(input.address());
        row.setContactName(input.contactName());
        row.setContactPhone(input.contactPhone());
        row.setReceivingHours(input.receivingHours());
        row.setLongitude(input.longitude());
        row.setLatitude(input.latitude());
        row.setStatus(input.status());
        row.setRemark(input.remark());
        row.setVersion(create ? 1 : Math.incrementExact(row.getVersion()));
        if (create) facilities.insert(row); else facilities.updateById(row);
        return row.getId().toString();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DisposalFacilityDO get(long id) {
        access.requireTenant();
        var row = facilities.selectById(id);
        if (row == null) throw exception(FORBIDDEN);
        access.requireProject(row.getProjectId());
        return row;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResult<DisposalFacilityDO> page(DisposalFacilityVO.Page req, Integer bit) {
        Set<Long> scope = access.currentScope().orElseThrow().projects();
        if (req.getProjectId() != null) {
            access.requireProject(req.getProjectId());
            scope = Set.of(req.getProjectId());
        }
        if (scope.isEmpty()) return new PageResult<>(0L);
        var page = facilities.selectPage(new Page<>(req.getPageNo(), req.getPageSize()),
                Wrappers.<DisposalFacilityDO>lambdaQuery().in(DisposalFacilityDO::getProjectId, scope)
                        .eq(req.getStatus() != null, DisposalFacilityDO::getStatus, req.getStatus())
                        .like(req.getName() != null && !req.getName().isBlank(), DisposalFacilityDO::getFacilityName, req.getName())
                        .apply(bit != null, "(waste_mask & {0}) <> 0", bit)
                        .orderByAsc(DisposalFacilityDO::getId));
        return new PageResult<>(page.getRecords(), page.getTotal());
    }
}
