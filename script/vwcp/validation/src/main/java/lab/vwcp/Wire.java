package lab.vwcp;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Consumer;

/** G-01 external frame, with an explicitly restricted v1.0 lab profile. */
final class Wire {
    static final int HEAD = 72, OVERHEAD = 106, MAX = 4096;
    private static final byte[] DOMAIN = "VWCP-FRAME-V1".getBytes(StandardCharsets.US_ASCII);
    private static final Set<Integer> TYPES = Set.of(1, 2, 3, 4, 5, 6, 7, 16, 17, 18, 19,
            32, 33, 48, 49, 50, 63, 64, 65);

    record Session(byte[] key, int direction, int version, byte[] nonce) {}
    record Frame(int type, int flags, long transport, byte[] board, long epoch, long seq,
                 long time, int version, byte[] nonce, byte[] payload) {}

    static ByteBuffer le(byte[] bytes) {
        return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    }

    static int crc(byte[] data, int length) {
        int value = 0xffff;
        for (int i = 0; i < length; i++) {
            value ^= data[i] & 255;
            for (int bit = 0; bit < 8; bit++) {
                value = (value >>> 1) ^ ((value & 1) == 0 ? 0 : 0xa001);
            }
        }
        return value;
    }

    static boolean zero(byte[] bytes) {
        for (byte value : bytes) if (value != 0) return false;
        return true;
    }

    static byte[] encode(Frame frame, Session session) {
        require(frame.payload.length <= MAX - OVERHEAD && frame.board.length == 16
                && frame.nonce.length == 16 && frame.transport > 0 && frame.transport <= 0xffffffffL,
                "ENCODE_RANGE");
        byte[] result = new byte[OVERHEAD + frame.payload.length];
        ByteBuffer buffer = le(result);
        buffer.put((byte) 0xaa).put((byte) 0x55).put((byte) 1).put((byte) 0)
                .put((byte) frame.type).put((byte) frame.flags).putShort((short) result.length)
                .putInt((int) frame.transport).put(frame.board).putLong(frame.epoch).putLong(frame.seq)
                .putLong(frame.time).putShort((short) frame.payload.length)
                .putShort((short) frame.version).put(frame.nonce).put(frame.payload);
        buffer.putShort((short) crc(result, buffer.position()));
        if (session != null) buffer.put(tag(result, buffer.position(), session));
        decode(result, session);
        return result;
    }

    static Frame decode(byte[] bytes, Session session) {
        int length = bytes.length;
        require(length >= OVERHEAD && length <= MAX, "LENGTH");
        ByteBuffer buffer = le(bytes);
        require(Short.toUnsignedInt(buffer.getShort()) == 0x55aa, "MAGIC");
        int major = buffer.get() & 255, minor = buffer.get() & 255;
        int type = buffer.get() & 255, flags = buffer.get() & 255;
        require(Short.toUnsignedInt(buffer.getShort()) == length, "LENGTH");
        long transport = Integer.toUnsignedLong(buffer.getInt());
        byte[] board = new byte[16];
        buffer.get(board);
        long epoch = buffer.getLong(), seq = buffer.getLong(), time = buffer.getLong();
        int payloadSize = Short.toUnsignedInt(buffer.getShort());
        int version = Short.toUnsignedInt(buffer.getShort());
        require(payloadSize == length - OVERHEAD, "LENGTH");
        int crcEnd = HEAD + payloadSize;
        require(crc(bytes, crcEnd) == Short.toUnsignedInt(buffer.getShort(crcEnd)), "CRC");
        require(major == 1 && minor == 0, "VERSION");
        require(TYPES.contains(type) && (flags & ~3) == 0 && time >= -1 && transport != 0, "FIELDS");
        byte[] nonce = new byte[16];
        buffer.get(nonce);
        byte[] receivedTag = Arrays.copyOfRange(bytes, crcEnd + 2, length);
        if (version == 0) {
            require(type <= 3 && epoch == 0 && seq == 0 && zero(nonce) && zero(receivedTag), "BOOTSTRAP");
        } else {
            require(session != null && version != 65535 && version == session.version
                    && !zero(board) && !zero(nonce) && Arrays.equals(nonce, session.nonce), "SESSION");
            require(MessageDigest.isEqual(receivedTag, tag(bytes, crcEnd + 2, session)), "TAG");
        }
        if (type == 1) require(payloadSize == 4, "HELLO_SIZE");
        if (type == 17 || type == 18 || type == 33 || type == 49 || type == 50) {
            require(epoch != 0 && seq != 0 && seq != -1 && !zero(board), "IDENTITY");
        }
        return new Frame(type, flags, transport, board, epoch, seq, time, version, nonce,
                Arrays.copyOfRange(bytes, HEAD, crcEnd));
    }

    private static byte[] tag(byte[] bytes, int end, Session session) {
        require(session.direction == 1 || session.direction == 2, "DIRECTION");
        return Crypto.hmac(session.key, DOMAIN, new byte[]{(byte) session.direction},
                Arrays.copyOf(bytes, end));
    }

    static void require(boolean condition, String code) {
        if (!condition) throw new IllegalArgumentException(code);
    }

    static final class Stream {
        enum State { SEEK, HEADER, BODY, VALIDATE }

        private final byte[] data = new byte[MAX];
        private final Session session;
        private final Consumer<Frame> control;
        private final Consumer<Frame> business;
        private int used, peak;
        private long started, last;
        private State state = State.SEEK;

        Stream(Session session, Consumer<Frame> control, Consumer<Frame> business) {
            this.session = session;
            this.control = control;
            this.business = business;
        }

        int buffered() { return used; }
        int peak() { return peak; }
        State state() { return state; }

        void tick(long now) {
            if (used > 0 && (now - started >= 1000 || now - last >= 100)) {
                used = 0;
                state = State.SEEK;
            }
        }

        void accept(byte value, long now) {
            tick(now);
            if (used == 0) started = now;
            last = now;
            data[used++] = value;
            peak = Math.max(peak, used);
            while (used > 0) {
                state = State.SEEK;
                int offset = 0;
                while (offset < used && ((data[offset] & 255) != 0xaa
                        || (offset + 1 < used && data[offset + 1] != 0x55))) offset++;
                discard(offset);
                if (used <= 1) return;
                state = State.HEADER;
                if (used < 8) return;
                int expected = Short.toUnsignedInt(le(data).getShort(6));
                if (expected < OVERHEAD || expected > MAX) {
                    discard(1);
                    continue;
                }
                if (used >= 54 && Short.toUnsignedInt(le(data).getShort(52)) + OVERHEAD != expected) {
                    discard(1);
                    continue;
                }
                if (used < HEAD) return;
                state = State.BODY;
                if (used < expected) return;
                state = State.VALIDATE;
                Frame frame;
                try {
                    frame = decode(Arrays.copyOf(data, expected), session);
                } catch (IllegalArgumentException failure) {
                    discard("CRC".equals(failure.getMessage()) ? 1 : expected);
                    continue;
                }
                discard(expected);
                if (frame.version == 0 || frame.type <= 4) control.accept(frame);
                else business.accept(frame);
            }
            state = State.SEEK;
        }

        private void discard(int count) {
            if (count > 0) {
                System.arraycopy(data, count, data, 0, used - count);
                used -= count;
            }
        }
    }
}
