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
        rejected(INVALID_INPUT, o.evaluate(null, Optional.empty()));
        try (var empty = new IngressInput(new byte[0], SCOPE, bytes("{"), bytes("{"), bytes("{"));
             var rejected = new IngressInput(new byte[]{8}, SCOPE, bytes("{"), bytes("{"), bytes("{"))) {
            rejected(INVALID_INPUT, o.evaluate(empty, Optional.empty()));
            assertEquals(0, calls.get());
            rejected(AUTHENTICATION_REJECTED, o.evaluate(rejected, Optional.empty()));
            rejected.close();
            rejected(INPUT_CLOSED, o.evaluate(rejected, Optional.empty()));
            assertEquals(1, calls.get());
        }
    }

    @Test
    void authenticationErrorsNullAndExpiryDoNotDecode() {

        for (boolean validJson : List.of(false, true)) {
            verifyAuthenticationFailure(input -> null, AUTHENTICATION_UNAVAILABLE, validJson);
            verifyAuthenticationFailure(input -> { throw new IllegalStateException("synthetic"); },
                    AUTHENTICATION_UNAVAILABLE, validJson);
            verifyAuthenticationFailure(input -> new CredentialVerification(CredentialVerification.Status.VERIFIED,
                    TERMINAL, TENANT, new CredentialRef("ref"), NOW.minusSeconds(1), NOW),
                    AUTHENTICATION_REJECTED, validJson);
            verifyAuthenticationFailure(input -> new CredentialVerification(CredentialVerification.Status.VERIFIED,
                    null, TENANT, new CredentialRef("ref"), NOW, NOW.plusSeconds(1)),
                    AUTHENTICATION_UNAVAILABLE, validJson);
        }
    }

    private void verifyAuthenticationFailure(CredentialVerifier verifier, IngressRejectionReason expected,
                                             boolean validJson) {
        var calls = new AtomicInteger();
        var o = orchestrator(credential -> {
            calls.incrementAndGet();
            return verifier.verify(credential);
        }, (t,s) -> fail("Unreachable authorization"), (c,e,v) -> fail("Unreachable source"),
                v -> fail("Unreachable policy"), LIMITS, CLOCK);
        try (var in = validJson ? input(SCOPE, event("1", (byte) 7))
                : new IngressInput(new byte[]{7}, SCOPE, bytes("{"), bytes("{"), bytes("{"))) {
            var result = o.evaluate(in, Optional.empty());
            if (expected == AUTHENTICATION_REJECTED) {
                rejected(expected, result);
            } else {
                unavailable(expected, result);
            }
            assertEquals(1, calls.get());
        }
    }
}
