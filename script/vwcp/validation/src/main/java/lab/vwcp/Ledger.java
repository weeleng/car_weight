package lab.vwcp;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HexFormat;

/** Persistent lab sequence allocator. One process owns a board image at a time. */
final class Ledger {
    static final long LAST = -2L;
    private final Path storage, anchor;
    private final int block;
    private long epoch, high, next, writes;

    Ledger(Path storage, Path anchor, int block) throws IOException {
        Wire.require(block > 0, "BLOCK_SIZE");
        this.storage = storage;
        this.anchor = anchor;
        this.block = block;
        long[] selected = null;
        for (int i = 0; i < 2; i++) {
            long[] state = read(copy(i));
            if (state != null && (selected == null || Long.compareUnsigned(state[1], selected[1]) > 0)) {
                selected = state;
            }
        }
        if (selected == null) throw new IOException("QUARANTINE_METADATA");
        epoch = selected[0];
        high = selected[1];
        if (anchor != null) {
            long[] trusted = read(anchor);
            if (trusted == null || epoch != trusted[0] || high != trusted[1]) {
                throw new IOException("QUARANTINE_WATERMARK");
            }
        }
        next = high + 1;
    }

    static void provision(Path storage, Path anchor, long epoch, long high) throws IOException {
        Wire.require(epoch != 0 && high != -1, "PROVISION");
        Files.createDirectories(storage);
        durable(storage.resolve("a"), encode(epoch, high));
        durable(storage.resolve("b"), encode(epoch, high));
        if (anchor != null) durable(anchor, encode(epoch, high));
    }

    synchronized long allocate() throws IOException {
        if (next == -1) throw new IOException("EPOCH_EXHAUSTED");
        if (Long.compareUnsigned(next, high) > 0) {
            long end = high + block;
            if (Long.compareUnsigned(end, high) <= 0 || end == -1) end = LAST;
            // Independent monotonic state must advance first, or issuance fails closed on recovery.
            // This file is a lab model, with no physical guarantee of monotonicity.
            try {
                if (anchor != null) durable(anchor, encode(epoch, end));
                durable(copy(0), encode(epoch, end));
                durable(copy(1), encode(epoch, end));
            } catch (IOException failure) {
                next = -1; // Do not allow retry on a potentially inconsistent in-memory image.
                throw failure;
            }
            high = end;
            writes++;
        }
        return next++;
    }

    long epoch() { return epoch; }
    long reservations() { return writes; }
    private Path copy(int i) { return storage.resolve(i == 0 ? "a" : "b"); }

    static void durable(Path target, byte[] bytes) throws IOException {
        Path temporary = Files.createTempFile(target.toAbsolutePath().getParent(), ".lab-", ".tmp");
        try {
            try (FileChannel out = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                ByteBuffer data = ByteBuffer.wrap(bytes);
                while (data.hasRemaining()) out.write(data);
                out.force(true);
            }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            try (FileChannel directory = FileChannel.open(target.toAbsolutePath().getParent(), StandardOpenOption.READ)) {
                directory.force(true);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static byte[] encode(long epoch, long high) {
        byte[] data = new byte[18];
        Wire.le(data).putLong(epoch).putLong(high).putShort((short) Wire.crc(data, 16));
        return data;
    }

    private static long[] read(Path path) throws IOException {
        if (!Files.exists(path) || Files.size(path) != 18) return null;
        byte[] data = Files.readAllBytes(path);
        ByteBuffer b = Wire.le(data);
        long epoch = b.getLong(), high = b.getLong();
        return epoch != 0 && high != -1 && Short.toUnsignedInt(b.getShort()) == Wire.crc(data, 16)
                ? new long[]{epoch, high} : null;
    }

    record Identity(byte[] domain, byte[] board, long epoch, long seq) {
        Identity {
            Wire.require(domain.length == 16 && !Wire.zero(domain) && board.length == 16 && !Wire.zero(board)
                    && epoch != 0 && seq != 0 && seq != -1, "IDENTITY");
            domain = domain.clone();
            board = board.clone();
        }

        byte[] bytes() {
            return Wire.le(new byte[48]).put(domain).put(board).putLong(epoch).putLong(seq).array();
        }

        String key() { return HexFormat.of().formatHex(bytes()); }
    }
}
