package cn.iocoder.yudao.module.sanitation.event.service.ingest;

import cn.iocoder.yudao.module.sanitation.auth.core.*;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApi;

public final class DatabaseAuthorizationVerifier implements IngressAuthorizationVerifier {
    public static final ActionRef INGEST = new ActionRef("sanitation.ingest");
    private final TerminalIngressApi terminals;

    public DatabaseAuthorizationVerifier(TerminalIngressApi terminals) {
        this.terminals = terminals;
    }

    /** Internal resource representation for the already existing authorization SPI. */
    public static ResourceRef resource(long projectId, long vehicleId) {
        if (projectId <= 0 || vehicleId <= 0) throw new IllegalArgumentException("Invalid resource");
        return new ResourceRef(projectId + ":" + vehicleId);
    }

    record Resource(long projectId, long vehicleId) {
        static Resource read(ResourceRef value) {
            String[] ids = value.value().split(":", -1);
            if (ids.length != 2) throw new IllegalArgumentException("Invalid resource");
            return new Resource(positiveId(ids[0]), positiveId(ids[1]));
        }
    }

    static long positiveId(String value) {
        if (!value.matches("[1-9][0-9]{0,18}")) throw new IllegalArgumentException("Invalid ID");
        return Long.parseLong(value);
    }

    @Override
    public AuthorizationVerification verify(AuthenticatedTerminal terminal, AuthorizationRequest scope) {
        if (terminal == null || scope == null || !INGEST.equals(scope.action())
                || !terminal.terminal().equals(scope.terminal()) || !terminal.tenant().equals(scope.tenant())) {
            return denied();
        }
        try {
            var credential = DatabaseCredentialVerifier.Reference.read(terminal.credentialRef());
            var projectVehicle = Resource.read(scope.resource());
            if (!terminals.hasResource(credential.terminalId(), positiveId(terminal.tenant().value()),
                    projectVehicle.projectId(), projectVehicle.vehicleId())) {
                return denied();
            }
            return new AuthorizationVerification(AuthorizationVerification.Status.GRANTED, scope,
                    new AuthorizationVersion(credential.encode()), terminal.expiresAt());
        } catch (IllegalArgumentException invalidScope) {
            return denied();
        }
    }

    private static AuthorizationVerification denied() {
        return new AuthorizationVerification(AuthorizationVerification.Status.DENIED, null, null, null);
    }
}
