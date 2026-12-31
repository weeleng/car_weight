package cn.iocoder.yudao.module.sanitation.base.service.servicepoint;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.api.SanitationLookupRules;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint.ServicePointMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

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

    @Override
    public PageResult<ServicePointView> pageView(ServicePointPageReqVO filter) {
        var page = page(filter);
        if (page.getList().isEmpty()) {
            return new PageResult<>(List.of(), page.getTotal());
        }
        long tenant = access.requireTenant();
        Set<Long> projectIds = page.getList().stream().map(ServicePointDO::getProjectId).collect(Collectors.toSet());
        Set<Long> producerIds = page.getList().stream().map(ServicePointDO::getProducerId).collect(Collectors.toSet());
        Map<Long, ProjectDO> projectMap = projects.selectList(Wrappers.<ProjectDO>lambdaQuery()
                        .eq(ProjectDO::getTenantId, tenant).in(ProjectDO::getId, projectIds))
                .stream().collect(Collectors.toMap(ProjectDO::getId, Function.identity()));
        Map<Long, ProducerDO> producerMap = producers.selectList(Wrappers.<ProducerDO>lambdaQuery()
                        .eq(ProducerDO::getTenantId, tenant).in(ProducerDO::getId, producerIds))
                .stream().collect(Collectors.toMap(ProducerDO::getId, Function.identity()));
        List<ServicePointView> list = page.getList().stream().map(row -> new ServicePointView(row,
                projectMap.containsKey(row.getProjectId()) ? projectMap.get(row.getProjectId()).getProjectName() : null,
                producerMap.containsKey(row.getProducerId()) ? producerMap.get(row.getProducerId()).getProducerName() : null)).toList();
        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public List<ServicePointView> search(String keyword, Long projectId, Long producerId) {
        String normalized = SanitationLookupRules.normalize(keyword);
        if (!SanitationLookupRules.valid(normalized)) {
            throw invalidParamException(SanitationLookupRules.INVALID_MESSAGE);
        }
        if (projectId != null && projectId <= 0) {
            throw invalidParamException("项目编号必须为正整数");
        }
        if (producerId != null && producerId <= 0) {
            throw invalidParamException("责任主体编号必须为正整数");
        }
        var scope = access.currentScope().orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN));
        Set<Long> projectIds = scope.projects();
        if (projectId != null) {
            access.requireProject(projectId);
            projectIds = Set.of(projectId);
        }
        if (projectIds.isEmpty()) {
            return List.of();
        }
        List<ServicePointDO> rows = mapper.selectList(Wrappers.<ServicePointDO>lambdaQuery()
                .eq(ServicePointDO::getTenantId, scope.tenantId())
                .in(ServicePointDO::getProjectId, projectIds)
                .eq(producerId != null, ServicePointDO::getProducerId, producerId)
                .and(wrapper -> wrapper.like(ServicePointDO::getPointCode, normalized)
                        .or().like(ServicePointDO::getPointName, normalized))
                .orderByAsc(ServicePointDO::getStatus)
                .orderByDesc(ServicePointDO::getId)
                .last("LIMIT " + SanitationLookupRules.MAX_RESULTS));
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, ProjectDO> projectMap = projects.selectList(Wrappers.<ProjectDO>lambdaQuery()
                        .eq(ProjectDO::getTenantId, scope.tenantId())
                        .in(ProjectDO::getId, rows.stream().map(ServicePointDO::getProjectId).collect(Collectors.toSet())))
                .stream().collect(Collectors.toMap(ProjectDO::getId, Function.identity()));
        Map<Long, ProducerDO> producerMap = producers.selectList(Wrappers.<ProducerDO>lambdaQuery()
                        .eq(ProducerDO::getTenantId, scope.tenantId())
                        .in(ProducerDO::getId, rows.stream().map(ServicePointDO::getProducerId).collect(Collectors.toSet())))
                .stream().collect(Collectors.toMap(ProducerDO::getId, Function.identity()));
        return rows.stream().map(row -> new ServicePointView(row,
                projectMap.containsKey(row.getProjectId()) ? projectMap.get(row.getProjectId()).getProjectName() : null,
                producerMap.containsKey(row.getProducerId()) ? producerMap.get(row.getProducerId()).getProducerName() : null)).toList();
    }
}
