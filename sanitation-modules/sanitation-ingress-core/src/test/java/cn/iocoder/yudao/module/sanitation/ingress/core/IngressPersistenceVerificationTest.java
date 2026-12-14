package cn.iocoder.yudao.module.sanitation.ingress.core;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static cn.iocoder.yudao.module.sanitation.ingress.core.IngressTestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class IngressPersistenceVerificationTest {
    @Test
    void historicalEvaluationDoesNotIssueTrustedPersistenceEvent() {
        var orchestrator = orchestrator();
        try (var request = input(SCOPE, event("1", (byte) 7))) {
            assertInstanceOf(IsolatedEvaluation.class, orchestrator.evaluate(request, Optional.empty()));
            var persistence = orchestrator.verifyForPersistence(request);
            assertTrue(persistence.event().isEmpty());
            assertInstanceOf(IngressUnavailable.class, persistence.refusal().orElseThrow());
        }
    }
}
