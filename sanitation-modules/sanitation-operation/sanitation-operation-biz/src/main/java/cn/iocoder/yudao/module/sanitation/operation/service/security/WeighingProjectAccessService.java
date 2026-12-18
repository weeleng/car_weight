package cn.iocoder.yudao.module.sanitation.operation.service.security;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public final class WeighingProjectAccessService {
    private static final Profiles ISOLATED = Profiles.of("(sanitation-test | eng002g13-test) & !prod & !production");

    public record Grant(long tenantId, long userId, List<Long> allowedProjects) {
        public Grant {
            allowedProjects = allowedProjects == null ? List.of() : List.copyOf(allowedProjects);
            if (tenantId <= 0 || userId <= 0 || allowedProjects.stream().anyMatch(p -> p <= 0)) {
                throw new IllegalArgumentException("Invalid weighing project grant");
            }
        }
    }

    public record Scope(long tenantId, Set<Long> projects) {
        public Scope {
            projects = Set.copyOf(projects);
        }
    }

    private record Key(long tenantId, long userId) {}
    private final Map<Key, Set<Long>> allowed;
    private final ProjectAccessApi access;
    private final boolean historical;


    public WeighingProjectAccessService(Environment env) {
        this(env, (ProjectAccessApi) null);
    }

    @Autowired
    public WeighingProjectAccessService(Environment env, ObjectProvider<ProjectAccessApi> provider) {
        this(env, env.acceptsProfiles(Profiles.of("eng002g13-test & !eng002g14-test & !prod & !production"))
                ? provider.getIfAvailable() : provider.getObject());
    }

    private WeighingProjectAccessService(Environment env, ProjectAccessApi access) {
        this.access = access;
        this.historical = env.acceptsProfiles(ISOLATED)
                && (access == null || env.acceptsProfiles(Profiles.of("eng002g13-test & !eng002g14-test")));
        var grants = new HashMap<Key,Set<Long>>();
        if (historical) {
            for (Grant row : Binder.get(env).bind("yudao.sanitation.weighing-project-grants",
                    Bindable.listOf(Grant.class)).orElse(List.of())) {
                if (grants.put(new Key(row.tenantId(),row.userId()),Set.copyOf(row.allowedProjects())) != null) {
                    throw new IllegalArgumentException("Duplicate isolated project grant");
                }
            }
        }
        allowed = Map.copyOf(grants);
    }

    public Optional<Scope> currentScope() {
        var user = SecurityFrameworkUtils.getLoginUser();
        var tenant = TenantContextHolder.getTenantId();
        if (user == null || user.getId() == null || tenant == null || tenant <= 0
                || !tenant.equals(user.getTenantId()) || TenantContextHolder.isIgnore()) {
            return Optional.empty();
        }
        if (!historical) {
            return access == null ? Optional.empty() : access.currentScope()
                    .filter(scope -> scope.tenantId() == tenant && !scope.projects().isEmpty())
                    .map(scope -> new Scope(scope.tenantId(), scope.projects()));
        }
        var projects = allowed.get(new Key(tenant,user.getId()));
        return projects == null || projects.isEmpty() ? Optional.empty() : Optional.of(new Scope(tenant,projects));
    }
}
