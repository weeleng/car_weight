package lab.vwcp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class WireTest {
    static byte[] id(int first) {
        byte[] bytes = new byte[16];
        bytes[0] = (byte) first;
        return bytes;
    }

    static byte[] secret() {
        byte[] key = new byte[32];
        new java.security.SecureRandom().nextBytes(key);
        return key;
    }

    static Wire.Session session() { return new Wire.Session(secret(), 1, 7, id(2)); }

    static byte[] frame(Wire.Session session, long seq, int total) {
        byte[] payload = new byte[total - Wire.OVERHEAD];
        new Random(0x0026).nextBytes(payload);
        if (payload.length >= 2) {
            payload[0] = (byte) 0xaa;
            payload[1] = 0x55;
        }
        return Wire.encode(new Wire.Frame(17, 0, 0xffffffffL, id(1), 3, seq,
                -1, 7, session.nonce(), payload), session);
    }

    static byte[] hello() {
        return Wire.encode(new Wire.Frame(1, 0, 1, id(0), 0, 0, -1, 0, id(0), new byte[4]), null);
    }

    static void recalc(byte[] wire) {
        int end = wire.length - 34;
        Wire.le(wire).putShort(end, (short) Wire.crc(wire, end));
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, Long.MAX_VALUE, Long.MIN_VALUE, -2L})
    void unsignedSequenceAndTransportRoundTrip(long seq) {
        Wire.Session s = session();
        Wire.Frame decoded = Wire.decode(frame(s, seq, 106), s);
        assertEquals(seq, decoded.seq());
        assertEquals(0xffffffffL, decoded.transport());
        assertArrayEquals(frame(s, seq, 106), Wire.encode(decoded, s));
        assertEquals(new java.math.BigInteger(Long.toUnsignedString(seq)).longValue(), decoded.seq());
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    void reservedSequenceRejected(long seq) {
        assertThrows(IllegalArgumentException.class, () -> frame(session(), seq, 106));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 6, 8, 12, 28, 36, 44, 52, 54, 56, 72})
    void tamperRemainsRejectedEvenWithRecalculatedCrc(int offset) {
        Wire.Session s = session();
        byte[] bytes = frame(s, 1, 256);
        bytes[offset] ^= (byte) (offset == 5 ? 0x80 : 1);
        recalc(bytes);
        assertThrows(IllegalArgumentException.class, () -> Wire.decode(bytes, s));
    }

    @Test
    void rejectsAdjacentSizeBoundariesAndInconsistentPayloadLength() {
        Wire.Session session = session();
        byte[] minimum = frame(session, 1, 106);
        byte[] maximum = frame(session, 1, 4096);
        assertEquals(0, Wire.decode(minimum, session).payload().length);
        assertEquals(3990, Wire.decode(maximum, session).payload().length);
        assertEquals("LENGTH", assertThrows(IllegalArgumentException.class,
                () -> Wire.decode(Arrays.copyOf(minimum, 105), session)).getMessage());
        assertEquals("LENGTH", assertThrows(IllegalArgumentException.class,
                () -> Wire.decode(Arrays.copyOf(maximum, 4097), session)).getMessage());

        Wire.le(minimum).putShort(52, (short) 1);
        assertEquals("LENGTH", assertThrows(IllegalArgumentException.class,
                () -> Wire.decode(minimum, session)).getMessage());
    }

    @Test
    void rewrappingAnEventPreservesItsSealedEnvelope() throws Exception {
        var key = Crypto.keys("Ed25519");
        var identity = new Ledger.Identity(id(3), id(1), 3, 7);
        var event = Handoff.Event.seal(identity, 0, 0, 1, new byte[]{1, 2}, key);
        var firstSession = new Wire.Session(secret(), 1, 7, id(2));
        var nextSession = new Wire.Session(secret(), 1, 8, id(4));
        byte[] first = Wire.encode(new Wire.Frame(17, 0, 1, id(1), 3, 7,
                0, 7, firstSession.nonce(), event.envelope()), firstSession);
        byte[] replay = Wire.encode(new Wire.Frame(33, 2, 2, id(1), 3, 7,
                0, 8, nextSession.nonce(), event.envelope()), nextSession);
        assertFalse(Arrays.equals(first, replay));
        for (Wire.Frame decoded : List.of(Wire.decode(first, firstSession), Wire.decode(replay, nextSession))) {
            var original = Arrays.copyOf(decoded.payload(), event.original().length);
            var seal = Arrays.copyOfRange(decoded.payload(), original.length, decoded.payload().length);
            var received = new Handoff.Event(
                    new Ledger.Identity(id(3), decoded.board(), decoded.epoch(), decoded.seq()), original, seal);
            assertEquals(identity.key(), received.id().key());
            assertArrayEquals(event.original(), received.original());
            assertArrayEquals(event.sealed(), received.sealed());
            assertArrayEquals(event.digest(), received.digest());
            assertTrue(received.verifies(key.getPublic()));
        }
    }

    @Test
    void standardCrcAndHistoricalHello() {
        assertEquals(0x4b37, Wire.crc(Crypto.ascii("123456789"), 9));
        byte[] hello = hello();
        assertEquals(110, hello.length);
        assertEquals(0x5ff7, Short.toUnsignedInt(Wire.le(hello).getShort(76)));
        byte tmp = hello[76];
        hello[76] = hello[77];
        hello[77] = tmp;
        assertEquals("CRC", assertThrows(IllegalArgumentException.class, () -> Wire.decode(hello, null)).getMessage());
    }

    @Test
    void bootstrapCannotEnterBusiness() {
        AtomicInteger control = new AtomicInteger(), business = new AtomicInteger();
        Wire.Stream parser = new Wire.Stream(null, ignored -> control.incrementAndGet(), ignored -> business.incrementAndGet());
        byte[] altered = hello();
        altered[4] = 17;
        recalc(altered);
        for (byte value : altered) parser.accept(value, 0);
        for (byte value : hello()) parser.accept(value, 0);
        assertEquals(1, control.get());
        assertEquals(0, business.get());
    }

    @Test
    void streamSurvivesAllSplitOffsetsNoiseAndCorruption() {
        Wire.Session s = session();
        byte[] frame = frame(s, 7, 256);
        byte[] error = frame.clone();
        error[72] ^= 1;
        byte[] version = frame.clone();
        version[2] = 2;
        recalc(version);
        byte[] tag = frame.clone();
        tag[tag.length - 1] ^= 1;
        for (int split = 1; split < frame.length; split++) {
            List<Wire.Frame> business = new ArrayList<>();
            Wire.Stream parser = new Wire.Stream(s, ignored -> fail("unexpected control"), business::add);
            for (byte value : new byte[]{0, (byte) 0xaa, (byte) 0xaa, 0x55, 1, 0, 1, 0, 0, 0}) parser.accept(value, 0);
            for (byte[] invalid : List.of(error, version, tag)) {
                for (byte value : invalid) parser.accept(value, 0);
                parser.tick(100);
            }
            for (int i = 0; i < split; i++) parser.accept(frame[i], 200);
            assertEquals(0, business.size());
            for (int i = split; i < frame.length; i++) parser.accept(frame[i], 250);
            for (byte b : frame) parser.accept(b, 251);
            assertEquals(List.of(7L, 7L), business.stream().map(Wire.Frame::seq).toList());
            assertEquals(0, parser.buffered());
        }
    }

    @Test
    void boundedParserWithFuzzTimeoutAndMaximumFrame() {
        Wire.Session s = session();
        List<Wire.Frame> business = new ArrayList<>();
        Wire.Stream parser = new Wire.Stream(s, ignored -> fail("unexpected control"), business::add);
        Random random = new Random(59);
        for (int i = 0; i < 100_000; i++) {
            parser.accept((byte) (i % 3 == 0 ? 0xaa : i % 3 == 1 ? 0x55 : random.nextInt()), i / 40);
            assertTrue(parser.buffered() <= Wire.MAX);
        }
        parser.tick(5000);
        assertEquals(Wire.Stream.State.SEEK, parser.state());
        byte[] maximal = frame(s, 99, 4096);
        for (byte b : maximal) parser.accept(b, 5001);
        assertEquals(Wire.MAX, parser.peak());
        assertEquals(99, business.get(0).seq());
        for (int i = 0; i < 12; i++) parser.accept(maximal[i], 5100 + 90L * i);
        assertEquals(12, parser.buffered());
        parser.tick(6100);
        assertEquals(0, parser.buffered());
    }

    @ParameterizedTest
    @ValueSource(ints = {23, 64, 128, 185, 247, 517})
    void bleBoundedReassemblyAcrossCandidateMtus(int mtu) {
        Wire.Session s = session();
        Ble ble = new Ble();
        byte[] frame = frame(s, -2, 4096);
        List<byte[]> fragments = Ble.split(frame, mtu, 42);
        assertEquals((4096 + mtu - 16) / (mtu - 15), fragments.size());
        Collections.shuffle(fragments, new Random(2));
        assertNull(ble.accept("pda", "s1", mtu, 0, fragments.get(0), s));
        assertNull(ble.accept("pda", "s1", mtu, 0, fragments.get(0), s));
        for (int i = 1; i < fragments.size() - 1; i++) {
            assertNull(ble.accept("pda", "s1", mtu, 1, fragments.get(i), s));
        }
        assertArrayEquals(Arrays.copyOfRange(frame, 72, frame.length - 34),
                ble.accept("pda", "s1", mtu, 2999, fragments.get(fragments.size() - 1), s).payload());
        assertEquals(0, ble.active());
        assertEquals(4096, ble.peak);
    }

    @Test
    void bleRejectsOverlapConflictingDuplicateAndMixedSessions() {
        Wire.Session s = session();
        Ble ble = new Ble();
        var packets = Ble.split(frame(s, 1, 512), 185, 8);
        ble.accept("pda", "old", 185, 0, packets.get(0), s);
        ble.accept("pda", "new", 185, 1, packets.get(1), s);
        assertEquals(2, ble.active());
        byte[] overlap = packets.get(1).clone();
        Wire.le(overlap).putShort(10, (short) 1);
        assertThrows(IllegalArgumentException.class, () -> ble.accept("pda", "old", 185, 2, overlap, s));
        byte[] conflict = packets.get(1).clone();
        conflict[12] ^= 1;
        assertThrows(IllegalArgumentException.class, () -> ble.accept("pda", "new", 185, 2, conflict, s));
        assertEquals(0, ble.active());
        byte[] bad = packets.get(0).clone();
        bad[4] = 100;
        assertThrows(IllegalArgumentException.class, () -> ble.accept("pda", "new", 185, 3, bad, s));
    }

    @Test
    void bleLimitsExpiryDisconnectAndReauth() {
        Wire.Session s = session();
        Ble ble = new Ble();
        for (int i = 0; i < 4; i++) {
            var packets = Ble.split(frame(s, 1, 4096), 247, i);
            ble.accept("conn" + i / 2, "link", 247, 1, packets.get(0), s);
        }
        assertEquals(16384, ble.peak);
        var extra = Ble.split(frame(s, 9, 512), 185, 10);
        assertThrows(IllegalArgumentException.class, () -> ble.accept("conn2", "link", 185, 1, extra.get(0), s));
        ble.disconnect("conn0");
        assertEquals(2, ble.active());
        assertThrows(IllegalArgumentException.class, () -> ble.accept("conn1", "link", 185, 1, extra.get(0), s));
        ble.expire(3001);
        assertEquals(0, ble.active());
        byte[] invalid = frame(s, 9, 512);
        invalid[invalid.length - 1] ^= 1;
        var packets = Ble.split(invalid, 185, 11);
        for (int i = 0; i < packets.size() - 1; i++) ble.accept("pda", "s", 185, 3010, packets.get(i), s);
        assertThrows(IllegalArgumentException.class,
                () -> ble.accept("pda", "s", 185, 3010, packets.get(packets.size() - 1), s));
        assertEquals(0, ble.active());
    }
}
