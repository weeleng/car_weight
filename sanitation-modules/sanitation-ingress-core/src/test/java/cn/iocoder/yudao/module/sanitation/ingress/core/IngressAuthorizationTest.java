package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.*;
import org.junit.jupiter.api.Test;

import static cn.iocoder.yudao.module.sanitation.ingress.core.IngressTestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IngressAuthorizationTest {
    @Test
    void verifiedSubjectStillNeedsExactScope() {
        try (var credential = new UntrustedCredential(new byte[]{7})) {
            var subject = assertInstanceOf(AuthenticationSuccess.class,
                    authenticator(value -> credentials(TERMINAL, TENANT)).authenticate(credential)).terminal();
            var authorizer = new IngressAuthorizer((terminal, scope) -> authorization(scope), CLOCK);
            assertInstanceOf(AuthorizationGranted.class, authorizer.authorize(subject, SCOPE));
            var differentTenant = new AuthorizationRequest(TERMINAL, new TenantRef("other"), SCOPE.resource(), SCOPE.action());
            assertEquals(AuthorizationDenied.INSTANCE, authorizer.authorize(subject, differentTenant));
        }
    }
}
