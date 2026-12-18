package cn.iocoder.yudao.module.sanitation.base.service.project;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo.ProjectPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo.ProjectSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.sanitation.base.service.projectuser.ProjectUserService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class ProjectServiceImpl implements ProjectService {
    private final ProjectMapper projects;
    private final ProjectUserService members;

    public ProjectServiceImpl(ProjectMapper projects, ProjectUserService members) {
        this.projects = projects;
        this.members = members;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public long create(ProjectSaveReqVO input) {
        if (input.id() != null || input.status() != null && input.status() != 0) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        var row = new ProjectDO();
        row.setTenantId(members.requireTenant());
        row.setProjectCode(input.projectCode());
        row.setProjectName(input.projectName());
        row.setRemark(input.remark());
        row.setStatus(0);
        projects.insert(row);
        members.createInitialAdministrator(row.getId());
        return row.getId();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(ProjectSaveReqVO input) {
        long tenant = members.requireTenant();
        if (input.id() == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        var row = projects.lock(input.id(), tenant);
        if (row == null) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        members.requireProject(input.id(), true);
        if (!row.getProjectCode().equals(input.projectCode())
                || Integer.valueOf(1).equals(input.status()) && projects.hasOperationalDependencies(tenant, row.getId())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        projects.update(null, Wrappers.<ProjectDO>lambdaUpdate()
                .eq(ProjectDO::getTenantId, tenant).eq(ProjectDO::getId, row.getId())
                .set(ProjectDO::getProjectName, input.projectName()).set(ProjectDO::getRemark, input.remark())
                .set(input.status() != null, ProjectDO::getStatus, input.status()));
    }

    @Override
    public ProjectDO get(long id) {
        members.requireProject(id, false);
        return projects.selectOne(Wrappers.<ProjectDO>lambdaQuery().eq(ProjectDO::getTenantId, members.requireTenant())
                .eq(ProjectDO::getId, id));
    }

    @Override
    public PageResult<ProjectDO> page(ProjectPageReqVO filter) {
        long tenant = members.requireTenant();
        var scopes = members.accessibleProjects();
        if (scopes.isEmpty()) return PageResult.empty();
        return projects.selectPage(filter, Wrappers.<ProjectDO>lambdaQuery().eq(ProjectDO::getTenantId, tenant)
                .in(ProjectDO::getId, scopes).like(filter.getName() != null, ProjectDO::getProjectName, filter.getName())
                .orderByDesc(ProjectDO::getId));
    }
}
