package cn.iocoder.yudao.module.sanitation.auth.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IdentityCredentialTest {
    @Test
    void identityValuesAreRequiredAndSeparate() {
        assertEquals(new TerminalId("t"), new TerminalId("t"));
        assertThrows(IllegalArgumentException.class, () -> new TerminalId(null));
        assertThrows(IllegalArgumentException.class, () -> new TerminalId(" "));
        assertEquals("t", new TenantRef("t").value());
        assertThrows(IllegalArgumentException.class, () -> new TenantRef(""));
        assertNotEquals(new TerminalId("t"), new TenantRef("t"));
        assertEquals("r", new ResourceRef("r").value());
        assertThrows(IllegalArgumentException.class, () -> new ResourceRef(null));
        assertEquals("a", new ActionRef("a").value());
        assertThrows(IllegalArgumentException.class, () -> new ActionRef(""));
        assertEquals("ref", new CredentialRef("ref").value());
        assertThrows(IllegalArgumentException.class, () -> new CredentialRef(null));
        assertEquals(new AuthorizationVersion("v"), new AuthorizationVersion("v"));
        assertThrows(IllegalArgumentException.class, () -> new AuthorizationVersion(null));
    }

    @Test
    void credentialCopiesRedactsAndCloses() {
        assertThrows(IllegalArgumentException.class, () -> new UntrustedCredential(null));
        assertThrows(IllegalArgumentException.class, () -> new UntrustedCredential(new byte[0]));
        byte[] source = { 12 };
        var credential = new UntrustedCredential(source);
        try (credential) {
            source[0] = 7;
            byte[] copy = credential.copyBytes();
            assertArrayEquals(new byte[] {12}, copy);
            copy[0] = 9;
            assertArrayEquals(new byte[] {12}, credential.copyBytes());
            assertEquals("UntrustedCredential[redacted]", credential.toString());
        }
        credential.close();
        assertEquals("Credential input is closed",
                assertThrows(IllegalStateException.class, credential::copyBytes).getMessage());
    }
}
