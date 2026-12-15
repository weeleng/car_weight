package cn.iocoder.yudao.module.sanitation.event.service.ingest;

import cn.iocoder.yudao.module.sanitation.auth.core.*;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApi;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DatabaseAuthorizationVerifierTest {
    @Test
    void appliesExactTrustedTenantAndResource() {
        var api = mock(TerminalIngressApi.class);
        var verifier = new DatabaseAuthorizationVerifier(api);
        when(api.hasResource(3, 4, 5, 6)).thenReturn(true);
        var terminal = terminal();
        assertEquals(AuthorizationVerification.Status.GRANTED, verifier.verify(terminal, scope("4", 5, 6)).status());
        assertEquals(AuthorizationVerification.Status.DENIED, verifier.verify(terminal, scope("9", 5, 6)).status());
        assertEquals(AuthorizationVerification.Status.DENIED, verifier.verify(terminal, scope("4", 5, 9)).status());
    }

    static AuthenticatedTerminal terminal() {
        Instant now = Instant.parse("2026-12-10T00:00:00Z");
        var authenticator = new TerminalAuthenticator(ignored -> new CredentialVerification(
                CredentialVerification.Status.VERIFIED, new TerminalId("Terminal"), new TenantRef("4"),
                new CredentialRef("3:2"), now, now.plusSeconds(60)), Clock.fixed(now, ZoneOffset.UTC));
        try (var credential = new UntrustedCredential(new byte[32])) {
            return ((AuthenticationSuccess) authenticator.authenticate(credential)).terminal();
        }
    }

    static AuthorizationRequest scope(String tenant, long project, long vehicle) {
        return new AuthorizationRequest(new TerminalId("Terminal"), new TenantRef(tenant),
                DatabaseAuthorizationVerifier.resource(project, vehicle), DatabaseAuthorizationVerifier.INGEST);
    }
}
