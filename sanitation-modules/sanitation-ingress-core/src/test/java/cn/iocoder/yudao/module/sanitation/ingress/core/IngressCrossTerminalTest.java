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
        var o = orchestrator(input -> credentials(auth.getAndIncrement()==0 ? TERMINAL : pda, TENANT),
                (t,s) -> grants.incrementAndGet()==3
                        ? new AuthorizationVerification(AuthorizationVerification.Status.DENIED, null, null, null)
                        : authorization(s),
                (c,e,v) -> { observed.add(e); return SourceScopeVerification.MATCHED; }, VERSIONS::equals, LIMITS, CLOCK);
        try (var android = input(SCOPE, event); var second = input(pdaScope, event); var cross = input(wrongTenant, event)) {
            assertInstanceOf(IsolatedEvaluation.class, o.evaluate(android, Optional.empty()));
            assertInstanceOf(IsolatedEvaluation.class, o.evaluate(second, Optional.of(event)));
            assertEquals(AUTHORIZATION_DENIED, reason(o.evaluate(cross, Optional.empty())));
            assertEquals(AUTHORIZATION_DENIED, reason(o.evaluate(second, Optional.empty())));
            assertEquals(4, auth.get());
            assertEquals(3, grants.get());
            assertEquals(List.of(event, event), observed);
        }
    }
}
