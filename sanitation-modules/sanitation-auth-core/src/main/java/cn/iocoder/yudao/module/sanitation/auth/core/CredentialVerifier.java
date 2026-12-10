package cn.iocoder.yudao.module.sanitation.auth.core;

/** SPI installed by a trusted composition root. */
@FunctionalInterface
public interface CredentialVerifier {
    CredentialVerification verify(UntrustedCredential credential);
}
