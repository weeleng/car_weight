package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.*;
import org.junit.jupiter.api.Test;

import static cn.iocoder.yudao.module.sanitation.ingress.core.IngressTestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IngressAuthenticationTest {
    @Test
    void assemblyUsesActualAuthenticatorAndFailsClosed() {
        try (var credential = new UntrustedCredential(new byte[]{7})) {
            assertInstanceOf(AuthenticationSuccess.class, authenticator(value -> credentials(TERMINAL, TENANT)).authenticate(credential));
            assertEquals(AuthenticationUnavailable.INSTANCE, authenticator(value -> null).authenticate(credential));
            assertEquals(AuthenticationUnavailable.INSTANCE, authenticator(value -> { throw new IllegalStateException(); }).authenticate(credential));
        }
    }
}
