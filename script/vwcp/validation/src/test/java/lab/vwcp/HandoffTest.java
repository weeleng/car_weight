package lab.vwcp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static lab.vwcp.Handoff.State.*;
import static lab.vwcp.WireTest.id;
import static org.junit.jupiter.api.Assertions.*;

class HandoffTest {
    @TempDir Path root;
    private KeyPair boardKey;
    private Handoff.Issuer issuer;
    private Handoff.Trust trust;
    private final Handoff.Fault noFault = ignored -> {};
    private static final long NOW = 1_700_000_000_000L;

    @BeforeEach
    void setup() throws Exception {
        boardKey = Crypto.keys("Ed25519");
        issuer = new Handoff.Issuer(id(9), 7, Crypto.keys("Ed25519"));
        trust = new Handoff.Trust(id(9), Map.of(7, issuer.key().getPublic()));
    }

    private Handoff.Event event(long seq, int intentions, byte data) throws Exception {
        return Handoff.Event.seal(new Ledger.Identity(id(4), id(5), 8, seq), -1, 0, intentions,
                new byte[]{data, (byte) 0xaa, 0x55}, boardKey);
    }

    @ParameterizedTest
    @ValueSource(strings = {"original", "left", "right", "before-commit"})
    void partialLocalTransactionRollsBackAndCannotIssue(String point) throws Exception {
        Path db = root.resolve("t1.db");
        var event = event(1, 2, (byte) 0);
        try (var t1 = new Handoff.T1(db); var reader = new Handoff.T1(db)) {
            assertThrows(IllegalStateException.class, () -> t1.issue(event, issuer, NOW));
            assertThrows(SQLException.class, () -> t1.submit(event, boardKey.getPublic(), stage -> {
                assertNull(reader.readProof(event));
                assertThrows(IllegalStateException.class, () -> reader.issue(event, issuer, NOW));
                if (point.equals(stage)) throw new SQLException("rollback at " + stage);
            }));
            assertEquals(0, t1.count("original"));
            assertEquals(0, t1.count("outbox"));
            assertThrows(IllegalStateException.class, () -> t1.issue(event, issuer, NOW));
            assertEquals(SUCCESS_COMMITTED, t1.submit(event, boardKey.getPublic(), noFault));
            assertEquals(2, t1.count("outbox"));
        }
    }

    @Test
    void completeIntentSetRequiredEvenWhenOneRowRemains() throws Exception {
        var event = event(1, 2, (byte) 0);
        Path db = root.resolve("t1.db");
        try (var t1 = new Handoff.T1(db); var injector = DriverManager.getConnection("jdbc:sqlite:" + db)) {
            assertEquals(SUCCESS_COMMITTED, t1.submit(event, boardKey.getPublic(), noFault));
            try (var sql = injector.createStatement()) { sql.executeUpdate("DELETE FROM outbox WHERE intent='right'"); }
            assertEquals(1, t1.count("original"));
            assertEquals(1, t1.count("outbox"));
            assertNull(t1.readProof(event));
            assertThrows(IllegalStateException.class, () -> t1.issue(event, issuer, NOW));
            assertEquals(CONFLICT, t1.submit(event, boardKey.getPublic(), noFault));
        }
    }

    @Test
    void ackLossAndUnknownCommitReconcileFromPersistedEvidence() throws Exception {
        var event = event(1, 1, (byte) 0);
        Path db = root.resolve("t1.db");
        var board = new Handoff.Board(root.resolve("board"), trust);
        board.store(event);
        try (var t1 = new Handoff.T1(db)) {
            assertThrows(SQLException.class, () -> t1.submit(event, boardKey.getPublic(), stage -> {
                if (stage.equals("after-commit")) throw new SQLException("response lost");
            }));
            assertTrue(Files.exists(board.original(event)));
        }
        try (var t1 = new Handoff.T1(db)) {
            assertEquals(SUCCESS_COMMITTED, t1.submit(event, boardKey.getPublic(), noFault));
            byte[] lost = t1.issue(event, issuer, NOW);
            assertFalse(board.confirmed(event));
            byte[] retry = t1.issue(event, issuer, NOW);
            assertArrayEquals(lost, retry);
            assertTrue(board.receive(event, retry, () -> {}));
            assertTrue(board.receive(event, lost, () -> {}));
            assertEquals(1, t1.count("original"));
            assertEquals(1, t1.count("outbox"));
        }
    }

    @Test
    void failedSigningAfterDurableCommitLeavesPendingAndCanBeReissued() throws Exception {
        var event = event(1, 2, (byte) 0);
        var board = new Handoff.Board(root.resolve("board"), trust);
        board.store(event);
        try (var t1 = new Handoff.T1(root.resolve("t1.db"))) {
            assertEquals(SUCCESS_COMMITTED, t1.submit(event, boardKey.getPublic(), noFault));
            var unavailable = new Handoff.Issuer(id(9), 7, Crypto.keys("EC"));
            assertThrows(java.security.InvalidKeyException.class, () -> t1.issue(event, unavailable, NOW));
            assertNotNull(t1.readProof(event));
            assertEquals(2, t1.count("outbox"));
            assertFalse(board.confirmed(event));
            assertTrue(Files.exists(board.original(event)));
            assertTrue(board.receive(event, t1.issue(event, issuer, NOW), () -> {}));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 3, 4, 20, 22, 38, 54, 62, 70, 102, 118, 126, 150})
    void mutatedAckCannotReleaseOriginal(int field) throws Exception {
        var event = event(1, 2, (byte) 0);
        var board = new Handoff.Board(root.resolve("board"), trust);
        board.store(event);
        try (var t1 = new Handoff.T1(root.resolve("t1.db"))) {
            t1.submit(event, boardKey.getPublic(), noFault);
            byte[] ack = t1.issue(event, issuer, NOW);
            ack[field] ^= 0x10;
            assertFalse(board.receive(event, ack, () -> fail("invalid evidence reached receipt")));
            assertThrows(IllegalStateException.class, () -> board.reclaim(event));
            assertArrayEquals(event.envelope(), Files.readAllBytes(board.original(event)));
        }
    }

    @Test
    void validSignaturesForNonSuccessOrWrongProofShapeCannotRelease() throws Exception {
        var event = event(1, 2, (byte) 0);
        var board = new Handoff.Board(root.resolve("board"), trust);
        board.store(event);
        for (var state : new Handoff.State[]{CONFLICT, REJECTED, UNKNOWN, RETRY}) {
            assertFalse(board.receive(event, issuer.signed(event, id(1), NOW, state), () -> {}));
        }
        assertFalse(board.receive(event, issuer.signed(event, id(0), NOW, SUCCESS_COMMITTED), () -> {}));
        var wrongKey = new Handoff.Issuer(id(9), 7, Crypto.keys("Ed25519"));
        assertFalse(board.receive(event, wrongKey.signed(event, id(1), NOW, SUCCESS_COMMITTED), () -> {}));
        for (String local : new String[]{"TRANSPORT_ACK", "TERMINAL_DISK", "GATEWAY_RECEIVED",
                "GATEWAY_SQLITE", "BROKER_CONFIRM", "T1_UNKNOWN"}) {
            assertFalse(board.receive(event, Crypto.ascii(local), () -> fail(local)));
        }
        assertTrue(Files.exists(board.original(event)));
    }

    @Test
    void retainCounterexampleAuthorizedSignerCanAttestFalseNonzeroProof() throws Exception {
        var event = event(1, 1, (byte) 0);
        var board = new Handoff.Board(root.resolve("board"), trust);
        board.store(event);
        try (var t1 = new Handoff.T1(root.resolve("t1.db"))) {
            assertThrows(IllegalStateException.class, () -> t1.issue(event, issuer, NOW));
            // Compromised issuer can bypass T1. The offline board cannot attest to the database itself.
            assertTrue(Handoff.verifyAck(issuer.signed(event, id(99), NOW, SUCCESS_COMMITTED), event, trust));
            assertFalse(board.confirmed(event));
        }
    }

    @Test
    void ackBeforeAndAfterDurableReceiptAcrossRestartAndReordering() throws Exception {
        var first = event(1, 1, (byte) 0);
        var second = event(2, 1, (byte) 1);
        var records = root.resolve("board");
        var board = new Handoff.Board(records, trust);
        board.store(first);
        board.store(second);
        try (var t1 = new Handoff.T1(root.resolve("t1.db"))) {
            t1.submit(first, boardKey.getPublic(), noFault);
            t1.submit(second, boardKey.getPublic(), noFault);
            byte[] ack1 = t1.issue(first, issuer, NOW), ack2 = t1.issue(second, issuer, NOW + 1);
            assertFalse(board.receive(first, ack2, () -> {}));
            assertTrue(board.receive(second, ack2, () -> {}));
            assertThrows(IllegalStateException.class,
                    () -> board.receive(first, ack1, () -> { throw new IllegalStateException("halt before receipt"); }));
            var reopened = new Handoff.Board(records, trust);
            assertTrue(reopened.confirmed(second));
            assertFalse(reopened.confirmed(first));
            assertTrue(Files.exists(reopened.original(second)));
            assertTrue(reopened.receive(first, ack1, () -> {}));
            reopened.reclaim(first);
            reopened.reclaim(second);
            assertFalse(Files.exists(reopened.original(first)));
            assertTrue(reopened.receive(first, ack1, () -> fail("duplicate receipt")));
        }
    }

    @Test
    void authorityRotationOldRelayAndTerminalLosingCache() throws Exception {
        var newIssuer = new Handoff.Issuer(id(9), 8, Crypto.keys("Ed25519"));
        var transition = new Handoff.Trust(id(9), Map.of(7, issuer.key().getPublic(), 8, newIssuer.key().getPublic()));
        var event = event(1, 1, (byte) 0);
        var board = new Handoff.Board(root.resolve("board"), transition);
        board.store(event);
        var s = WireTest.session();
        var payload = event.envelope();
        var encoded = Wire.encode(new Wire.Frame(17, 0, 1, id(5), 8, 1, -1, 7, s.nonce(), payload), s);
        var android = new Terminal("android", root.resolve("android"));
        var pda = new Terminal("pda", root.resolve("pda"));
        var access = new Terminal.Access("android");
        android.copy(event, Wire.decode(encoded, s), false);
        assertTrue(access.config("android"));
        assertFalse(access.config("pda"));
        assertTrue(android.canUpload(access, event, false));
        android.online = false;
        assertFalse(android.canUpload(access, event, false));
        access.transfer("android", "pda");
        assertTrue(access.config("pda"));
        assertFalse(access.config("android"));
        assertThrows(IllegalArgumentException.class, () -> pda.copy(event, Wire.decode(encoded, s), true));
        pda.history = true;
        var ble = new Ble();
        for (var fragment : Ble.split(encoded, 64, 1)) {
            var assembled = ble.accept("pda", "new", 64, 0, fragment, s);
            if (assembled != null) pda.copy(event, assembled, true);
        }
        assertArrayEquals(Files.readAllBytes(android.path(event, ".event")), Files.readAllBytes(pda.path(event, ".event")));
        assertTrue(pda.canUpload(access, event, true));
        try (var t1 = new Handoff.T1(root.resolve("t1.db"))) {
            assertEquals(SUCCESS_COMMITTED, t1.submit(event, boardKey.getPublic(), noFault));
            android.online = true;
            android.history = true;
            assertTrue(android.canUpload(access, event, true));
            assertEquals(SUCCESS_COMMITTED, t1.submit(event, boardKey.getPublic(), noFault));
            assertEquals(1, t1.count("original"));
            byte[] oldAck = t1.issue(event, issuer, NOW);
            pda.cacheAck(event, oldAck);
            pda.connected = false;
            assertThrows(IllegalArgumentException.class, () -> pda.pendingAck(event));
            assertFalse(board.confirmed(event));
            Files.delete(android.path(event, ".event"));
            assertArrayEquals(payload, Files.readAllBytes(board.original(event)));
            var restart = new Terminal("pda", root.resolve("pda"));
            assertTrue(board.receive(event, restart.pendingAck(event), () -> {}));
            var rotated = new Handoff.Trust(id(9), Map.of(8, newIssuer.key().getPublic()));
            assertFalse(Handoff.verifyAck(oldAck, event, rotated));
            assertTrue(Handoff.verifyAck(t1.issue(event, newIssuer, NOW), event, rotated));
            android.revoked = true;
            assertFalse(android.canUpload(access, event, true));
            access.transfer("pda", "android");
            assertFalse(android.canUpload(access, event, false));
        }
    }

    @Test
    void conflictingRawBytesQuarantineAndSameBytesDifferentIdentityRemainDistinct() throws Exception {
        var first = event(1, 1, (byte) 0);
        var conflict = event(1, 1, (byte) 1);
        var different = event(2, 1, (byte) 0);
        try (var t1 = new Handoff.T1(root.resolve("t1.db"))) {
            assertEquals(SUCCESS_COMMITTED, t1.submit(first, boardKey.getPublic(), noFault));
            assertEquals(CONFLICT, t1.submit(conflict, boardKey.getPublic(), noFault));
            assertThrows(IllegalStateException.class, () -> t1.issue(conflict, issuer, NOW));
            assertNotNull(t1.readProof(first));
            assertEquals(SUCCESS_COMMITTED, t1.submit(different, boardKey.getPublic(), noFault));
            assertEquals(2, t1.count("original"));
            assertEquals(2, t1.count("outbox"));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void completeWireNorTerminalAndT1ChainReconciles(int intentProfile) throws Exception {
        var event = event(1, intentProfile, (byte) 1);
        var session = WireTest.session();
        var pda = new Terminal("pda", root.resolve("pda"));
        var access = new Terminal.Access("pda");
        var accepted = new ArrayList<Wire.Frame>();
        var stream = new Wire.Stream(session, accepted::add, accepted::add);
        try (var nor = new Nor(root.resolve("board.nor"), 4);
             var t1 = new Handoff.T1(root.resolve("t1.db"))) {
            var original = nor.append(event.id().seq(), event.original(), event.sealed(), true);
            var encoded = Wire.encode(new Wire.Frame(17, 0, 1, id(5), 8, 1, -1, 7,
                    session.nonce(), event.envelope()), session);
            var corrupted = encoded.clone();
            corrupted[2] = 2;
            WireTest.recalc(corrupted);
            for (byte value : corrupted) stream.accept(value, 0);
            for (byte value : encoded) stream.accept(value, 0);
            assertEquals(1, accepted.size());
            pda.copy(event, accepted.get(0), false);
            assertTrue(pda.canUpload(access, event, false));
            assertEquals(SUCCESS_COMMITTED, t1.submit(event, boardKey.getPublic(), noFault));
            byte[] ack = t1.issue(event, issuer, NOW);
            pda.cacheAck(event, ack);
            assertTrue(nor.confirm(original, event, pda.pendingAck(event), trust));
            assertTrue(nor.scan().rows().get(0).confirmed());
            assertEquals(1, nor.reclaim());
            assertEquals(0, nor.scan().rows().size());
            assertEquals(1, t1.count("original"));
            assertEquals(intentProfile, t1.count("outbox"));
            System.out.printf("chain intents=%d issued=1 committed=1 pending=0 cache=1 uploads=1 ingest=%d "
                            + "outbox=%d ack=1 receipt=1 reclaimed=1 isolated=0 digest=%s%n", intentProfile,
                    t1.count("original"), t1.count("outbox"), java.util.HexFormat.of().formatHex(event.digest()));
        }
    }
}
