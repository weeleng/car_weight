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
                assertEquals(TERMINAL, context.terminal().terminal());
                assertEquals(TENANT, context.terminal().tenant());
                assertArrayEquals(new byte[]{7}, actual.original().copyBytes());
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

        verifySourceFailure(event, conflict, (c,e,v) -> SourceScopeVerification.DENIED, SOURCE_SCOPE_DENIED);
        verifySourceFailure(event, conflict, (c,e,v) -> SourceScopeVerification.UNAVAILABLE, SOURCE_SCOPE_UNAVAILABLE);
        verifySourceFailure(event, conflict, (c,e,v) -> null, SOURCE_SCOPE_UNAVAILABLE);
        verifySourceFailure(event, conflict, (c,e,v) -> { throw new IllegalStateException("synthetic"); },
                SOURCE_SCOPE_UNAVAILABLE);
    }

    private void verifySourceFailure(SourceEventOriginal event, Optional<SourceEventOriginal> conflict,
                                     SourceScopeVerifier verifier, IngressRejectionReason expected) {
        var calls = new AtomicInteger();
        try (var in = input(SCOPE, event)) {
            var result = orchestrator((c,e,v) -> {
                calls.incrementAndGet();
                return verifier.verify(c,e,v);
            }, VERSIONS::equals).evaluate(in, conflict);
            if (expected == SOURCE_SCOPE_DENIED) {
                rejected(expected, result);
            } else {
                unavailable(expected, result);
            }
            assertEquals(1, calls.get());
        }
    }
}
