package cn.iocoder.yudao.module.sanitation.base.api;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.sanitation.base.service.projectuser.ProjectUserService;
import cn.iocoder.yudao.module.system.api.tenant.TenantRowLockApi;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectAccessApiImplTest {

    @Mock
    private ProjectUserService members;
    @Mock
    private ProjectMapper projects;
    @Mock
    private TenantRowLockApi tenantLocks;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                ProjectDO.class);
    }

    @Test
    void projectNamesExcludeUnauthorizedIds() {
        when(members.requireTenant()).thenReturn(7L);
        when(members.accessibleProjects()).thenReturn(Set.of(11L));
        ProjectDO project = new ProjectDO();
        project.setId(11L);
        project.setProjectName("绿洁项目");
        when(projects.selectList(any())).thenReturn(List.of(project));

        Map<Long, String> names = new ProjectAccessApiImpl(members, projects)
                .projectNames(Set.of(11L, 99L));

        assertEquals(Map.of(11L, "绿洁项目"), names);
        assertFalse(names.containsKey(99L));
    }

    @Test
    void emptyProjectIdsDoNotQuery() {
        assertTrue(new ProjectAccessApiImpl(members, projects).projectNames(Set.of()).isEmpty());
        verifyNoInteractions(members, projects);
    }

    @Test
    void lockCurrentTenantDelegatesToSystemContract() {
        new ProjectAccessApiImpl(members, projects, tenantLocks).lockCurrentTenant();

        verify(tenantLocks).lockCurrentTenant();
    }

    @Test
    void missingTenantLockDependencyFailsClosed() {
        assertThrows(UnsupportedOperationException.class,
                () -> new ProjectAccessApiImpl(members, projects).lockCurrentTenant());
        verifyNoInteractions(tenantLocks);
    }
}
