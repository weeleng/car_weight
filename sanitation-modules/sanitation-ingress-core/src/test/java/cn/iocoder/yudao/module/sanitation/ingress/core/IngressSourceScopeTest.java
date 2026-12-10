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

class IngressSourceScopeTest {

    @Test
    void sourceGetsExactVerifiedContextAndFullEvent() {
        var event = event("1", (byte) 7);
        try (var in = input(SCOPE, event)) {
            assertInstanceOf(IsolatedEvaluation.class, orchestrator((context, actual, versions) -> {
                assertEquals(SCOPE, context.scope());
                assertEquals(event, actual);
                assertEquals(VERSIONS, versions);
                return SourceScopeVerification.MATCHED;
            }, VERSIONS::equals).evaluate(in, Optional.empty()));
        }
    }

    @Test
    void sourceFailuresStopBeforeConflictComparison() {
        var event = event("1", (byte) 7);
        var conflict = Optional.of(event("1", (byte) 3));
        for (SourceScopeVerifier verifier : List.<SourceScopeVerifier>of(
                (c,e,v) -> SourceScopeVerification.DENIED, (c,e,v) -> SourceScopeVerification.UNAVAILABLE,
                (c,e,v) -> null, (c,e,v) -> { throw new IllegalStateException("private"); })) {
            try (var in = input(SCOPE, event)) {
                var result = reason(orchestrator(verifier, VERSIONS::equals).evaluate(in, conflict));
                assertTrue(result == SOURCE_SCOPE_DENIED || result == SOURCE_SCOPE_UNAVAILABLE);
            }
        }
    }
}
