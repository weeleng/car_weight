package cn.iocoder.yudao.module.sanitation.event.service.ingest;

import cn.iocoder.yudao.module.sanitation.auth.core.TrustedIngressContext;
import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventOriginal;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApi;
import cn.iocoder.yudao.module.sanitation.ingress.core.ResolvedSourceScope;
import cn.iocoder.yudao.module.sanitation.ingress.core.SourceScopeVerification;
import cn.iocoder.yudao.module.sanitation.ingress.core.SourceScopeVerifier;

import java.util.Optional;

public final class DatabaseSourceScopeVerifier implements SourceScopeVerifier {
    private final TerminalIngressApi terminals;

    public DatabaseSourceScopeVerifier(TerminalIngressApi terminals) {
        this.terminals = terminals;
    }

    @Override
    public SourceScopeVerification verify(TrustedIngressContext context, SourceEventOriginal event, ProtocolVersions versions) {
        return resolve(context, event, versions).isPresent() ? SourceScopeVerification.MATCHED
                : SourceScopeVerification.DENIED;
    }

    public Optional<ResolvedSourceScope> resolve(TrustedIngressContext context, SourceEventOriginal event,
                                                ProtocolVersions versions) {
        if (!DatabaseAuthorizationVerifier.INGEST.equals(context.scope().action())) return Optional.empty();
        try {
            var ref = DatabaseCredentialVerifier.Reference.read(context.terminal().credentialRef());
            long tenant = DatabaseAuthorizationVerifier.positiveId(context.terminal().tenant().value());
            var resource = DatabaseAuthorizationVerifier.Resource.read(context.scope().resource());
            return terminals.findSource(ref.terminalId(), tenant, event.identity().issuer(), event.identity().deviceUid())
                    .filter(grant -> grant.terminalId() == ref.terminalId() && grant.tenantId() == tenant
                            && grant.projectId() == resource.projectId() && grant.vehicleId() == resource.vehicleId())
                    .map(grant -> new ResolvedSourceScope(grant.terminalId(), grant.tenantId(), grant.grantId(),
                            grant.projectId(), grant.vehicleId(), ref.credentialVersion(), grant.grantVersion()));
        } catch (IllegalArgumentException invalidContext) {
            return Optional.empty();
        }
    }
}
