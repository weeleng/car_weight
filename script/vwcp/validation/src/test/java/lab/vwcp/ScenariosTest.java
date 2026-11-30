package lab.vwcp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static lab.vwcp.Handoff.State.SUCCESS_COMMITTED;
import static lab.vwcp.WireTest.id;
import static org.junit.jupiter.api.Assertions.*;

class ScenariosTest {
    @TempDir Path root;
    enum Scenario {
        A_SINGLE, B_DUAL, C_BOARD_EXIT, D_PDA_TAKEOVER, E_DUPLICATE_UPLOAD, F_LOST_ACK,
        G_ROLLBACK, H_EXIT_BEFORE_RECEIPT, I_FULL, J_CONFLICT, K_ROTATION, L_OLD_IMAGE,
        M_BAD_FRAME, N_LOST_CACHE, O_NO_DOWNGRADE
    }

    @ParameterizedTest
    @EnumSource(Scenario.class)
    void reconcile(Scenario scenario) throws Exception {
        var board = Crypto.keys("Ed25519");
        var issuer = new Handoff.Issuer(id(9), 7, Crypto.keys("Ed25519"));
        var trust = new Handoff.Trust(id(9), Map.of(7, issuer.key().getPublic()));
        Path state = root.resolve("seq");
        Path trusted = root.resolve("trusted");
        Ledger.provision(state, trusted, 7, 0);
        byte[] metadata = Files.readAllBytes(state.resolve("a"));
        Path image = root.resolve("nor");
        var events = new ArrayList<Handoff.Event>();
        int generated = 0, committed = 0, uploads = 0, acks = 0, receipts = 0, reclaimed = 0, quarantine = 0;
        int initial = 0;
        var allocator = new Ledger(state, trusted, 64);
        int count = scenario == Scenario.I_FULL ? 2 : 1;
        for (int i = 0; i < count; i++) {
            events.add(seal(board, allocator.allocate(), scenario == Scenario.B_DUAL ? 2 : 1,
                    scenario == Scenario.I_FULL ? 3000 : 16));
        }
        generated += count;
        var android = new Terminal("android", root.resolve("android"));
        var pda = new Terminal("pda", root.resolve("pda"));
        Terminal.Access access = new Terminal.Access("android");
        Path db = root.resolve("t1.db");
        try (Nor nor = new Nor(image, 4)) {
            for (var event : events) {
                nor.append(event.id().seq(), event.original(), event.sealed(), true);
                committed++;
            }
            if (scenario == Scenario.I_FULL) {
                ++generated;
                var overflow = seal(board, allocator.allocate(), 1, 3000);
                assertEquals("CRITICAL_FULL", assertThrows(IOException.class,
                        () -> nor.append(overflow.id().seq(), overflow.original(), overflow.sealed(), true)).getMessage());
                assertEquals(2, nor.scan().rows().size());
            }
            if (scenario == Scenario.L_OLD_IMAGE) {
                Files.write(state.resolve("a"), metadata);
                Files.write(state.resolve("b"), metadata);
                assertThrows(IOException.class, () -> new Ledger(state, trusted, 64));
                quarantine++;
            }
        }
        if (scenario == Scenario.C_BOARD_EXIT) {
            Path created = root.resolve("from-child");
            Files.createDirectory(created);
            copyEnvelope(created, events.get(0));
            Files.delete(image);
            halt("write-nor", root, created);
        }
        try (Nor nor = new Nor(image, 4); Handoff.T1 t1 = new Handoff.T1(db)) {
            assertEquals(committed, nor.scan().rows().size());
            var rows = nor.scan().rows();
            for (int i = 0; i < events.size(); i++) {
                var event = events.get(i);
                if (scenario == Scenario.L_OLD_IMAGE || (scenario == Scenario.I_FULL && i != 0)) continue;
                var s = WireTest.session();
                byte[] frame = encode(event, s);
                var messages = new ArrayList<Wire.Frame>();
                var stream = new Wire.Stream(s, frameControl -> fail("unexpected control"), messages::add);
                if (scenario == Scenario.M_BAD_FRAME || scenario == Scenario.O_NO_DOWNGRADE) {
                    byte[] invalid = frame.clone();
                    if (scenario == Scenario.M_BAD_FRAME) invalid[72] ^= 1;
                    else {
                        invalid[2] = 2;
                        WireTest.recalc(invalid);
                    }
                    for (byte item : invalid) stream.accept(item, 0);
                    assertTrue(messages.isEmpty());
                    stream.tick(100);
                }
                for (byte item : frame) stream.accept(item, 200);
                assertEquals(1, messages.size());
                android.copy(event, messages.get(0), false);
                Terminal active = android;
                if (scenario == Scenario.D_PDA_TAKEOVER || scenario == Scenario.E_DUPLICATE_UPLOAD) {
                    pda.history = true;
                    Ble ble = new Ble();
                    for (var packet : Ble.split(frame, 185, 1)) {
                        var decoded = ble.accept("pda", "link-2", 185, 0, packet, s);
                        if (decoded != null) pda.copy(event, decoded, true);
                    }
                    assertArrayEquals(Files.readAllBytes(android.path(event, ".event")),
                            Files.readAllBytes(pda.path(event, ".event")));
                    if (scenario == Scenario.D_PDA_TAKEOVER) {
                        android.online = false;
                        access.transfer("android", "pda");
                        active = pda;
                    }
                }
                if (scenario == Scenario.N_LOST_CACHE) {
                    Files.delete(android.path(event, ".event"));
                    assertFalse(android.canUpload(access, event, false));
                    assertArrayEquals(event.original(), rows.get(i).raw());
                    assertArrayEquals(event.sealed(), rows.get(i).seal());
                    android.copy(event, messages.get(0), false);
                }
                if (scenario == Scenario.G_ROLLBACK) {
                    uploads++;
                    assertThrows(SQLException.class, () -> t1.submit(event, board.getPublic(), stage -> {
                        if (stage.equals("before-commit")) throw new SQLException("fault");
                    }));
                    assertEquals(0, t1.count("original"));
                }
                assertTrue(active.canUpload(access, event, false));
                uploads++;
                assertEquals(SUCCESS_COMMITTED, t1.submit(event, board.getPublic(), ignored -> {}));
                if (scenario == Scenario.E_DUPLICATE_UPLOAD) {
                    assertTrue(pda.canUpload(access, event, true));
                    uploads++;
                    assertEquals(SUCCESS_COMMITTED, t1.submit(event, board.getPublic(), ignored -> {}));
                }
                if (scenario == Scenario.J_CONFLICT) {
                    byte[] altered = {1, 2};
                    var conflicting = Handoff.Event.seal(event.id(), -1, 0, 1, altered, board);
                    uploads++;
                    assertEquals(Handoff.State.CONFLICT, t1.submit(conflicting, board.getPublic(), ignored -> {}));
                    assertThrows(IllegalStateException.class, () -> t1.issue(conflicting, issuer, 1));
                    quarantine++;
                    continue;
                }
                if (scenario == Scenario.F_LOST_ACK) {
                    acks++;
                    t1.issue(event, issuer, 1);
                    assertFalse(nor.scan().rows().get(i).confirmed());
                }
                var selected = scenario == Scenario.K_ROTATION
                        ? new Handoff.Issuer(id(9), 8, Crypto.keys("Ed25519")) : issuer;
                byte[] ack = t1.issue(event, selected, 1);
                acks++;
                if (scenario == Scenario.K_ROTATION) {
                    assertFalse(Handoff.verifyAck(ack, event, trust));
                    trust = new Handoff.Trust(id(9), Map.of(8, selected.key().getPublic()));
                }
                active.cacheAck(event, ack);
                if (scenario == Scenario.H_EXIT_BEFORE_RECEIPT) {
                    Path child = Files.createDirectory(root.resolve("before-receipt"));
                    copyEnvelope(child, event);
                    Files.write(child.resolve("ack"), ack);
                    Files.write(child.resolve("pub"), issuer.key().getPublic().getEncoded());
                    // Child verifies this receipt independently and halts before it can report success.
                    halt("verify-ack", root, child);
                    assertFalse(nor.scan().rows().get(i).confirmed());
                }
                assertTrue(nor.confirm(rows.get(i), event, active.pendingAck(event), trust));
                receipts++;
            }
            var before = nor.scan().rows();
            int confirmedRows = (int) before.stream().filter(Nor.Row::confirmed).count();
            assertEquals(receipts, confirmedRows);
            nor.reclaim();
            var after = nor.scan().rows();
            reclaimed = before.size() - after.size();
            int originals = t1.count("original"), intents = t1.count("outbox");
            assertTrue(reclaimed <= receipts);
            assertTrue(receipts <= originals);
            assertEquals(committed, reclaimed + after.size());
            String digests = events.stream().map(event -> HexFormat.of().formatHex(event.digest())).toList().toString();
            System.out.printf("scenario=%s initial=%d issued=%d boardCommitted=%d pending=%d caches=%d "
                            + "uploads=%d ingest=%d outbox=%d ack=%d receipt=%d reclaimed=%d isolated=%d digests=%s%n",
                    scenario, initial, generated, committed, after.size(), cached(android, pda, events), uploads,
                    originals, intents, acks, receipts, reclaimed, quarantine, digests);
        }
    }

    private static long cached(Terminal first, Terminal second, List<Handoff.Event> events) {
        return events.stream().mapToLong(event -> (Files.exists(first.path(event, ".event")) ? 1 : 0)
                + (Files.exists(second.path(event, ".event")) ? 1 : 0)).sum();
    }

    private static Handoff.Event seal(KeyPair key, long seq, int intents, int bytes) throws Exception {
        return Handoff.Event.seal(new Ledger.Identity(id(1), id(2), 7, seq), -1, 0, intents, new byte[bytes], key);
    }

    private static byte[] encode(Handoff.Event event, Wire.Session session) {
        return Wire.encode(new Wire.Frame(17, 0, 1, event.id().board(), event.id().epoch(), event.id().seq(),
                -1, 7, session.nonce(), event.envelope()), session);
    }

    private static void copyEnvelope(Path directory, Handoff.Event event) throws IOException {
        Files.write(directory.resolve("raw"), event.original());
        Files.write(directory.resolve("seal"), event.sealed());
    }

    private static void halt(String stage, Path root, Path data) throws Exception {
        Process child = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"), Child.class.getName(), stage,
                root.toString(), data.toString()).inheritIO().start();
        try {
            assertTrue(child.waitFor(20, TimeUnit.SECONDS));
            assertEquals(97, child.exitValue());
        } finally {
            child.destroyForcibly();
        }
    }

    public static class Child {
        public static void main(String[] args) throws Exception {
            Path root = Path.of(args[1]), data = Path.of(args[2]);
            var event = new Handoff.Event(new Ledger.Identity(id(1), id(2), 7, 1),
                    Files.readAllBytes(data.resolve("raw")), Files.readAllBytes(data.resolve("seal")));
            if (args[0].equals("write-nor")) {
                try (Nor nor = new Nor(root.resolve("nor"), 4)) {
                    nor.append(1, event.original(), event.sealed(), true);
                    Runtime.getRuntime().halt(97);
                }
            } else if (args[0].equals("verify-ack")) {
                var key = java.security.KeyFactory.getInstance("Ed25519").generatePublic(
                        new java.security.spec.X509EncodedKeySpec(Files.readAllBytes(data.resolve("pub"))));
                if (!Handoff.verifyAck(Files.readAllBytes(data.resolve("ack")), event,
                        new Handoff.Trust(id(9), Map.of(7, key)))) throw new IllegalStateException("ACK");
                Runtime.getRuntime().halt(97);
            }
            throw new IllegalArgumentException("stage");
        }
    }
}
