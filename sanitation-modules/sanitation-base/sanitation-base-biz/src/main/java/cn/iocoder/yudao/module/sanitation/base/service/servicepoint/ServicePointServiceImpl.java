package cn.iocoder.yudao.module.sanitation.base.service.servicepoint;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint.ServicePointMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class ServicePointServiceImpl implements ServicePointService {
    private final ServicePointMapper mapper;
    private final ProjectAccessApi access;
    private final ProjectMapper projects;
    private final ProducerMapper producers;

    public ServicePointServiceImpl(ServicePointMapper mapper, ProjectAccessApi access, ProjectMapper projects, ProducerMapper producers) {
        this.mapper = mapper;
        this.access = access;
        this.projects = projects;
        this.producers = producers;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public long create(ServicePointSaveReqVO input) {
        long tenant = checkedTenant(input);
        if (input.id() != null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        var row = new ServicePointDO();
        row.setTenantId(tenant);
        row.setProjectId(input.projectId());
        row.setProducerId(input.producerId());
        row.setPointCode(input.pointCode());
        row.setStatus(input.status() == null ? 0 : input.status());
        row.setPointName(input.pointName());
        row.setPointType(input.pointType());
        row.setAddress(input.address());
        row.setRemark(input.remark());
        mapper.insert(row);
        return row.getId();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(ServicePointSaveReqVO input) {
        long tenant = checkedTenant(input);
        if (input.id() == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        var row = mapper.selectOne(Wrappers.<ServicePointDO>lambdaQuery().eq(ServicePointDO::getTenantId, tenant)
                .eq(ServicePointDO::getProjectId, input.projectId()).eq(ServicePointDO::getId, input.id()).last("FOR UPDATE"));
        if (row == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        if (!row.getPointCode().equals(input.pointCode()) || !row.getProducerId().equals(input.producerId())
                || Integer.valueOf(1).equals(input.status()) && mapper.hasDependency(tenant, row.getProjectId(), row.getId())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        mapper.update(null, Wrappers.<ServicePointDO>lambdaUpdate()
                .eq(ServicePointDO::getTenantId, tenant).eq(ServicePointDO::getProjectId, input.projectId())
                .eq(ServicePointDO::getId, input.id())                .set(ServicePointDO::getPointName, input.pointName())
                .set(ServicePointDO::getPointType, input.pointType())
                .set(ServicePointDO::getAddress, input.address())
                .set(ServicePointDO::getRemark, input.remark())
                .set(input.status() != null, ServicePointDO::getStatus, input.status()));
    }

    private long checkedTenant(ServicePointSaveReqVO input) {
        if (!Set.of("TENANT_UNIT", "COLLECTION_POINT", "OTHER").contains(input.pointType())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        long tenant = access.requireTenant();
        if (projects.lock(input.projectId(), tenant) == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        access.requireProject(input.projectId());

        var producer = producers.selectOne(Wrappers.<ProducerDO>lambdaQuery()
                .eq(ProducerDO::getTenantId, tenant).eq(ProducerDO::getProjectId, input.projectId())
                .eq(ProducerDO::getId, input.producerId()).eq(ProducerDO::getStatus, 0));
        if (producer == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        return tenant;
    }

    @Override
    public ServicePointDO get(long id) {
        var scope = access.currentScope().orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN));
        if (scope.projects().isEmpty()) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        var row = mapper.selectOne(Wrappers.<ServicePointDO>lambdaQuery().eq(ServicePointDO::getTenantId, scope.tenantId())
                .in(ServicePointDO::getProjectId, scope.projects()).eq(ServicePointDO::getId, id));
        if (row == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        return row;
    }

    @Override
    public PageResult<ServicePointDO> page(ServicePointPageReqVO filter) {
        var scope = access.currentScope().orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN));
        if (scope.projects().isEmpty()) return PageResult.empty();
        return mapper.selectPage(filter, Wrappers.<ServicePointDO>lambdaQuery()
                .eq(ServicePointDO::getTenantId, scope.tenantId()).in(ServicePointDO::getProjectId, scope.projects())
                .eq(filter.getProjectId() != null, ServicePointDO::getProjectId, filter.getProjectId())
                .eq(filter.getProducerId() != null, ServicePointDO::getProducerId, filter.getProducerId())
                .like(filter.getName() != null, ServicePointDO::getPointName, filter.getName())
                .orderByDesc(ServicePointDO::getId));
    }
}
