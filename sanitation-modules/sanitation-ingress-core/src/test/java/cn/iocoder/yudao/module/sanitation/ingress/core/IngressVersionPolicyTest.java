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

class IngressVersionPolicyTest {

    @Test
    void versionPolicyIsExplicitAndStopsBeforeEventParsing() {
        var event = event("1", (byte) 1);
        try (var in = input(SCOPE, event)) {
            assertInstanceOf(IsolatedEvaluation.class, orchestrator().evaluate(in, Optional.empty()));
        }
        var unsupported = new ProtocolVersions(2, "fixture-message", "fixture-device");
        for (var mode : List.of(UNSUPPORTED_VERSION, VERSION_POLICY_UNAVAILABLE)) {
            try (var in = new IngressInput(new byte[]{7}, SCOPE, CODEC.write(unsupported), bytes("{"), bytes("{"))) {
                var o = orchestrator(c -> credentials(TERMINAL, TENANT), (t, scope) -> fail("Unreachable authorization"),
                        (c, e, v) -> fail("Unreachable source"), versions -> {
                            assertEquals(unsupported, versions);
                            if (mode == VERSION_POLICY_UNAVAILABLE) {
                                throw new IllegalStateException("synthetic");
                            }
                            return false;
                        }, LIMITS, CLOCK);
                var result = o.evaluate(in, Optional.empty());
                if (mode == UNSUPPORTED_VERSION) {
                    rejected(mode, result);
                } else {
                    unavailable(mode, result);
                }
            }
        }
    }
}
