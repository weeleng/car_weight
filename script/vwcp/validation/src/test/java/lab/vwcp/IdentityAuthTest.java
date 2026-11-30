package lab.vwcp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static lab.vwcp.WireTest.id;
import static org.junit.jupiter.api.Assertions.*;

class IdentityAuthTest {
    @TempDir Path temp;

    @ParameterizedTest
    @ValueSource(ints = {1, 64, 256, 1024, 4096})
    void persistentRangesAfterRealProcessExit(int block) throws Exception {
        Path state = temp.resolve("store");
        Path anchor = temp.resolve("trusted");
        Ledger.provision(state, anchor, 7, 0);
        assertEquals(97, process("allocate", state, anchor, block));
        assertEquals(block + 1L, new Ledger(state, anchor, block).allocate());
    }

    @Test
    void persistedOriginalAndReceiptSurviveProcessExit() throws Exception {
        Path state = temp.resolve("store");
        Path anchor = temp.resolve("trusted");
        Ledger.provision(state, anchor, 7, 0);
        assertEquals(97, process("original", state, anchor, 64));
        try (Nor nor = new Nor(state.resolve("nor"), 4)) {
            assertEquals(1, nor.scan().rows().size());
            assertArrayEquals(new byte[]{1, 2, 3}, nor.scan().rows().get(0).raw());
        }
        assertEquals(65, new Ledger(state, anchor, 64).allocate());
    }

    @Test
    void interruptedReservationAndLostMetadataStopIssuing() throws Exception {
        Path state = temp.resolve("store");
        Path anchor = temp.resolve("trusted");
        Ledger.provision(state, anchor, 7, 0);
        byte[] before = Files.readAllBytes(state.resolve("a"));
        assertEquals(97, process("before", state, anchor, 64));
        assertArrayEquals(before, Files.readAllBytes(state.resolve("b")));
        assertEquals(1, new Ledger(state, anchor, 64).allocate());
        Files.write(state.resolve("a"), new byte[]{0});
        assertEquals(65, new Ledger(state, anchor, 64).allocate());
        Files.write(state.resolve("a"), before);
        Files.write(state.resolve("b"), before);
        assertThrows(IOException.class, () -> new Ledger(state, anchor, 64));
        Files.delete(state.resolve("a"));
        Files.delete(state.resolve("b"));
        assertThrows(IOException.class, () -> new Ledger(state, anchor, 64));
    }

    @Test
    void fullOldImageIsAcceptedWithoutIndependentCounterAndRejectedWithIt() throws Exception {
        Path state = temp.resolve("store");
        Path anchor = temp.resolve("trusted");
        Ledger.provision(state, anchor, 7, 0);
        byte[] old = Files.readAllBytes(state.resolve("a"));
        long previous = new Ledger(state, anchor, 64).allocate();
        Files.write(state.resolve("a"), old);
        Files.write(state.resolve("b"), old);
        assertThrows(IOException.class, () -> new Ledger(state, anchor, 64));
        // Retained counterexample: a correct CRC on an old image does not prevent identity reuse.
        assertEquals(previous, new Ledger(state, null, 64).allocate());
        Ledger.provision(state, anchor, 8, 0);
        assertNotEquals(new Ledger.Identity(id(1), id(2), 7, previous).key(),
                new Ledger.Identity(id(1), id(2), 8, new Ledger(state, anchor, 1).allocate()).key());
    }

    @Test
    void concurrentAllocationUnsignedBoundaryAndExhaustion() throws Exception {
        Path state = temp.resolve("store");
        Ledger.provision(state, null, 7, Long.MAX_VALUE - 1);
        Ledger ledger = new Ledger(state, null, 64);
        var pool = Executors.newFixedThreadPool(4);
        try {
            var calls = java.util.stream.IntStream.range(0, 128).mapToObj(i ->
                    (java.util.concurrent.Callable<Long>) ledger::allocate).toList();
            var issued = new HashSet<Long>();
            for (var result : pool.invokeAll(calls)) assertTrue(issued.add(result.get()));
            assertTrue(issued.contains(Long.MAX_VALUE));
            assertTrue(issued.contains(Long.MIN_VALUE));
            assertEquals(2, ledger.reservations());
        } finally {
            pool.shutdownNow();
        }
        Ledger.provision(state, null, 8, -3);
        Ledger last = new Ledger(state, null, 4096);
        assertEquals(-2, last.allocate());
        assertThrows(IOException.class, last::allocate);
        assertThrows(IOException.class, new Ledger(state, null, 1)::allocate);
    }

    @Test
    void deviceRotationRevocationAndTrustedHistoryRemainTenantScoped() throws Exception {
        var grants = new Grants();
        var old = Crypto.keys("Ed25519");
        var next = Crypto.keys("Ed25519");
        grants.register(id(1), id(2), 7, "old-tenant", old.getPublic());
        var first = Handoff.Event.seal(new Ledger.Identity(id(1), id(2), 8, 1), 10, 1, 1, new byte[]{1}, old);
        var late = Handoff.Event.seal(new Ledger.Identity(id(1), id(2), 8, 2), 9, 1, 1, new byte[]{2}, old);
        assertTrue(grants.authorized(first, 7, "old-tenant"));
        assertFalse(grants.authorized(first, 7, "new-tenant"));
        assertFalse(grants.authorized(first, 8, "old-tenant"));
        grants.recordTrustedHistory(first, 7, "old-tenant");
        grants.revoke(id(1), id(2), 7);
        grants.register(id(1), id(2), 8, "new-tenant", next.getPublic());
        assertTrue(grants.authorized(first, 7, "old-tenant"));
        assertFalse(grants.authorized(first, 7, "new-tenant"));
        assertFalse(grants.authorized(late, 7, "old-tenant"));
        assertThrows(IllegalArgumentException.class, () -> grants.recordTrustedHistory(late, 7, "old-tenant"));
        var unknown = Handoff.Event.seal(new Ledger.Identity(id(3), id(2), 8, 3), 10, 1, 1,
                new byte[]{1}, next);
        assertFalse(grants.authorized(unknown, 8, "new-tenant"));
        var rotated = Handoff.Event.seal(new Ledger.Identity(id(1), id(2), 8, 3), 8, 1, 1, new byte[]{3}, next);
        assertTrue(grants.authorized(rotated, 8, "new-tenant"));
        var resigned = Handoff.Event.seal(first.id(), 10, 1, 1, new byte[]{1}, next);
        assertFalse(grants.authorized(resigned, 8, "new-tenant"));
        assertNotEquals(first.id().key(), rotated.id().key());
    }

    private int process(String stage, Path state, Path anchor, int block) throws Exception {
        var child = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"), Crash.class.getName(), stage,
                state.toString(), anchor.toString(), Integer.toString(block)).inheritIO().start();
        try {
            assertTrue(child.waitFor(20, TimeUnit.SECONDS));
            return child.exitValue();
        } finally {
            child.destroyForcibly();
        }
    }

    public static class Crash {
        public static void main(String[] args) throws Exception {
            Path state = Path.of(args[1]);
            Ledger ledger = new Ledger(state, Path.of(args[2]), Integer.parseInt(args[3]));
            if (!args[0].equals("before")) {
                long seq = ledger.allocate();
                if (args[0].equals("original")) {
                    try (Nor nor = new Nor(state.resolve("nor"), 4)) {
                        nor.append(seq, new byte[]{1, 2, 3}, new byte[64], true);
                        Runtime.getRuntime().halt(97);
                    }
                }
            }
            Runtime.getRuntime().halt(97);
        }
    }

    private Handshake.Offer offer(byte[] challenge, int role, int version, int capabilities) {
        return new Handshake.Offer(id(1), id(2), challenge, WireTest.secret(), 1, role,
                version, 0, 1, capabilities, 7);
    }

    @Test
    void handshakeReplayRolesDowngradeCapabilitiesAndDirections() {
        byte[] psk = WireTest.secret();
        Handshake handshake = new Handshake(psk, 7);
        var valid = offer(handshake.challenge(), 2, 1, 5);
        byte[] reply = Handshake.response(psk, valid);
        Wire.Session session = handshake.establish(valid, reply, 1);
        assertThrows(IllegalArgumentException.class, () -> handshake.establish(valid, reply, 1));
        var role = offer(handshake.challenge(), 1, 1, 5);
        assertThrows(IllegalArgumentException.class, () -> handshake.establish(role, Handshake.response(psk, role), 1));
        var old = offer(handshake.challenge(), 2, 0, 5);
        assertThrows(IllegalArgumentException.class, () -> handshake.establish(old, Handshake.response(psk, old), 1));
        var original = offer(handshake.challenge(), 2, 1, 5);
        var tampered = new Handshake.Offer(original.board(), original.terminal(), original.boardRandom(),
                original.terminalRandom(), 1, 2, 1, 0, 1, 1, 7);
        assertThrows(IllegalArgumentException.class,
                () -> handshake.establish(tampered, Handshake.response(psk, original), 1));
        assertFalse(Arrays.equals(session.key(), Crypto.directionKey(psk, valid.bytes(), 2)));
        assertThrows(IllegalArgumentException.class, () -> Wire.decode(WireTest.frame(session, 1, 256),
                new Wire.Session(session.key(), 2, 7, session.nonce())));
        assertThrows(IllegalArgumentException.class, () -> Wire.decode(WireTest.frame(session, 1, 256),
                new Wire.Session(WireTest.secret(), 1, 7, session.nonce())));
        assertThrows(IllegalArgumentException.class, () -> Wire.decode(WireTest.frame(session, 1, 256),
                new Wire.Session(session.key(), 1, 6, session.nonce())));
    }

    @Test
    void independentEventSealCannotBeReplacedBySessionOrAuthorityKey() throws Exception {
        var board = Crypto.keys("Ed25519");
        var issuer = Crypto.keys("Ed25519");
        var identity = new Ledger.Identity(id(3), id(1), 7, 1);
        var event = Handoff.Event.seal(identity, -1, 0, 1, new byte[]{1}, board);
        var raw = event.original().clone();
        raw[49] ^= 1;
        assertFalse(new Handoff.Event(identity, raw, event.sealed()).verifies(board.getPublic()));
        assertTrue(event.verifies(board.getPublic()));
        assertFalse(event.verifies(issuer.getPublic()));
        assertNotEquals(identity.key(), new Ledger.Identity(id(3), id(2), 7, 1).key());

        for (String suite : List.of("Ed25519", "SHA256withECDSAinP1363Format", "SHA256withECDSA")) {
            var key = Crypto.keys(suite.equals("Ed25519") ? suite : "EC");
            byte[] signature = Crypto.sign(suite, key.getPrivate(), Crypto.ascii("lab-sign"), raw);
            assertEquals(suite.equals("SHA256withECDSA") ? 0x30 : 64,
                    suite.equals("SHA256withECDSA") ? signature[0] & 255 : signature.length);
            assertTrue(Crypto.verify(suite, key.getPublic(), Crypto.ascii("lab-sign"), raw, signature));
            assertFalse(Crypto.verify(suite, key.getPublic(), Crypto.ascii("wrong-domain"), raw, signature));
        }
    }
}
