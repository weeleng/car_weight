package cn.iocoder.yudao.module.sanitation.event.service.ingest;

import cn.iocoder.yudao.module.sanitation.auth.core.*;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApi;

import java.time.Clock;
import java.util.Arrays;

public final class DatabaseCredentialVerifier implements CredentialVerifier {
    record Reference(long terminalId, long credentialVersion) {
        String encode() { return terminalId + ":" + credentialVersion; }

        static Reference read(CredentialRef reference) {
            String[] fields = reference.value().split(":", -1);
            if (fields.length != 2) throw new IllegalArgumentException("Invalid credential reference");
            return new Reference(DatabaseAuthorizationVerifier.positiveId(fields[0]),
                    DatabaseAuthorizationVerifier.positiveId(fields[1]));
        }
    }

    private final TerminalIngressApi terminals;
    private final Clock clock;

    public DatabaseCredentialVerifier(TerminalIngressApi terminals, Clock clock) {
        this.terminals = terminals;
        this.clock = clock;
    }

    @Override
    public CredentialVerification verify(UntrustedCredential credential) {
        if (credential == null) return rejected();
        byte[] input = credential.copyBytes();
        try {
            return terminals.authenticate(input).filter(id -> clock.instant().isBefore(id.expiresAt()))
                    .map(id -> new CredentialVerification(CredentialVerification.Status.VERIFIED,
                            new TerminalId(id.terminalUid()), new TenantRef(Long.toString(id.tenantId())),
                            new CredentialRef(new Reference(id.terminalId(), id.credentialVersion()).encode()),
                            clock.instant(), id.expiresAt())).orElseGet(DatabaseCredentialVerifier::rejected);
        } finally {
            Arrays.fill(input, (byte) 0);
        }
    }

    private static CredentialVerification rejected() {
        return new CredentialVerification(CredentialVerification.Status.REJECTED, null, null, null, null, null);
    }
}
