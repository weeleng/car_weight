package cn.iocoder.yudao.module.sanitation.base.api;

import cn.iocoder.yudao.module.sanitation.base.service.projectuser.ProjectUserService;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.system.api.tenant.TenantRowLockApi;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class ProjectAccessApiImpl implements ProjectAccessApi {
    private final ProjectUserService members;
    private final ProjectMapper projects;
    private final TenantRowLockApi tenantLocks;

    @Autowired
    public ProjectAccessApiImpl(ProjectUserService members, ProjectMapper projects, TenantRowLockApi tenantLocks) {
        this.members = members;
        this.projects = projects;
        this.tenantLocks = tenantLocks;
    }

    public ProjectAccessApiImpl(ProjectUserService members, ProjectMapper projects) {
        this(members, projects, null);
    }

    @Override
    public long requireTenant() {
        return members.requireTenant();
    }

    @Override
    public Optional<Scope> currentScope() {
        long tenant = requireTenant();
        return Optional.of(new Scope(tenant, members.accessibleProjects()));
    }

    @Override
    public void requireProject(long projectId) {
        members.requireProject(projectId, false);
    }

    @Override
    public void requireAdministrator(long projectId) {
        members.requireProject(projectId, true);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockProject(long projectId) {
        if (projects.lock(projectId, requireTenant()) == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        requireProject(projectId);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockCurrentTenant() {
        if (tenantLocks == null) {
            throw new UnsupportedOperationException("Tenant locking is not implemented");
        }
        tenantLocks.lockCurrentTenant();
    }

    @Override
    public Map<Long, String> projectNames(Collection<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return Map.of();
        }
        long tenant = requireTenant();
        Set<Long> accessible = members.accessibleProjects();
        Set<Long> authorizedIds = projectIds.stream().filter(Objects::nonNull)
                .filter(accessible::contains).collect(Collectors.toSet());
        if (authorizedIds.isEmpty()) {
            return Map.of();
        }
        return projects.selectList(Wrappers.<ProjectDO>lambdaQuery()
                        .eq(ProjectDO::getTenantId, tenant).in(ProjectDO::getId, authorizedIds))
                .stream().collect(Collectors.toMap(ProjectDO::getId, ProjectDO::getProjectName));
    }

    @Override
    public String historicalProjectName(long tenantId, long projectId) {
        if (tenantId <= 0 || TenantContextHolder.isIgnore()
                || !Long.valueOf(tenantId).equals(TenantContextHolder.getTenantId())) {
            throw new IllegalStateException("Expected trusted tenant context");
        }
        var project = projects.selectOne(Wrappers.<ProjectDO>lambdaQuery().eq(ProjectDO::getTenantId, tenantId)
                .eq(ProjectDO::getId, projectId));
        if (project == null) throw new IllegalStateException("Missing historical project");
        return project.getProjectName();
    }
}
