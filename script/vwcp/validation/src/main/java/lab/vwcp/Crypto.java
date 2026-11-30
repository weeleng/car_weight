package lab.vwcp;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

final class Crypto {
    static byte[] ascii(String text) { return text.getBytes(StandardCharsets.US_ASCII); }

    static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException(failure);
        }
    }

    static byte[] hmac(byte[] key, byte[]... data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            for (byte[] item : data) mac.update(item);
            return mac.doFinal();
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException(failure);
        }
    }

    static byte[] directionKey(byte[] psk, byte[] transcript, int direction) {
        byte[] extract = hmac(sha256(transcript), psk);
        return hmac(extract, ascii("VWCP-LAB-LINK-1"), new byte[]{(byte) direction, 1});
    }

    static KeyPair keys(String suite) throws GeneralSecurityException {
        if (suite.equals("Ed25519")) return KeyPairGenerator.getInstance(suite).generateKeyPair();
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        return generator.generateKeyPair();
    }

    static byte[] sign(String suite, PrivateKey key, byte[] domain, byte[] bytes)
            throws GeneralSecurityException {
        Signature signature = Signature.getInstance(suite);
        signature.initSign(key);
        signature.update(domain);
        signature.update(bytes);
        return signature.sign();
    }

    static boolean verify(String suite, PublicKey key, byte[] domain, byte[] bytes, byte[] value)
            throws GeneralSecurityException {
        Signature signature = Signature.getInstance(suite);
        signature.initVerify(key);
        signature.update(domain);
        signature.update(bytes);
        try {
            return signature.verify(value);
        } catch (java.security.SignatureException malformed) {
            return false;
        }
    }
}
