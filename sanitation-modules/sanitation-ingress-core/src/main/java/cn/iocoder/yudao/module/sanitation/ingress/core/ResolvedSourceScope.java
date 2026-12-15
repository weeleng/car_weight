package cn.iocoder.yudao.module.sanitation.ingress.core;

/** Trusted source grant projection supplied by the persistence source verifier. */
public record ResolvedSourceScope(long terminalId, long tenantId, long grantId, long projectId, long vehicleId,
                                  long credentialVersion, long grantVersion) {
    public ResolvedSourceScope {
        if (terminalId <= 0 || tenantId <= 0 || grantId <= 0 || projectId <= 0 || vehicleId <= 0
                || credentialVersion <= 0 || grantVersion <= 0) {
            throw new IllegalArgumentException("Invalid trusted source scope");
        }
    }
}
