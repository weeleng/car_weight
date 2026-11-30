package lab.vwcp;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.PublicKey;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeSet;
import java.util.Set;

final class Handoff {
    private static final byte[] EVENT_DOMAIN = Crypto.ascii("VWCP-LAB-EVENT-1");
    private static final byte[] ACK_DOMAIN = Crypto.ascii("VWCP-L2-ACK-V1");
    enum State { SUCCESS_COMMITTED, CONFLICT, REJECTED, UNKNOWN, RETRY }

    record Event(Ledger.Identity id, byte[] original, byte[] sealed) {
        static Event seal(Ledger.Identity id, long time, int quality, int intentProfile, byte[] raw, KeyPair keys)
                throws GeneralSecurityException {
            Wire.require(intentProfile == 1 || intentProfile == 2, "INTENT_PROFILE");
            byte[] bytes = Wire.le(new byte[64 + raw.length])
                    .put((byte) 1).put(id.bytes()).put((byte) 0x11).putLong(time).put((byte) quality)
                    .put((byte) intentProfile).putInt(raw.length).put(raw).array();
            return new Event(id, bytes, Crypto.sign("Ed25519", keys.getPrivate(), EVENT_DOMAIN, bytes));
        }

        boolean verifies(PublicKey key) throws GeneralSecurityException {
            return original.length >= 64 && Arrays.equals(id.bytes(), Arrays.copyOfRange(original, 1, 49))
                    && Wire.le(original).getInt(60) == original.length - 64
                    && Crypto.verify("Ed25519", key, EVENT_DOMAIN, original, sealed);
        }

        byte[] digest() { return Crypto.sha256(original); }

        Set<String> intents() {
            return switch (original[59]) {
                case 1 -> Set.of("left");
                case 2 -> Set.of("left", "right");
                default -> throw new IllegalArgumentException("INTENT_PROFILE");
            };
        }

        byte[] envelope() {
            return ByteBuffer.allocate(original.length + sealed.length).put(original).put(sealed).array();
        }
    }

    interface Fault { void reach(String stage) throws SQLException; }

    static final class T1 implements AutoCloseable {
        private final Connection db;

        T1(Path path) throws SQLException {
            db = DriverManager.getConnection("jdbc:sqlite:" + path);
            try (var sql = db.createStatement()) {
                sql.execute("PRAGMA foreign_keys=ON");
                sql.execute("PRAGMA synchronous=FULL");
                sql.execute("CREATE TABLE IF NOT EXISTS original("
                        + "id TEXT PRIMARY KEY, raw BLOB NOT NULL, seal BLOB NOT NULL, proof BLOB NOT NULL)");
                sql.execute("CREATE TABLE IF NOT EXISTS outbox("
                        + "id TEXT REFERENCES original(id), intent TEXT, digest BLOB NOT NULL, PRIMARY KEY(id,intent))");
            }
        }

        State submit(Event event, PublicKey board, Fault fault)
                throws SQLException, GeneralSecurityException {
            if (!event.verifies(board)) return State.REJECTED;
            Set<String> required = event.intents();
            byte[] persisted = readProof(event);
            if (persisted != null) return State.SUCCESS_COMMITTED;
            if (exists(event.id.key())) return State.CONFLICT;
            db.setAutoCommit(false);
            try {
                try (var stmt = db.prepareStatement("INSERT INTO original VALUES (?,?,?,?)")) {
                    stmt.setString(1, event.id.key());
                    stmt.setBytes(2, event.original);
                    stmt.setBytes(3, event.sealed);
                    byte[] proof = new byte[16];
                    new java.security.SecureRandom().nextBytes(proof);
                    stmt.setBytes(4, proof);
                    stmt.executeUpdate();
                }
                fault.reach("original");
                try (var stmt = db.prepareStatement("INSERT INTO outbox VALUES (?,?,?)")) {
                    for (String intent : new TreeSet<>(required)) {
                        stmt.setString(1, event.id.key());
                        stmt.setString(2, intent);
                        stmt.setBytes(3, event.digest());
                        stmt.executeUpdate();
                        fault.reach(intent);
                    }
                }
                fault.reach("before-commit");
                db.commit();
            } catch (SQLException | RuntimeException failure) {
                try {
                    db.rollback();
                    db.setAutoCommit(true);
                } catch (SQLException rollback) {
                    failure.addSuppressed(rollback);
                    // Never enable autocommit after a failed rollback. Abandon this connection.
                    try {
                        db.close();
                    } catch (SQLException close) {
                        failure.addSuppressed(close);
                    }
                }
                throw failure;
            }
            db.setAutoCommit(true);
            fault.reach("after-commit");
            return readProof(event) == null ? State.UNKNOWN : State.SUCCESS_COMMITTED;
        }

        private boolean exists(String id) throws SQLException {
            try (var select = db.prepareStatement("SELECT 1 FROM original WHERE id=?")) {
                select.setString(1, id);
                try (var rows = select.executeQuery()) { return rows.next(); }
            }
        }

        byte[] readProof(Event event) throws SQLException {
            if (!db.getAutoCommit()) return null;
            Set<String> required = event.intents();
            // One SQL statement gives a single database snapshot for the integrity check.
            try (var select = db.prepareStatement("SELECT raw, seal, proof, intent, digest FROM original "
                    + "LEFT JOIN outbox USING(id) WHERE original.id=?")) {
                select.setString(1, event.id.key());
                try (var rows = select.executeQuery()) {
                    if (!rows.next() || !Arrays.equals(rows.getBytes(1), event.original)
                            || !Arrays.equals(rows.getBytes(2), event.sealed)) return null;
                    byte[] proof = rows.getBytes(3);
                    Set<String> intents = new TreeSet<>();
                    do {
                        if (rows.getString(4) == null || !Arrays.equals(rows.getBytes(5), event.digest())) return null;
                        intents.add(rows.getString(4));
                    } while (rows.next());
                    return intents.equals(required) && proof.length == 16 && !Wire.zero(proof) ? proof : null;
                }
            }
        }

        byte[] issue(Event event, Issuer issuer, long time)
                throws SQLException, GeneralSecurityException {
            byte[] proof = readProof(event);
            if (proof == null) throw new IllegalStateException("NO_COMMITTED_T1");
            return issuer.signed(event, proof, time, State.SUCCESS_COMMITTED);
        }

        int count(String table) throws SQLException {
            Wire.require(table.equals("original") || table.equals("outbox"), "TABLE");
            try (var sql = db.createStatement(); var rows = sql.executeQuery("SELECT count(*) FROM " + table)) {
                return rows.getInt(1);
            }
        }

        @Override public void close() throws SQLException { db.close(); }
    }

    record Issuer(byte[] id, int version, KeyPair key) {
        byte[] signed(Event event, byte[] proof, long time, State state) throws GeneralSecurityException {
            Wire.require(id.length == 16 && proof.length == 16 && version > 0 && version < 65535, "ACK_FIELDS");
            ByteBuffer fixed = Wire.le(new byte[192]);
            fixed.put((byte) 1).put((byte) 0).put((byte) (state.ordinal() + 1)).put((byte) 1)
                    .put(id).putShort((short) version).put(event.id.bytes()).put(event.digest())
                    .put(proof).putLong(time).putShort((short) 64);
            return signFixed(fixed.array());
        }

        byte[] signFixed(byte[] value) throws GeneralSecurityException {
            byte[] signature = Crypto.sign("Ed25519", key.getPrivate(), ACK_DOMAIN, Arrays.copyOf(value, 128));
            System.arraycopy(signature, 0, value, 128, signature.length);
            return value;
        }
    }

    record Trust(byte[] issuer, Map<Integer, PublicKey> keys) {}

    static boolean verifyAck(byte[] ack, Event event, Trust trust) throws GeneralSecurityException {
        if (ack.length != 192 || ack[0] != 1 || ack[1] != 0 || ack[2] != 1 || ack[3] != 1
                || !Arrays.equals(trust.issuer, Arrays.copyOfRange(ack, 4, 20))
                || !Arrays.equals(event.id.bytes(), Arrays.copyOfRange(ack, 22, 70))
                || !Arrays.equals(event.digest(), Arrays.copyOfRange(ack, 70, 102))
                || Wire.zero(Arrays.copyOfRange(ack, 102, 118)) || Wire.le(ack).getLong(118) < 0
                || Wire.le(ack).getShort(126) != 64) return false;
        PublicKey key = trust.keys.get(Short.toUnsignedInt(Wire.le(ack).getShort(20)));
        return key != null && Crypto.verify("Ed25519", key, ACK_DOMAIN, Arrays.copyOf(ack, 128),
                Arrays.copyOfRange(ack, 128, 192));
    }

    static final class Board {
        private final Path records;
        private final Trust trust;

        Board(Path records, Trust trust) throws IOException {
            this.records = Files.createDirectories(records);
            this.trust = trust;
        }

        void store(Event event) throws IOException {
            Path raw = original(event);
            if (confirmed(event)) throw new IllegalStateException("ALREADY_CONFIRMED");
            if (Files.exists(raw)) {
                if (!Arrays.equals(Files.readAllBytes(raw), event.envelope())) throw new IllegalStateException("CONFLICT");
            } else Ledger.durable(raw, event.envelope());
        }

        Path original(Event event) { return records.resolve(event.id.key() + ".raw"); }
        Path receipt(Event event) { return records.resolve(event.id.key() + ".ack"); }

        boolean receive(Event event, byte[] ack, Runnable afterVerify) throws GeneralSecurityException, IOException {
            if (!verifyAck(ack, event, trust)) return false;
            if (confirmed(event)) {
                return verifyAck(Files.readAllBytes(receipt(event)), event, trust);
            }
            if (!Files.exists(original(event)) || !Arrays.equals(Files.readAllBytes(original(event)), event.envelope())) {
                return false;
            }
            afterVerify.run();
            Ledger.durable(receipt(event), ack);
            return true;
        }

        boolean confirmed(Event event) { return Files.exists(receipt(event)); }

        void reclaim(Event event) throws IOException, GeneralSecurityException {
            if (!confirmed(event) || !verifyAck(Files.readAllBytes(receipt(event)), event, trust)) {
                throw new IllegalStateException("UNCONFIRMED");
            }
            Files.deleteIfExists(original(event));
            try (var dir = java.nio.channels.FileChannel.open(records, java.nio.file.StandardOpenOption.READ)) {
                dir.force(true);
            }
        }
    }
}
