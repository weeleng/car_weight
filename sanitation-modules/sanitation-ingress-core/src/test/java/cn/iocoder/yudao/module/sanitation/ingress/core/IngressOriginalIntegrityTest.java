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

class IngressOriginalIntegrityTest {

    @Test
    void malformedPayloadsStopBeforeAuthorization() {
        var event = event("1", (byte) 1);
        var goodId = CODEC.write(event.identity());
        var goodOriginal = CODEC.write(new OriginalPayload(event.original(), event.digest()));
        var o = orchestrator(ignored -> credentials(TERMINAL, TENANT), (t, s) -> fail("Unreachable authorization"),
                (c, e, v) -> fail("Unreachable source"), VERSIONS::equals, LIMITS, CLOCK);
        for (byte[] malformed : List.of(new byte[]{(byte) 0x80}, bytes("[]"), bytes("{"),
                bytes("{\"original\":\"AQ==\",\"original\":\"AQ==\"}"),
                bytes(new String(goodOriginal, java.nio.charset.StandardCharsets.UTF_8) + "{}"),
                bytes("{\"original\":\"AQ==\",\"digest\":\"bad\"}"),
                bytes("{\"original\":\"!\",\"digest\":\"" + event.digest().hex() + "\"}"),
                bytes("{\"original\":\"Ag==\",\"digest\":\"" + event.digest().hex() + "\"}"))) {
            try (var in = new IngressInput(new byte[]{7}, SCOPE, CODEC.write(VERSIONS), goodId, malformed)) {
                rejected(INVALID_FOUNDATION_JSON, o.evaluate(in, Optional.empty()));
            }
        }
        try (var in = new IngressInput(new byte[]{7}, SCOPE, CODEC.write(VERSIONS),
                bytes(new String(goodId, java.nio.charset.StandardCharsets.UTF_8).replace("fixture-source", "invalid space")), goodOriginal)) {
            rejected(INVALID_FOUNDATION_JSON, o.evaluate(in, Optional.empty()));
        }
    }

    @Test
    void decodedOriginalLimitAndByteFidelity() {
        var event = event("1", (byte) 0, (byte) 0xff);
        var restricted = orchestrator(ignored -> credentials(TERMINAL, TENANT), (t, s) -> fail("Unreachable authorization"),
                (c, e, v) -> fail("Unreachable source"), VERSIONS::equals, new IngressLimits(256, 4096, 1, 16384), CLOCK);
        try (var in = input(SCOPE, event)) {
            rejected(INPUT_LIMIT_EXCEEDED, restricted.evaluate(in, Optional.empty()));
            assertInstanceOf(IsolatedEvaluation.class, orchestrator((context, actual, versions) -> {
                assertArrayEquals(new byte[]{0, (byte) 0xff}, actual.original().copyBytes());
                assertEquals(event, actual);
                return SourceScopeVerification.MATCHED;
            }, VERSIONS::equals).evaluate(in, Optional.empty()));
            var exact = orchestrator(c -> credentials(TERMINAL, TENANT), (t,s) -> authorization(s),
                    (c,e,v) -> SourceScopeVerification.MATCHED, VERSIONS::equals,
                    new IngressLimits(256, 4096, 2, 16384), CLOCK);
            assertEquals(IsolatedRelation.NO_REFERENCE,
                    assertInstanceOf(IsolatedEvaluation.class, exact.evaluate(in, Optional.empty())).relation());
        }
    }

    @Test
    void rejectsDuplicateOriginalWithCorrectDigestAndAcceptsSingleFieldControl() {
        var event = event("1", (byte) 1);
        String valid = "{\"original\":\"AQ==\",\"digest\":\"" + event.digest().hex() + "\"}";
        String duplicate = "{\"original\":\"AQ==\"," + valid.substring(1);
        var calls = new AtomicInteger();
        var o = orchestrator(c -> credentials(TERMINAL, TENANT), (t,s) -> {
            calls.incrementAndGet();
            return authorization(s);
        }, (c,e,v) -> {
            calls.incrementAndGet();
            assertEquals(event, e);
            return SourceScopeVerification.MATCHED;
        }, VERSIONS::equals, LIMITS, CLOCK);
        try (var invalid = new IngressInput(new byte[]{7}, SCOPE, CODEC.write(VERSIONS),
                     CODEC.write(event.identity()), bytes(duplicate));
             var control = new IngressInput(new byte[]{7}, SCOPE, CODEC.write(VERSIONS),
                     CODEC.write(event.identity()), bytes(valid))) {
            rejected(INVALID_FOUNDATION_JSON, o.evaluate(invalid, Optional.empty()));
            assertEquals(0, calls.get());
            assertEquals(IsolatedRelation.NO_REFERENCE,
                    assertInstanceOf(IsolatedEvaluation.class, o.evaluate(control, Optional.empty())).relation());
            assertEquals(2, calls.get());
        }
    }
}
