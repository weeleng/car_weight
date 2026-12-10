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

class IngressFailureClosedTest {

    @Test
    void invalidClosedAndRejectedInputsShortCircuit() {
        var calls = new AtomicInteger();
        var o = orchestrator(credential -> {
            calls.incrementAndGet();
            return new CredentialVerification(CredentialVerification.Status.REJECTED, null, null, null, null, null);
        }, (t,s) -> fail("Unreachable authorization"), (c,e,v) -> fail("Unreachable source"),
                v -> fail("Unreachable version policy"), LIMITS, CLOCK);
        assertEquals(INVALID_INPUT, reason(o.evaluate(null, Optional.empty())));
        try (var empty = new IngressInput(new byte[0], SCOPE, bytes("{"), bytes("{"), bytes("{"));
             var rejected = new IngressInput(new byte[]{8}, SCOPE, bytes("{"), bytes("{"), bytes("{"))) {
            assertEquals(INVALID_INPUT, reason(o.evaluate(empty, Optional.empty())));
            assertEquals(0, calls.get());
            assertEquals(AUTHENTICATION_REJECTED, reason(o.evaluate(rejected, Optional.empty())));
            rejected.close();
            assertEquals(INPUT_CLOSED, reason(o.evaluate(rejected, Optional.empty())));
            assertEquals(1, calls.get());
        }
    }

    @Test
    void authenticationErrorsNullAndExpiryDoNotDecode() {
        for (CredentialVerifier verifier : List.<CredentialVerifier>of(input -> null,
                input -> { throw new IllegalStateException("private"); },
                input -> new CredentialVerification(CredentialVerification.Status.VERIFIED, TERMINAL, TENANT,
                        new CredentialRef("ref"), NOW.minusSeconds(1), NOW))) {
            try (var in = new IngressInput(new byte[]{7}, SCOPE, bytes("{"), bytes("{"), bytes("{"))) {
                var o = orchestrator(verifier, (t,s) -> fail("Unreachable authorization"),
                        (c,e,v) -> fail("Unreachable source"), v -> fail("Unreachable policy"), LIMITS, CLOCK);
                var result = reason(o.evaluate(in, Optional.empty()));
                assertTrue(result == AUTHENTICATION_REJECTED || result == AUTHENTICATION_UNAVAILABLE);
            }
        }
    }
}
