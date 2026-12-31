package cn.iocoder.yudao.module.sanitation.base.service.producer;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.api.SanitationLookupRules;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo.ProducerPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo.ProducerSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

@Service
public class ProducerServiceImpl implements ProducerService {
    private final ProducerMapper mapper;
    private final ProjectAccessApi access;
    private final ProjectMapper projects;

    public ProducerServiceImpl(ProducerMapper mapper, ProjectAccessApi access, ProjectMapper projects) {
        this.mapper = mapper;
        this.access = access;
        this.projects = projects;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public long create(ProducerSaveReqVO input) {
        long tenant = checkedTenant(input);
        if (input.id() != null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        var row = new ProducerDO();
        row.setTenantId(tenant);
        row.setProjectId(input.projectId());
        row.setProducerCode(input.producerCode());
        row.setStatus(input.status() == null ? 0 : input.status());
        row.setProducerName(input.producerName());
        row.setProducerType(input.producerType());
        row.setAddress(input.address());
        row.setRemark(input.remark());
        row.setCreditCode(input.creditCode());
        row.setContactName(input.contactName());
        row.setContactPhone(input.contactPhone());
        mapper.insert(row);
        return row.getId();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(ProducerSaveReqVO input) {
        long tenant = checkedTenant(input);
        if (input.id() == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        var row = mapper.selectOne(Wrappers.<ProducerDO>lambdaQuery().eq(ProducerDO::getTenantId, tenant)
                .eq(ProducerDO::getProjectId, input.projectId()).eq(ProducerDO::getId, input.id()).last("FOR UPDATE"));
        if (row == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        if (!row.getProducerCode().equals(input.producerCode())
                || Integer.valueOf(1).equals(input.status()) && mapper.hasDependency(tenant, row.getProjectId(), row.getId())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        mapper.update(null, Wrappers.<ProducerDO>lambdaUpdate()
                .eq(ProducerDO::getTenantId, tenant).eq(ProducerDO::getProjectId, input.projectId())
                .eq(ProducerDO::getId, input.id())                .set(ProducerDO::getProducerName, input.producerName())
                .set(ProducerDO::getProducerType, input.producerType())
                .set(ProducerDO::getAddress, input.address())
                .set(ProducerDO::getRemark, input.remark())
                .set(ProducerDO::getCreditCode, input.creditCode())
                .set(ProducerDO::getContactName, input.contactName())
                .set(ProducerDO::getContactPhone, input.contactPhone())
                .set(input.status() != null, ProducerDO::getStatus, input.status()));
    }

    private long checkedTenant(ProducerSaveReqVO input) {
        if (!Set.of("ENTERPRISE", "INSTITUTION", "MERCHANT", "PROPERTY", "OTHER").contains(input.producerType())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        long tenant = access.requireTenant();
        if (projects.lock(input.projectId(), tenant) == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        access.requireProject(input.projectId());
        return tenant;
    }

    @Override
    public ProducerDO get(long id) {
        var scope = access.currentScope().orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN));
        if (scope.projects().isEmpty()) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        var row = mapper.selectOne(Wrappers.<ProducerDO>lambdaQuery().eq(ProducerDO::getTenantId, scope.tenantId())
                .in(ProducerDO::getProjectId, scope.projects()).eq(ProducerDO::getId, id));
        if (row == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        return row;
    }

    @Override
    public PageResult<ProducerDO> page(ProducerPageReqVO filter) {
        var scope = access.currentScope().orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN));
        if (scope.projects().isEmpty()) return PageResult.empty();
        return mapper.selectPage(filter, Wrappers.<ProducerDO>lambdaQuery()
                .eq(ProducerDO::getTenantId, scope.tenantId()).in(ProducerDO::getProjectId, scope.projects())
                .eq(filter.getProjectId() != null, ProducerDO::getProjectId, filter.getProjectId())
                .like(filter.getName() != null, ProducerDO::getProducerName, filter.getName())
                .orderByDesc(ProducerDO::getId));
    }

    @Override
    public PageResult<ProducerView> pageView(ProducerPageReqVO filter) {
        var page = page(filter);
        if (page.getList().isEmpty()) {
            return new PageResult<>(List.of(), page.getTotal());
        }
        long tenant = access.requireTenant();
        Set<Long> projectIds = page.getList().stream().map(ProducerDO::getProjectId).collect(Collectors.toSet());
        Map<Long, ProjectDO> projectMap = projects.selectList(Wrappers.<ProjectDO>lambdaQuery()
                        .eq(ProjectDO::getTenantId, tenant).in(ProjectDO::getId, projectIds))
                .stream().collect(Collectors.toMap(ProjectDO::getId, Function.identity()));
        List<ProducerView> list = page.getList().stream().map(row -> new ProducerView(row,
                projectMap.containsKey(row.getProjectId()) ? projectMap.get(row.getProjectId()).getProjectName() : null)).toList();
        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public List<ProducerView> search(String keyword, Long projectId) {
        String normalized = SanitationLookupRules.normalize(keyword);
        if (!SanitationLookupRules.valid(normalized)) {
            throw invalidParamException(SanitationLookupRules.INVALID_MESSAGE);
        }
        if (projectId != null && projectId <= 0) {
            throw invalidParamException("项目编号必须为正整数");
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
        List<ProducerDO> rows = mapper.selectList(Wrappers.<ProducerDO>lambdaQuery()
                .eq(ProducerDO::getTenantId, scope.tenantId())
                .in(ProducerDO::getProjectId, projectIds)
                .and(wrapper -> wrapper.like(ProducerDO::getProducerCode, normalized)
                        .or().like(ProducerDO::getProducerName, normalized))
                .orderByAsc(ProducerDO::getStatus)
                .orderByDesc(ProducerDO::getId)
                .last("LIMIT " + SanitationLookupRules.MAX_RESULTS));
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, ProjectDO> projectMap = projects.selectList(Wrappers.<ProjectDO>lambdaQuery()
                        .eq(ProjectDO::getTenantId, scope.tenantId())
                        .in(ProjectDO::getId, rows.stream().map(ProducerDO::getProjectId).collect(Collectors.toSet())))
                .stream().collect(Collectors.toMap(ProjectDO::getId, Function.identity()));
        return rows.stream().map(row -> new ProducerView(row,
                projectMap.containsKey(row.getProjectId()) ? projectMap.get(row.getProjectId()).getProjectName() : null)).toList();
    }
}
