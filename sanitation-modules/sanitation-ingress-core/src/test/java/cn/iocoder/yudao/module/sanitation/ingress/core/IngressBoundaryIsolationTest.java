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

class IngressBoundaryIsolationTest {

    @Test
    void resultTypesExposeNoTrustedContextOrPersistenceSurface() {
        assertTrue(IngressResult.class.isSealed());
        assertEquals(java.util.Set.of(IsolatedEvaluation.class, IngressRejected.class, IngressUnavailable.class),
                java.util.Set.of(IngressResult.class.getPermittedSubclasses()));
        assertPublicSignature(IsolatedEvaluation.class, "relation", IsolatedRelation.class);
        assertPublicSignature(IngressRejected.class, "reason", IngressRejectionReason.class);
        assertPublicSignature(IngressUnavailable.class, "reason", IngressRejectionReason.class);
        for (var type : IngressResult.class.getPermittedSubclasses()) {
            assertTrue(java.lang.reflect.Modifier.isFinal(type.getModifiers()));
            assertEquals(0, type.getConstructors().length);
            for (var field : type.getDeclaredFields()) {
                assertTrue(field.getType() == IsolatedRelation.class || field.getType() == IngressRejectionReason.class);
            }
        }
        for (var method : IngressInput.class.getMethods()) {
            assertNotEquals(byte[].class, method.getReturnType());
            assertNotEquals(UntrustedCredential.class, method.getReturnType());
        }
    }

    private void assertPublicSignature(Class<?> type, String name, Class<?> resultType) {
        var publicMethods = java.util.Arrays.stream(type.getDeclaredMethods())
                .filter(method -> java.lang.reflect.Modifier.isPublic(method.getModifiers())).toList();
        assertEquals(1, publicMethods.size(), type.getName());
        var method = publicMethods.get(0);
        assertEquals(name, method.getName());
        assertEquals(resultType, method.getReturnType());
        assertEquals(0, method.getParameterCount());
    }
}
