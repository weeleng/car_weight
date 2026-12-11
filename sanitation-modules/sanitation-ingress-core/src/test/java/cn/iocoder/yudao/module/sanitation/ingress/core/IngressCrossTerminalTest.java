package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.*;
import cn.iocoder.yudao.module.sanitation.common.http.*;
import cn.iocoder.yudao.module.sanitation.http.codec.OriginalPayload;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static cn.iocoder.yudao.module.sanitation.ingress.core.IngressRejectionReason.*;
import static cn.iocoder.yudao.module.sanitation.ingress.core.IngressTestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IngressCrossTerminalTest {

    @Test
    void syntheticTerminalsEachNeedAuthenticationAndAuthorization() {
        var pda = new TerminalId("fixture-pda");
        var pdaScope = new AuthorizationRequest(pda, TENANT, SCOPE.resource(), SCOPE.action());
        var wrongTenant = new AuthorizationRequest(pda, new TenantRef("other"), SCOPE.resource(), SCOPE.action());
        var auth = new AtomicInteger();
        var grants = new AtomicInteger();
        var observed = new java.util.ArrayList<SourceEventOriginal>();
        var event = event("1", (byte) 7);
        var androidCredential = new byte[]{7};
        var pdaCredential = new byte[]{8};
        var o = orchestrator(input -> {
            auth.incrementAndGet();
            var value = input.copyBytes();
            if (java.util.Arrays.equals(androidCredential, value)) {
                return credentials(TERMINAL, TENANT);
            }
            assertArrayEquals(pdaCredential, value);
            return credentials(pda, TENANT);
        },
                (t,s) -> {
                    assertEquals(s.terminal(), t.terminal());
                    assertEquals(TENANT, t.tenant());
                    assertEquals(SCOPE.resource(), s.resource());
                    assertEquals(SCOPE.action(), s.action());
                    return grants.incrementAndGet() == 3
                        ? new AuthorizationVerification(AuthorizationVerification.Status.DENIED, null, null, null)
                        : authorization(s);
                },
                (c,e,v) -> {
                    assertEquals(observed.isEmpty() ? SCOPE : pdaScope, c.scope());
                    assertEquals(c.scope().terminal(), c.terminal().terminal());
                    assertEquals(TENANT, c.terminal().tenant());
                    observed.add(e);
                    return SourceScopeVerification.MATCHED;
                }, VERSIONS::equals, LIMITS, CLOCK);
        try (var android = input(SCOPE, event); var second = input(pdaCredential, pdaScope, event); var cross = input(pdaCredential, wrongTenant, event)) {
            assertEquals(IsolatedRelation.NO_REFERENCE, assertInstanceOf(IsolatedEvaluation.class,
                    o.evaluate(android, Optional.empty())).relation());
            assertEquals(IsolatedRelation.SAME_ORIGINAL, assertInstanceOf(IsolatedEvaluation.class,
                    o.evaluate(second, Optional.of(event))).relation());
            rejected(AUTHORIZATION_DENIED, o.evaluate(cross, Optional.empty()));
            assertEquals(2, grants.get());
            assertEquals(2, observed.size());
            rejected(AUTHORIZATION_DENIED, o.evaluate(second, Optional.empty()));
            assertEquals(4, auth.get());
            assertEquals(3, grants.get());
            assertEquals(List.of(event, event), observed);
        }
    }
}
