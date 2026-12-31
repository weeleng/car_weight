package cn.iocoder.yudao.module.sanitation.base.service.projectuser;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.projectuser.ProjectUserDO;

import java.util.List;
import java.util.Set;

public interface ProjectUserService {
    record MemberView(ProjectUserDO member, String projectCode, String projectName,
                      String username, String nickname) {
    }

    record UserOption(Long id, String username, String nickname) {
    }

    long requireTenant();
    void requireProject(long projectId, boolean administrator);
    Set<Long> accessibleProjects();
    void createInitialAdministrator(long projectId);
    void changeMembership(long projectId, long userId, long expectedVersion, Integer accessRole);
    PageResult<ProjectUserDO> history(long projectId, Long userId, PageParam page);
    PageResult<MemberView> historyView(long projectId, Long userId, PageParam page);
    List<UserOption> searchUsers(Long projectId, String keyword);
}
