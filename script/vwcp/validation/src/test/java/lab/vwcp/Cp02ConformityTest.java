package lab.vwcp;

import java.util.Arrays;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Representative candidate application checks after decoding, scoped to the host fixture. */
class Cp02ConformityTest {
    private enum State { HANDSHAKE, ESTABLISHED, INVALID }
    private enum Role { BOARD, TERMINAL }

    @Test
    void hmacSha256MatchesRfc4231CaseOne() {
        byte[] key = new byte[20];
        Arrays.fill(key, (byte) 0x0b);
        assertEquals("b0344c61d8db38535ca8afceaf0bf12b881dc200c9833da726e9376c2e32cff7",
                HexFormat.of().formatHex(Crypto.hmac(key, Crypto.ascii("Hi There"))));
    }

    @Test
    void unauthenticatedBusinessConfigurationAndReceiptAreRejected() {
        for (int type : new int[]{0x11, 0x41, 0x31}) {
            var frame = new Wire.Frame(type, 0, 1, WireTest.id(0), 0, 0,
                    -1, 0, WireTest.id(0), new byte[]{1});
            assertThrows(IllegalArgumentException.class, () -> Wire.encode(frame, null));
        }
    }

    @Test
    void decodedEventRequiresStateDirectionIdentityAndAnIndependentSeal() throws Exception {
        var key = Crypto.keys("Ed25519");
        var id = new Ledger.Identity(WireTest.id(8), WireTest.id(1), 3, 7);
        var event = Handoff.Event.seal(id, 0, 0, 1, new byte[]{1, 2}, key);
        var session = WireTest.session();
        byte[] bytes = event.envelope();
        var valid = decode(0x11, 3, 7, bytes, session);
        assertTrue(eventAllowed(valid, State.ESTABLISHED, Role.BOARD, event));
        assertFalse(eventAllowed(valid, State.HANDSHAKE, Role.BOARD, event));
        assertFalse(eventAllowed(valid, State.INVALID, Role.BOARD, event));
        assertFalse(eventAllowed(valid, State.ESTABLISHED, Role.TERMINAL, event));
        assertFalse(eventAllowed(decode(0x11, 3, 8, bytes, session),
                State.ESTABLISHED, Role.BOARD, event));
        assertFalse(eventAllowed(decode(0x11, 3, 7, new byte[0], session),
                State.ESTABLISHED, Role.BOARD, event));
        assertFalse(eventAllowed(decode(0x11, 3, 7, Arrays.copyOf(bytes, 63), session),
                State.ESTABLISHED, Role.BOARD, event));
        var alteredOriginal = event.original().clone();
        alteredOriginal[alteredOriginal.length - 1] ^= 1;
        var altered = new Handoff.Event(id, alteredOriginal, event.sealed());
        var authenticated = decode(0x11, 3, 7, altered.envelope(), session);
        assertTrue(eventAllowed(authenticated, State.ESTABLISHED, Role.BOARD, altered));
        assertFalse(altered.verifies(key.getPublic()));
    }

    @Test
    void controlAuthorizationIsDistinctFromAnAuthenticatedFrame() {
        var downlink = new Wire.Session(WireTest.secret(), 2, 7, WireTest.id(2));
        var write = decode(0x41, 0, 0, new byte[]{1}, downlink);
        assertTrue(configurationAllowed(write, Role.TERMINAL, true));
        assertFalse(configurationAllowed(write, Role.TERMINAL, false));
        assertFalse(configurationAllowed(write, Role.BOARD, true));
        assertFalse(configurationAllowed(decode(0x41, 3, 7, new byte[]{1}, downlink), Role.TERMINAL, true));
    }

    private static Wire.Frame decode(int type, long epoch, long seq, byte[] payload, Wire.Session session) {
        return Wire.decode(Wire.encode(new Wire.Frame(type, 0, 1, WireTest.id(1), epoch, seq,
                -1, session.version(), session.nonce(), payload), session), session);
    }

    // The fixture covers selected dispatch invariants. Per-type production schemas remain pending.
    private static boolean eventAllowed(Wire.Frame frame, State state, Role sender, Handoff.Event event) {
        return state == State.ESTABLISHED && sender == Role.BOARD && frame.type() == 0x11
                && Arrays.equals(frame.board(), event.id().board())
                && frame.epoch() == event.id().epoch() && frame.seq() == event.id().seq()
                && Arrays.equals(frame.payload(), event.envelope());
    }

    private static boolean configurationAllowed(Wire.Frame frame, Role sender, boolean mayWrite) {
        return sender == Role.TERMINAL && mayWrite && frame.type() == 0x41
                && frame.epoch() == 0 && frame.seq() == 0;
    }
}
