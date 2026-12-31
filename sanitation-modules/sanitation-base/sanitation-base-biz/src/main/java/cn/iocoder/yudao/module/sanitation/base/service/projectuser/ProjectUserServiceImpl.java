package cn.iocoder.yudao.module.sanitation.base.service.projectuser;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.api.SanitationLookupRules;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.projectuser.ProjectUserDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.projectuser.ProjectUserMapper;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

@Service
public class ProjectUserServiceImpl implements ProjectUserService {
    private static final int ADMIN = 1;
    private final ProjectMapper projects;
    private final ProjectUserMapper members;
    private final AdminUserApi users;

    public ProjectUserServiceImpl(ProjectMapper projects, ProjectUserMapper members, AdminUserApi users) {
        this.projects = projects;
        this.members = members;
        this.users = users;
    }

    @Override
    public long requireTenant() {
        var user = SecurityFrameworkUtils.getLoginUser();
        Long tenant = TenantContextHolder.getTenantId();
        if (tenant == null || tenant <= 0 || TenantContextHolder.isIgnore() || user == null
                || user.getId() == null || !tenant.equals(user.getTenantId())) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        }
        users.validateUser(user.getId());
        return tenant;
    }

    private long actor() {
        return SecurityFrameworkUtils.getLoginUserId();
    }

    private LambdaQueryWrapper<ProjectUserDO> effective(long tenant, LocalDateTime now) {
        return Wrappers.<ProjectUserDO>lambdaQuery().eq(ProjectUserDO::getTenantId, tenant)
                .le(ProjectUserDO::getValidFrom, now)
                .and(q -> q.isNull(ProjectUserDO::getValidTo).or().gt(ProjectUserDO::getValidTo, now));
    }

    @Override
    public void requireProject(long projectId, boolean administrator) {
        long tenant = requireTenant();
        var project = projects.selectOne(Wrappers.<ProjectDO>lambdaQuery().eq(ProjectDO::getTenantId, tenant)
                .eq(ProjectDO::getId, projectId).eq(ProjectDO::getStatus, 0));
        if (project == null || members.selectCount(effective(tenant, projects.databaseTime())
                .eq(ProjectUserDO::getProjectId, projectId).eq(ProjectUserDO::getUserId, actor())
                .eq(administrator, ProjectUserDO::getAccessRole, ADMIN)) != 1L) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        }
    }

    @Override
    public Set<Long> accessibleProjects() {
        long tenant = requireTenant();
        var ids = members.selectList(effective(tenant, projects.databaseTime()).eq(ProjectUserDO::getUserId, actor()))
                .stream().map(ProjectUserDO::getProjectId).collect(Collectors.toSet());
        if (ids.isEmpty()) return Set.of();
        return projects.selectList(Wrappers.<ProjectDO>lambdaQuery().eq(ProjectDO::getTenantId, tenant)
                        .eq(ProjectDO::getStatus, 0).in(ProjectDO::getId, ids))
                .stream().map(ProjectDO::getId).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void createInitialAdministrator(long projectId) {
        long tenant = requireTenant();
        if (projects.lock(projectId, tenant) == null || members.exists(Wrappers.<ProjectUserDO>lambdaQuery()
                .eq(ProjectUserDO::getTenantId, tenant).eq(ProjectUserDO::getProjectId, projectId))) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        }
        insert(tenant, projectId, actor(), ADMIN, 1, projects.databaseTime());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void changeMembership(long projectId, long userId, long expectedVersion, Integer accessRole) {
        long tenant = requireTenant();
        var project = projects.lock(projectId, tenant);
        if (project == null || project.getStatus() != 0) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        requireProject(projectId, true);
        if (accessRole != null) {
            if (accessRole != 0 && accessRole != ADMIN) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
            users.validateUser(userId);
        }
        var latest = members.selectOne(Wrappers.<ProjectUserDO>lambdaQuery()
                .eq(ProjectUserDO::getTenantId, tenant).eq(ProjectUserDO::getProjectId, projectId)
                .eq(ProjectUserDO::getUserId, userId).orderByDesc(ProjectUserDO::getVersion).last("LIMIT 1 FOR UPDATE"));
        long version = latest == null ? 0L : latest.getVersion();
        if (version != expectedVersion) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        var now = projects.databaseTime();
        boolean open = latest != null && latest.getValidTo() == null;
        if (!open && accessRole == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        if (open && latest.getAccessRole() == ADMIN && !Integer.valueOf(ADMIN).equals(accessRole)) {
            boolean hasOtherAdministrator = members.selectList(effective(tenant, now)
                    .eq(ProjectUserDO::getProjectId, projectId).eq(ProjectUserDO::getAccessRole, ADMIN)
                    .ne(ProjectUserDO::getUserId, userId)).stream().anyMatch(other -> {
                var candidate = users.getUser(other.getUserId());
                return candidate != null && Integer.valueOf(0).equals(candidate.getStatus());
            });
            if (!hasOtherAdministrator) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        if (open) {
            if (!now.isAfter(latest.getValidFrom()) || members.update(null, Wrappers.<ProjectUserDO>lambdaUpdate()
                    .eq(ProjectUserDO::getTenantId, tenant).eq(ProjectUserDO::getId, latest.getId())
                    .isNull(ProjectUserDO::getValidTo).set(ProjectUserDO::getValidTo, now)
                .set(ProjectUserDO::getUpdater, String.valueOf(actor()))) != 1) {
                throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
            }
        } else if (latest != null && now.isBefore(latest.getValidTo())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        if (accessRole != null) insert(tenant, projectId, userId, accessRole, Math.addExact(version, 1), now);
    }

    private void insert(long tenant, long project, long user, int role, long version, LocalDateTime now) {
        var row = new ProjectUserDO();
        row.setTenantId(tenant);
        row.setProjectId(project);
        row.setUserId(user);
        row.setAccessRole(role);
        row.setVersion(version);
        row.setValidFrom(now);
        members.insert(row);
    }

    @Override
    public PageResult<ProjectUserDO> history(long projectId, Long userId, PageParam page) {
        requireProject(projectId, true);
        return members.selectPage(page, Wrappers.<ProjectUserDO>lambdaQuery()
                .eq(ProjectUserDO::getTenantId, requireTenant()).eq(ProjectUserDO::getProjectId, projectId)
                .eq(userId != null, ProjectUserDO::getUserId, userId)
                .orderByDesc(ProjectUserDO::getId));
    }

    @Override
    public PageResult<MemberView> historyView(long projectId, Long userId, PageParam page) {
        var result = history(projectId, userId, page);
        if (result.getList().isEmpty()) {
            return new PageResult<>(List.of(), result.getTotal());
        }
        long tenant = requireTenant();
        var project = projects.selectOne(Wrappers.<ProjectDO>lambdaQuery()
                .eq(ProjectDO::getTenantId, tenant).eq(ProjectDO::getId, projectId));
        if (project == null) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        }
        var userMap = users.getUserMap(result.getList().stream().map(ProjectUserDO::getUserId)
                .collect(Collectors.toSet()));
        List<MemberView> list = result.getList().stream().map(row -> {
            var user = userMap.get(row.getUserId());
            return new MemberView(row, project.getProjectCode(), project.getProjectName(),
                    user == null ? null : user.getUsername(), user == null ? null : user.getNickname());
        }).toList();
        return new PageResult<>(list, result.getTotal());
    }

    @Override
    public List<UserOption> searchUsers(Long projectId, String keyword) {
        if (projectId == null || projectId <= 0) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        requireProject(projectId, true);
        String normalized = SanitationLookupRules.normalize(keyword);
        if (!SanitationLookupRules.valid(normalized)) {
            throw invalidParamException(SanitationLookupRules.INVALID_MESSAGE);
        }
        return users.searchEnabledUsers(normalized, SanitationLookupRules.MAX_RESULTS).stream()
                .map(user -> new UserOption(user.getId(), user.getUsername(), user.getNickname()))
                .toList();
    }
}
