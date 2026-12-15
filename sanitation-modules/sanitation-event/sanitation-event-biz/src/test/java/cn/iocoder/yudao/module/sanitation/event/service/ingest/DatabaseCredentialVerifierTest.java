package cn.iocoder.yudao.module.sanitation.event.service.ingest;

import cn.iocoder.yudao.module.sanitation.auth.core.CredentialVerification;
import cn.iocoder.yudao.module.sanitation.auth.core.UntrustedCredential;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApi;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.dto.TerminalIdentityDTO;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DatabaseCredentialVerifierTest {
    @Test
    void trustsOnlyDatabaseIdentityAndRejectsExpiredCredential() {
        Instant now = Instant.parse("2026-12-10T00:00:00Z");
        var api = mock(TerminalIngressApi.class);
        var verify = new DatabaseCredentialVerifier(api, Clock.fixed(now, ZoneOffset.UTC));
        when(api.authenticate(any())).thenReturn(Optional.of(new TerminalIdentityDTO(8, "lab-terminal", 31, 2,
                now.plusSeconds(3))));
        try (var request = new UntrustedCredential(new byte[32])) {
            var result = verify.verify(request);
            assertEquals(CredentialVerification.Status.VERIFIED, result.status());
            assertEquals("31", result.tenant().value());
            assertEquals("8:2", result.credentialRef().value());
            when(api.authenticate(any())).thenReturn(Optional.of(new TerminalIdentityDTO(8, "lab-terminal", 31, 2, now)));
            assertEquals(CredentialVerification.Status.REJECTED, verify.verify(request).status());
        }
    }
}
