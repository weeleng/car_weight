package cn.iocoder.yudao.module.sanitation.operation.service.security;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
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

    public WeighingProjectAccessService(Environment env) {
        var grants = new HashMap<Key,Set<Long>>();
        if (env.acceptsProfiles(ISOLATED)) {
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
        var projects = allowed.get(new Key(tenant,user.getId()));
        return projects == null || projects.isEmpty() ? Optional.empty() : Optional.of(new Scope(tenant,projects));
    }
}
