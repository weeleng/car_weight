package cn.iocoder.yudao.module.sanitation.event.service.ingest;

import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.ingress.core.IngressVersionPolicy;

import java.nio.charset.StandardCharsets;
import java.util.Set;

public final class ConfiguredIngressVersionPolicy implements IngressVersionPolicy {
    private final Set<ProtocolVersions> allowed;

    public ConfiguredIngressVersionPolicy(Set<ProtocolVersions> allowed) {
        this.allowed = Set.copyOf(allowed);
        if (this.allowed.stream().anyMatch(version -> !StandardCharsets.UTF_8.newEncoder().canEncode(version.messageVersion())
                || !StandardCharsets.UTF_8.newEncoder().canEncode(version.deviceEventVersion()))) {
            throw new IllegalArgumentException("Configured protocol versions must be representable in UTF-8");
        }
    }

    @Override
    public boolean supports(ProtocolVersions versions) {
        return versions != null && allowed.contains(versions);
    }
}
