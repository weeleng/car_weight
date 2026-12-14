package cn.iocoder.yudao.module.sanitation.event.service.ingest;

import cn.iocoder.yudao.module.sanitation.auth.core.AuthorizationGranted;
import cn.iocoder.yudao.module.sanitation.auth.core.IngressAuthorizer;
import cn.iocoder.yudao.module.sanitation.common.http.*;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApi;
import cn.iocoder.yudao.module.sanitation.device.api.ingress.dto.SourceGrantDTO;
import cn.iocoder.yudao.module.sanitation.ingress.core.SourceScopeVerification;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DatabaseSourceScopeVerifierTest {
    @Test
    void isolatesScopeAndRejectsChangedVehicle() {
        var api = mock(TerminalIngressApi.class);
        var verifier = new DatabaseSourceScopeVerifier(api);
        var clock = Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"), ZoneOffset.UTC);
        when(api.hasResource(3, 4, 5, 6)).thenReturn(true);
        var authorizer = new IngressAuthorizer(new DatabaseAuthorizationVerifier(api), clock);
        var granted = (AuthorizationGranted) authorizer.authorize(DatabaseAuthorizationVerifierTest.terminal(),
                DatabaseAuthorizationVerifierTest.scope("4", 5, 6));
        var bytes = OriginalBytes.copyOf(new byte[]{5});
        var source = new SourceEventOriginal(new SourceEventId("Issuer", "Device", Unsigned64.parse("1"),
                Unsigned64.parse("2")), bytes, bytes.sha256());
        var version = new ProtocolVersions(1, "fixture", "fixture");
        when(api.findSource(3, 4, "Issuer", "Device")).thenReturn(Optional.of(new SourceGrantDTO(8, 3, 4, 5, 6, 9)));
        assertEquals(9, verifier.resolve(granted.context(), source, version).orElseThrow().grantVersion());
        when(api.findSource(3, 4, "Issuer", "Device")).thenReturn(Optional.of(new SourceGrantDTO(8, 3, 4, 5, 7, 9)));
        assertEquals(SourceScopeVerification.DENIED, verifier.verify(granted.context(), source, version));
    }
}
