package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;

@FunctionalInterface
public interface IngressVersionPolicy {
    boolean supports(ProtocolVersions versions);
}
