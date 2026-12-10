package cn.iocoder.yudao.module.sanitation.ingress.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IngressInputTest {
    @Test
    void ownsCopiesAndRejectsAccessAfterClose() {
        byte[] source = {7, 9};
        try (var input = new IngressInput(source, null, source, source, source)) {
            source[0] = 0;
            try (var credential = input.openCredential()) {
                assertArrayEquals(new byte[]{7, 9}, credential.copyBytes());
            }
            input.versions()[0] = 0;
            for (byte[] json : new byte[][]{input.versions(), input.identity(), input.original()}) {
                assertArrayEquals(new byte[]{7, 9}, json);
            }
            assertEquals("IngressInput[redacted]", input.toString());
            assertFalse(input.complete());
            input.close();
            input.close();
            assertTrue(input.closed());
            assertThrows(IllegalStateException.class, input::openCredential);
            assertArrayEquals(new byte[]{0, 9}, source);
        }
    }
}
