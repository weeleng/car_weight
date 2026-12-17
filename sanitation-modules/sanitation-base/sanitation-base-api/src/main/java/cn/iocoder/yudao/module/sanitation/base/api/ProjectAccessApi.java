package cn.iocoder.yudao.module.sanitation.base.api;

import java.util.Optional;
import java.util.Set;

public interface ProjectAccessApi {
    record Scope(long tenantId, Set<Long> projects) {
        public Scope {
            projects = Set.copyOf(projects);
        }
    }

    long requireTenant();

    Optional<Scope> currentScope();

    void requireProject(long projectId);

    void requireAdministrator(long projectId);

    void lockProject(long projectId);

    String historicalProjectName(long tenantId, long projectId);

}
