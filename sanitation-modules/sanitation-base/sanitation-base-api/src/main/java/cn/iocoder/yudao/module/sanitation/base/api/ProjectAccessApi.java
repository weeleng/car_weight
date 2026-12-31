package cn.iocoder.yudao.module.sanitation.base.api;

import java.util.Collection;
import java.util.Map;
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

    default void lockCurrentTenant() {
        throw new UnsupportedOperationException("Tenant locking is not implemented");
    }

    default Map<Long, String> projectNames(Collection<Long> projectIds) {
        throw new UnsupportedOperationException("Project lookup is not implemented");
    }

    String historicalProjectName(long tenantId, long projectId);

}
