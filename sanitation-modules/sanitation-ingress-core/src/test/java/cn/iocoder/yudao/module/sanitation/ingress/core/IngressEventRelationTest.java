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

class IngressEventRelationTest {

    @Test
    void comparesIdentityAndOriginalSeparately() {
        var event = event("1", (byte) 7);
        var o = orchestrator();
        try (var in = input(SCOPE, event)) {
            assertEquals(IsolatedRelation.NO_REFERENCE, assertInstanceOf(IsolatedEvaluation.class,
                    o.evaluate(in, Optional.empty())).relation());
            assertEquals(IsolatedRelation.SAME_ORIGINAL, assertInstanceOf(IsolatedEvaluation.class,
                    o.evaluate(in, Optional.of(event("1", (byte) 7)))).relation());
            assertEquals(IDENTITY_CONFLICT, reason(o.evaluate(in, Optional.of(event("1", (byte) 8)))));
            assertEquals(IsolatedRelation.DIFFERENT_EVENT_ID, assertInstanceOf(IsolatedEvaluation.class,
                    o.evaluate(in, Optional.of(event("2", (byte) 7)))).relation());
        }
    }
}
