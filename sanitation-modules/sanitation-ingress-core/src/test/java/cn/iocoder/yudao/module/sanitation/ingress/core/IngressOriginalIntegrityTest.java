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
                bytes("{\"original\":\"!\",\"digest\":\"" + event.digest().hex() + "\"}"),
                bytes("{\"original\":\"Ag==\",\"digest\":\"" + event.digest().hex() + "\"}"))) {
            try (var in = new IngressInput(new byte[]{7}, SCOPE, CODEC.write(VERSIONS), goodId, malformed)) {
                assertEquals(INVALID_FOUNDATION_JSON, reason(o.evaluate(in, Optional.empty())));
            }
        }
        try (var in = new IngressInput(new byte[]{7}, SCOPE, CODEC.write(VERSIONS),
                bytes(new String(goodId, java.nio.charset.StandardCharsets.UTF_8).replace("fixture-source", "invalid space")), goodOriginal)) {
            assertEquals(INVALID_FOUNDATION_JSON, reason(o.evaluate(in, Optional.empty())));
        }
    }

    @Test
    void decodedOriginalLimitAndByteFidelity() {
        var event = event("1", (byte) 0, (byte) 0xff);
        var restricted = orchestrator(ignored -> credentials(TERMINAL, TENANT), (t, s) -> fail("Unreachable authorization"),
                (c, e, v) -> fail("Unreachable source"), VERSIONS::equals, new IngressLimits(256, 4096, 1, 16384), CLOCK);
        try (var in = input(SCOPE, event)) {
            assertEquals(INPUT_LIMIT_EXCEEDED, reason(restricted.evaluate(in, Optional.empty())));
            assertInstanceOf(IsolatedEvaluation.class, orchestrator((context, actual, versions) -> {
                assertArrayEquals(new byte[]{0, (byte) 0xff}, actual.original().copyBytes());
                assertEquals(event, actual);
                return SourceScopeVerification.MATCHED;
            }, VERSIONS::equals).evaluate(in, Optional.empty()));
        }
    }
}
