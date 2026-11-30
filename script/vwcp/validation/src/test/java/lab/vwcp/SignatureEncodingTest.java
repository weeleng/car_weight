package lab.vwcp;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SignatureEncodingTest {
    private static final BigInteger ORDER = new BigInteger(
            "FFFFFFFF00000000FFFFFFFFFFFFFFFFBCE6FAADA7179E84F3B9CAC2FC632551", 16);

    private static byte[] toDer(byte[] p1363) {
        Wire.require(p1363.length == 64, "P1363_LENGTH");
        byte[] r = component(p1363, 0), s = component(p1363, 32);
        return ByteBuffer.allocate(r.length + s.length + 6).put((byte) 48)
                .put((byte) (r.length + s.length + 4)).put((byte) 2).put((byte) r.length).put(r)
                .put((byte) 2).put((byte) s.length).put(s).array();
    }

    private static byte[] component(byte[] bytes, int at) {
        BigInteger integer = new BigInteger(1, Arrays.copyOfRange(bytes, at, at + 32));
        Wire.require(integer.signum() > 0 && integer.compareTo(ORDER) < 0, "OUT_OF_ORDER");
        return integer.toByteArray();
    }

    private static byte[] fromDer(byte[] der) {
        Wire.require(der.length >= 8 && der.length <= 72 && der[0] == 48 && der[1] == der.length - 2, "DER_SEQ");
        var buffer = ByteBuffer.wrap(der).position(2);
        byte[] result = new byte[64];
        for (int at : new int[]{0, 32}) {
            Wire.require(buffer.remaining() >= 3 && buffer.get() == 2, "DER_INT");
            int length = buffer.get() & 255;
            Wire.require(length >= 1 && length <= 33 && length <= buffer.remaining(), "DER_LENGTH");
            byte[] component = new byte[length];
            buffer.get(component);
            var number = new BigInteger(component);
            Wire.require(number.signum() > 0 && number.compareTo(ORDER) < 0
                    && Arrays.equals(component, number.toByteArray()), "DER_VALUE");
            int n = Math.min(length, 32);
            System.arraycopy(component, length - n, result, at + 32 - n, n);
        }
        Wire.require(!buffer.hasRemaining(), "DER_TRAILING");
        return result;
    }

    @Test
    void bothIndependentJcaEncodingsVerifyAfterStrictConversion() throws Exception {
        String fixed = "SHA256withECDSAinP1363Format", der = "SHA256withECDSA";
        var key = Crypto.keys("EC");
        byte[] domain = Crypto.ascii("LAB"), data = Crypto.ascii("fixture");
        byte[] derSignature = Crypto.sign(der, key.getPrivate(), domain, data);
        byte[] fixedSignature = Crypto.sign(fixed, key.getPrivate(), domain, data);
        assertArrayEquals(derSignature, toDer(fromDer(derSignature)));
        assertArrayEquals(fixedSignature, fromDer(toDer(fixedSignature)));
        assertTrue(Crypto.verify(der, key.getPublic(), domain, data, toDer(fixedSignature)));
        assertTrue(Crypto.verify(fixed, key.getPublic(), domain, data, fromDer(derSignature)));
        assertFalse(Crypto.verify(fixed, key.getPublic(), domain, data, derSignature));
    }

    @Test
    void nonMinimalNegativeZeroOutOfOrderAndTrailingValuesRejected() {
        var hex = java.util.HexFormat.of();
        for (String invalid : new String[]{"300702020001020101", "3006020180020101", "3006020100020101",
                "300702010102010100", "308106020101020101"}) {
            assertThrows(IllegalArgumentException.class, () -> fromDer(hex.parseHex(invalid)));
        }
        byte[] outOfRange = new byte[64];
        System.arraycopy(ORDER.toByteArray(), 1, outOfRange, 0, 32);
        outOfRange[63] = 1;
        assertThrows(IllegalArgumentException.class, () -> toDer(outOfRange));
    }
}
