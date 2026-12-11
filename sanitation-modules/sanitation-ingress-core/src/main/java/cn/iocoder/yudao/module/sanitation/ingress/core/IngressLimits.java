package cn.iocoder.yudao.module.sanitation.ingress.core;

/** Explicit isolation limits in bytes. */
public record IngressLimits(int maxCredentialBytes, int maxJsonFragmentBytes,
                            int maxOriginalBytes, long maxTotalInputBytes) {
    public IngressLimits {
        if (maxCredentialBytes <= 0 || maxJsonFragmentBytes <= 0 || maxOriginalBytes <= 0 || maxTotalInputBytes <= 0) {
            throw new IllegalArgumentException("Ingress limits must be positive");
        }
    }
}
