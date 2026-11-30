package lab.vwcp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Map;

public final class Budget {
    private static final long EFFECTIVE = 13_414_400;
    private static volatile Object keep;

    private Budget() {}

    public static void main(String[] args) throws Exception {
        Path root = Files.createDirectories(Path.of(args[0]));
        if (args.length > 1 && args[1].equals("nor")) {
            capacity(root);
            return;
        }
        byte[] key = new byte[32], raw = new byte[4062], board = new byte[16], nonce = new byte[16];
        new SecureRandom().nextBytes(key);
        board[0] = 1;
        nonce[0] = 2;
        Wire.Session session = new Wire.Session(key, 1, 7, nonce);
        Wire.Frame frame = new Wire.Frame(17, 0, 1, board, 3, 1, -1, 7, nonce, new byte[3990]);
        byte[] encoded = Wire.encode(frame, session);
        time("java.encode.4096", 5000, () -> keep = Wire.encode(frame, session));
        time("java.decode.4096", 5000, () -> keep = Wire.decode(encoded, session));
        time("java.crc.4062", 5000, () -> keep = Wire.crc(raw, raw.length));
        time("java.hmac.4062", 5000, () -> keep = Crypto.hmac(key, raw));
        byte[] domain = Crypto.ascii("LAB-BENCH");
        for (String suite : new String[]{"SHA256withECDSAinP1363Format", "Ed25519"}) {
            var keys = Crypto.keys(suite.equals("Ed25519") ? suite : "EC");
            byte[] signature = Crypto.sign(suite, keys.getPrivate(), domain, raw);
            time(suite + ".sign", 400, () -> keep = Crypto.sign(suite, keys.getPrivate(), domain, raw));
            time(suite + ".verify", 400, () -> {
                if (!Crypto.verify(suite, keys.getPublic(), domain, raw, signature)) throw new AssertionError(suite);
            });
        }
    }

    private static void capacity(Path root) throws Exception {
        int dataSectors = Math.toIntExact(EFFECTIVE / Nor.SECTOR);
        for (int bytes : new int[]{128, 256, 512, 1024, 2048}) {
            Path image = root.resolve("nor-" + bytes);
            Files.deleteIfExists(image);
            // A full 16 MiB image uses 819 reserved data sectors past the usable budget.
            int total = 16 * 1024 * 1024 / Nor.SECTOR;
            long start = System.nanoTime();
            long programmed;
            int written = 0;
            try (Nor nor = new Nor(image, total, dataSectors + 2)) {
                long init = System.nanoTime();
                while (true) {
                    try {
                        nor.append(written + 1L, new byte[bytes], new byte[64], true);
                    } catch (java.io.IOException full) {
                        if (!"CRITICAL_FULL".equals(full.getMessage())) throw full;
                        break;
                    }
                    written++;
                }
                long done = System.nanoTime();
                int recovered = nor.scan().rows().size();
                int expected = dataSectors * ((Nor.SECTOR - Nor.SEGMENT) / Nor.stride(bytes));
                if (recovered != written || recovered != expected) throw new AssertionError("capacity");
                programmed = nor.programmed;
                System.out.printf(java.util.Locale.ROOT, "bytes=%d theoretical=%d actual=%d days200=%.3f days900=%.3f "
                                + "originalBytes=%d programmed=%d writeAmplification=%.4f occupied=%d initializesMs=%.1f "
                                + "writesMs=%.1f scanMs=%.1f reclaim=0%n",
                        bytes, EFFECTIVE / Nor.stride(bytes), recovered, recovered / 200.0, recovered / 900.0,
                        nor.logical, programmed, programmed / (double) nor.logical,
                        (long) dataSectors * Nor.SECTOR, (init - start) / 1e6, (done - init) / 1e6,
                        (System.nanoTime() - done) / 1e6);
            } finally {
                Files.deleteIfExists(image);
            }
        }

        Path image = root.resolve("reclaim");
        Files.deleteIfExists(image);
        try (Nor nor = new Nor(image, 4); Handoff.T1 t1 = new Handoff.T1(root.resolve("budget.db"))) {
            var board = Crypto.keys("Ed25519");
            byte[] domain = new byte[16], boardId = new byte[16], issuerId = new byte[16];
            domain[0] = 1;
            boardId[0] = 2;
            issuerId[0] = 3;
            var issuer = new Handoff.Issuer(issuerId, 1, Crypto.keys("Ed25519"));
            var trust = new Handoff.Trust(issuerId, Map.of(1, issuer.key().getPublic()));
            int cycles = 16, erased = 0;
            long nanos = 0;
            for (int seq = 1; seq <= cycles; seq++) {
                var event = Handoff.Event.seal(new Ledger.Identity(domain, boardId, 1, seq), -1, 0, 1,
                        new byte[3000], board);
                var row = nor.append(seq, event.original(), event.sealed(), true);
                t1.submit(event, board.getPublic(), ignored -> {});
                if (!nor.confirm(row, event, t1.issue(event, issuer, 0), trust)) throw new AssertionError("receipt");
                long begin = System.nanoTime();
                erased += nor.reclaim();
                nanos += System.nanoTime() - begin;
            }
            System.out.printf(java.util.Locale.ROOT, "reclaimCycles=%d erased=%d distribution=%s "
                            + "eraseBytesPerOriginalByte=%.4f totalReclaimMs=%.1f%n", cycles, erased,
                    Arrays.toString(nor.eraseCounts), erased * Nor.SECTOR / (double) nor.logical, nanos / 1e6);
        } finally {
            Files.deleteIfExists(image);
            Files.deleteIfExists(root.resolve("budget.db"));
        }
    }

    interface Work { void run() throws Exception; }

    private static void time(String name, int count, Work work) throws Exception {
        for (int i = 0; i < Math.min(1000, count); i++) work.run();
        double[] batches = new double[3];
        for (int i = 0; i < batches.length; i++) {
            long begin = System.nanoTime();
            for (int step = 0; step < count; step++) work.run();
            batches[i] = (System.nanoTime() - begin) / (1000.0 * count);
        }
        Arrays.sort(batches);
        System.out.printf(java.util.Locale.ROOT, "%s batches=%d x %d medianUs=%.3f%n", name, batches.length,
                count, batches[1]);
    }
}
