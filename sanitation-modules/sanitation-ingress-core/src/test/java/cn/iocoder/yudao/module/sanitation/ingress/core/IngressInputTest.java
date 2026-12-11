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

    @Test
    void copiesIndependentArraysAndClearsOnlyOwnedCredential() throws ReflectiveOperationException {
        byte[] credential = {7}, versions = {1}, identity = {2}, original = {3};
        try (var input = new IngressInput(credential, null, versions, identity, original)) {
            var field = IngressInput.class.getDeclaredField("credential");
            field.setAccessible(true);
            var owned = (byte[]) field.get(input);
            assertNotSame(credential, owned);
            credential[0] = 8;
            versions[0] = identity[0] = original[0] = 9;
            assertArrayEquals(new byte[]{1}, input.versions());
            assertArrayEquals(new byte[]{2}, input.identity());
            assertArrayEquals(new byte[]{3}, input.original());
            input.versions()[0] = 9;
            input.identity()[0] = 9;
            input.original()[0] = 9;
            assertArrayEquals(new byte[]{1}, input.versions());
            assertArrayEquals(new byte[]{2}, input.identity());
            assertArrayEquals(new byte[]{3}, input.original());
            try (var copy = input.openCredential()) {
                assertArrayEquals(new byte[]{7}, copy.copyBytes());
                copy.close();
                assertArrayEquals(new byte[]{7}, owned);
            }
            input.close();
            assertArrayEquals(new byte[]{0}, owned);
            input.close();
            assertArrayEquals(new byte[]{0}, owned);
            assertArrayEquals(new byte[]{8}, credential);
        }
    }
}
