package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.*;
import cn.iocoder.yudao.module.sanitation.common.http.*;
import cn.iocoder.yudao.module.sanitation.http.codec.OriginalPayload;
import cn.iocoder.yudao.module.sanitation.http.codec.TerminalJsonCodec;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class IngressTestFixtures {
    static final Instant NOW = Instant.parse("2026-12-10T00:00:00Z");
    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    static final TerminalId TERMINAL = new TerminalId("fixture-terminal");
    static final TenantRef TENANT = new TenantRef("fixture-tenant");
    static final AuthorizationRequest SCOPE =
            new AuthorizationRequest(TERMINAL, TENANT, new ResourceRef("fixture-resource"), new ActionRef("fixture-action"));
    static final ProtocolVersions VERSIONS = new ProtocolVersions(1, "fixture-message", "fixture-device");
    static final TerminalJsonCodec CODEC = new TerminalJsonCodec();
    static final IngressLimits LIMITS = new IngressLimits(256, 4096, 2048, 16384);

    static TerminalAuthenticator authenticator(CredentialVerifier verifier) {
        return new TerminalAuthenticator(verifier, CLOCK);
    }

    static CredentialVerification credentials(TerminalId terminal, TenantRef tenant) {
        return new CredentialVerification(CredentialVerification.Status.VERIFIED, terminal, tenant,
                new CredentialRef("fixture-ref"), NOW, NOW.plusSeconds(60));
    }

    static AuthorizationVerification authorization(AuthorizationRequest scope) {
        return new AuthorizationVerification(AuthorizationVerification.Status.GRANTED, scope,
                new AuthorizationVersion("fixture-version"), NOW.plusSeconds(30));
    }

    static SourceEventOriginal event(String seq, byte... bytes) {
        var id = new SourceEventId("fixture-source", "fixture-device", Unsigned64.parse("1"), Unsigned64.parse(seq));
        var original = OriginalBytes.copyOf(bytes);
        return new SourceEventOriginal(id, original, original.sha256());
    }

    static IngressInput input(AuthorizationRequest scope, SourceEventOriginal event) {
        return input(new byte[]{7}, scope, event);
    }

    static IngressInput input(byte[] credential, AuthorizationRequest scope, SourceEventOriginal event) {
        return new IngressInput(credential, scope, CODEC.write(VERSIONS), CODEC.write(event.identity()),
                CODEC.write(new OriginalPayload(event.original(), event.digest())));
    }

    static IngressOrchestrator orchestrator(CredentialVerifier credential, IngressAuthorizationVerifier authorize,
                                             SourceScopeVerifier source, IngressVersionPolicy versions,
                                             IngressLimits limits, Clock clock) {
        return new IngressOrchestrator(new TerminalAuthenticator(credential, clock), CODEC,
                new IngressAuthorizer(authorize, clock), source, versions, limits, clock);
    }

    static IngressOrchestrator orchestrator(SourceScopeVerifier source, IngressVersionPolicy version) {
        return orchestrator(ignored -> credentials(TERMINAL, TENANT),
                (terminal, scope) -> authorization(scope), source, version, LIMITS, CLOCK);
    }

    static IngressOrchestrator orchestrator() {
        return orchestrator((c, e, v) -> SourceScopeVerification.MATCHED, VERSIONS::equals);
    }

    static IngressRejectionReason reason(IngressResult result) {
        if (result instanceof IngressRejected rejected) {
            return rejected.reason();
        }
        return ((IngressUnavailable) result).reason();
    }

    static byte[] bytes(String text) {
        return text.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    static void rejected(IngressRejectionReason expected, IngressResult result) {
        org.junit.jupiter.api.Assertions.assertEquals(expected,
                org.junit.jupiter.api.Assertions.assertInstanceOf(IngressRejected.class, result).reason());
    }

    static void unavailable(IngressRejectionReason expected, IngressResult result) {
        org.junit.jupiter.api.Assertions.assertEquals(expected,
                org.junit.jupiter.api.Assertions.assertInstanceOf(IngressUnavailable.class, result).reason());
    }
}
