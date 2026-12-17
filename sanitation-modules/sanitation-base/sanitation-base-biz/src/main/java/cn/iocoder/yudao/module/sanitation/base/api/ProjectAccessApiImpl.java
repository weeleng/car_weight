package cn.iocoder.yudao.module.sanitation.base.api;

import cn.iocoder.yudao.module.sanitation.base.service.projectuser.ProjectUserService;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

import java.util.Optional;

@Service
public class ProjectAccessApiImpl implements ProjectAccessApi {
    private final ProjectUserService members;
    private final ProjectMapper projects;

    public ProjectAccessApiImpl(ProjectUserService members, ProjectMapper projects) {
        this.members = members;
        this.projects = projects;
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
