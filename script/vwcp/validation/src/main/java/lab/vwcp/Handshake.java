package lab.vwcp;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

/** Single-challenge lab profile. Fields, roles and capability allocations are experimental. */
final class Handshake {
    record Offer(byte[] board, byte[] terminal, byte[] boardRandom, byte[] terminalRandom,
                 int boardRole, int terminalRole, int major, int minor, int minimumMajor,
                 int capabilities, int keyVersion) {
        byte[] bytes() {
            Wire.require(board.length == 16 && terminal.length == 16 && boardRandom.length == 32
                    && terminalRandom.length == 32 && !Wire.zero(boardRandom) && !Wire.zero(terminalRandom), "OFFER");
            return Wire.le(new byte[107]).put(board).put(terminal).put(boardRandom).put(terminalRandom)
                    .put((byte) boardRole).put((byte) terminalRole).put((byte) major).put((byte) minor)
                    .put((byte) minimumMajor).putInt(capabilities).putShort((short) keyVersion).array();
        }
    }

    private final SecureRandom random = new SecureRandom();
    private final byte[] psk;
    private final int version;
    private byte[] challenge;

    Handshake(byte[] psk, int version) {
        this.psk = psk.clone();
        this.version = version;
    }

    byte[] challenge() {
        challenge = new byte[32];
        random.nextBytes(challenge);
        return challenge.clone();
    }

    static byte[] response(byte[] psk, Offer offer) {
        return Crypto.hmac(psk, Crypto.ascii("VWCP-LAB-HANDSHAKE-1"), offer.bytes());
    }

    Wire.Session establish(Offer offer, byte[] response, int direction) {
        byte[] current = challenge;
        challenge = null;
        Wire.require(Arrays.equals(offer.boardRandom, current) && offer.boardRole == 1
                && (offer.terminalRole == 2 || offer.terminalRole == 3)
                && offer.major == 1 && offer.minor == 0 && offer.minimumMajor == 1
                && offer.keyVersion == version && (direction == 1 || direction == 2), "NEGOTIATION");
        Wire.require(MessageDigest.isEqual(response, response(psk, offer)), "HANDSHAKE_TAG");
        byte[] transcript = offer.bytes();
        return new Wire.Session(Crypto.directionKey(psk, transcript, direction), direction, version,
                Arrays.copyOf(Crypto.sha256(transcript), 16));
    }
}
