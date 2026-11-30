package lab.vwcp;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;

/** File-backed page/sector model. Faults are injected at persisted byte boundaries. */
final class Nor implements AutoCloseable {
    static final int SECTOR = 4096, PAGE = 256, SEGMENT = 16, EXTRA = 152, MIN_SECTORS = 4;
    private static final int SECTOR_MAGIC = 0x31474553, ROW_MAGIC = 0x31574f52;
    private static final byte[] ERASED = new byte[SECTOR];
    static { Arrays.fill(ERASED, (byte) 0xff); }

    private final RandomAccessFile image;
    private final int sectors;
    private final int usableEnd;
    final int[] eraseCounts;
    long programmed, logical;
    int cursor = 2;
    private int budget = -1;

    record Row(int offset, int size, long seq, byte[] raw, byte[] seal, boolean confirmed) {}
    record Segment(List<Row> rows, int tail, boolean erased, boolean isolated) {}
    record Scan(List<Row> rows, int isolated) {}

    enum Category { CRITICAL, TELEMETRY, UNKNOWN }

    /** Admission policy experiment only. An uncertain classification preserves critical handling. */
    static final class Pressure {
        private boolean high;

        boolean admit(Category type, int percentUsed) {
            Wire.require(percentUsed >= 0 && percentUsed <= 100, "USAGE");
            if (percentUsed >= 80) high = true;
            if (percentUsed <= 60) high = false;
            return type != Category.TELEMETRY || !high;
        }

        boolean alarm() { return high; }
    }

    Nor(Path file, int sectors) throws IOException {
        this(file, sectors, sectors);
    }

    Nor(Path file, int sectors, int usableEnd) throws IOException {
        Wire.require(usableEnd >= MIN_SECTORS && usableEnd <= sectors, "USABLE_SECTORS");
        this.sectors = sectors;
        this.usableEnd = usableEnd;
        eraseCounts = new int[sectors];
        Wire.require(sectors >= MIN_SECTORS, "SECTORS");
        boolean existing = Files.exists(file);
        image = new RandomAccessFile(file.toFile(), "rw");
        if (!existing) {
            for (int i = 0; i < sectors; i++) image.write(ERASED);
            force();
        } else if (image.length() != (long) sectors * SECTOR) {
            image.close();
            throw new IOException("IMAGE_SIZE");
        }
    }

    void failAfter(int bytes) { budget = bytes; }

    byte[] read(int offset, int size) throws IOException {
        byte[] result = new byte[size];
        image.seek(offset);
        image.readFully(result);
        return result;
    }

    private void write(int offset, byte[] bytes) throws IOException {
        int count = budget < 0 ? bytes.length : Math.min(budget, bytes.length);
        image.seek(offset);
        image.write(bytes, 0, count);
        if (budget >= 0) {
            budget -= count;
            if (count != bytes.length || budget == 0) {
                force();
                throw new IOException("INJECTED_STORAGE_FAULT");
            }
        }
    }

    private void force() throws IOException { image.getFD().sync(); }

    void program(int offset, byte[] bytes) throws IOException {
        Wire.require(offset >= 0 && bytes.length > 0 && (long) offset + bytes.length <= image.length()
                && offset % PAGE + bytes.length <= PAGE, "PAGE");
        byte[] old = read(offset, bytes.length);
        for (int i = 0; i < bytes.length; i++) {
            Wire.require((old[i] & bytes[i]) == bytes[i], "NEEDS_ERASE");
        }
        programmed += budget < 0 ? bytes.length : Math.min(budget, bytes.length);
        write(offset, bytes);
    }

    private void pages(int offset, byte[] bytes) throws IOException {
        for (int i = 0; i < bytes.length;) {
            int size = Math.min(PAGE - (offset + i) % PAGE, bytes.length - i);
            program(offset + i, Arrays.copyOfRange(bytes, i, i + size));
            i += size;
        }
        force();
    }

    private void erase(int sector) throws IOException {
        eraseCounts[sector]++;
        write(sector * SECTOR, ERASED);
        force();
    }

    static int stride(int size) { return (size + EXTRA + 7) & ~7; }

    Row append(long seq, byte[] raw, byte[] seal, boolean critical) throws IOException {
        Wire.require(seq != 0 && seq != -1 && seal.length == 64 && raw.length <= SECTOR - SEGMENT - EXTRA,
                "RECORD_SIZE");
        int stop = critical ? usableEnd : usableEnd - 1;
        if (cursor >= stop) cursor = 2;
        int available = stop - 2;
        for (int i = 0; i < available; i++) {
            int sector = cursor;
            Segment segment = segment(sector);
            if (!segment.isolated && segment.tail + stride(raw.length) <= SECTOR) {
                int base = sector * SECTOR;
                if (segment.erased) {
                    byte[] header = new byte[SEGMENT];
                    Wire.le(header).putInt(SECTOR_MAGIC).putInt(1).putInt(sector).putInt(crc(header, 12));
                    pages(base, header);
                }
                return appendAt(base + segment.tail, seq, raw, seal);
            }
            cursor = 2 + (cursor - 1) % available;
        }
        throw new IOException(critical ? "CRITICAL_FULL" : "TELEMETRY_RESERVE");
    }

    private Row appendAt(int offset, long seq, byte[] raw, byte[] seal) throws IOException {
        byte[] header = new byte[32];
        Wire.le(header).putInt(ROW_MAGIC).putInt(raw.length).putLong(seq);
        byte[] record = new byte[32 + raw.length + 32 + 64 + 4];
        ByteBuffer buffer = Wire.le(record);
        buffer.put(header).put(raw).put(Crypto.sha256(raw)).put(seal).putInt(crc(record, record.length - 4));
        pages(offset, header);
        if (raw.length > 0) pages(offset + 32, raw);
        int digest = 32 + raw.length;
        pages(offset + digest, Arrays.copyOfRange(record, digest, digest + 32));
        pages(offset + digest + 32, seal);
        pages(offset + record.length - 4, Arrays.copyOfRange(record, record.length - 4, record.length));
        // Four programmed zero bytes mean complete, so a torn marker cannot publish a record.
        pages(offset + record.length, new byte[4]);
        logical += raw.length;
        return new Row(offset, raw.length, seq, raw.clone(), seal.clone(), false);
    }

    private static int crc(byte[] bytes, int length) {
        CRC32 checksum = new CRC32();
        checksum.update(bytes, 0, length);
        return (int) checksum.getValue();
    }

    private Segment segment(int sector) throws IOException {
        byte[] data = read(sector * SECTOR, SECTOR);
        if (Arrays.equals(data, ERASED)) return new Segment(List.of(), SEGMENT, true, false);
        List<Row> rows = new ArrayList<>();
        ByteBuffer b = Wire.le(data);
        if (b.getInt(0) != SECTOR_MAGIC || b.getInt(4) != 1 || b.getInt(8) != sector || b.getInt(12) != crc(data, 12)) {
            return new Segment(rows, SECTOR, false, true);
        }
        int offset = SEGMENT;
        while (offset < SECTOR) {
            if (Arrays.mismatch(data, offset, SECTOR, ERASED, offset, SECTOR) == -1) {
                return new Segment(rows, offset, false, false);
            }
            if (offset + EXTRA > SECTOR || b.getInt(offset) != ROW_MAGIC) break;
            int size = b.getInt(offset + 4);
            long seq = b.getLong(offset + 8);
            if (size < 0 || size > SECTOR - offset - EXTRA || seq == 0 || seq == -1
                    || offset + stride(size) > SECTOR) break;
            int digest = offset + 32 + size;
            int checksum = digest + 96;
            byte[] raw = Arrays.copyOfRange(data, offset + 32, digest);
            if (b.getInt(checksum + 4) != 0 || b.getInt(checksum) != crc(
                    Arrays.copyOfRange(data, offset, checksum), checksum - offset)
                    || !Arrays.equals(Crypto.sha256(raw), Arrays.copyOfRange(data, digest, digest + 32))) break;
            rows.add(new Row(sector * SECTOR + offset, size, seq, raw,
                    Arrays.copyOfRange(data, digest + 32, checksum), b.getInt(checksum + 8) == 0));
            offset += stride(size);
        }
        return new Segment(rows, SECTOR, false, true);
    }

    Scan scan() throws IOException {
        List<Row> rows = new ArrayList<>();
        int isolated = 0;
        for (int sector = 2; sector < sectors; sector++) {
            Segment segment = segment(sector);
            rows.addAll(segment.rows);
            if (segment.isolated) isolated++;
        }
        return new Scan(rows, isolated);
    }

    boolean confirm(Row row, Handoff.Event event, byte[] ack, Handoff.Trust trust)
            throws IOException, GeneralSecurityException {
        if (!Arrays.equals(row.raw, event.original()) || !Arrays.equals(row.seal, event.sealed())
                || row.seq != event.id().seq() || !Handoff.verifyAck(ack, event, trust)) return false;
        Segment segment = segment(row.offset / SECTOR);
        for (Row current : segment.rows) {
            if (current.offset == row.offset && current.seq == row.seq && Arrays.equals(current.raw, row.raw)
                    && Arrays.equals(current.seal, row.seal)) {
                if (!current.confirmed) pages(row.offset + 136 + row.size, new byte[4]);
                return true;
            }
        }
        return false;
    }

    int reclaim() throws IOException {
        int count = 0;
        for (int sector = 2; sector < sectors; sector++) {
            Segment candidate = segment(sector);
            if (!candidate.isolated && !candidate.rows.isEmpty() && candidate.rows.stream().allMatch(Row::confirmed)) {
                erase(sector);
                count++;
            }
        }
        if (count > 0) cursor = 2 + (cursor - 1) % (usableEnd - 2);
        return count;
    }

    @Override public void close() throws IOException { image.close(); }
}
