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
        assertEquals(3, IngressResult.class.getPermittedSubclasses().length);
        for (var type : IngressResult.class.getPermittedSubclasses()) {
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
}
