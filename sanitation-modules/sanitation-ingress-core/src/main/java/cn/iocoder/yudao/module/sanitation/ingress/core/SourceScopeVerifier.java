package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.TrustedIngressContext;
import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventOriginal;

/** Isolated scope decision supplied by a trusted composition root. */
@FunctionalInterface
public interface SourceScopeVerifier {
    SourceScopeVerification verify(TrustedIngressContext context, SourceEventOriginal event, ProtocolVersions versions);
}
