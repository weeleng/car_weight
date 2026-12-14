package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.TrustedIngressContext;
import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventOriginal;

import java.util.Optional;

/** Installed by the trusted application composition root. */
@FunctionalInterface
public interface PersistenceSourceScopeVerifier {
    Optional<ResolvedSourceScope> verify(TrustedIngressContext context, SourceEventOriginal event,
                                        ProtocolVersions versions);
}
