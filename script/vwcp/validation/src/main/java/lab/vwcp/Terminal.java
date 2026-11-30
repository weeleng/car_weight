package lab.vwcp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** Logical terminal only. The board and the authority own their separate key material. */
final class Terminal {
    static final class Access {
        private String primary, config;

        Access(String primary) { this.primary = primary; }

        synchronized void transfer(String current, String next) {
            Wire.require(primary.equals(current), "NOT_PRIMARY");
            primary = next;
            config = null;
        }

        synchronized boolean config(String terminal) {
            if (!primary.equals(terminal) || (config != null && !config.equals(terminal))) return false;
            config = terminal;
            return true;
        }

        synchronized boolean upload(String terminal, boolean trustedHistory) {
            return primary.equals(terminal) || trustedHistory;
        }
    }

    private final String name;
    private final Path cache;
    boolean online = true, connected = true, revoked, history;

    Terminal(String name, Path cache) throws IOException {
        this.name = name;
        this.cache = Files.createDirectories(cache);
    }

    void copy(Handoff.Event event, Wire.Frame frame, boolean historical) throws IOException {
        Wire.require(connected && !revoked && (!historical || history), "READ_DENIED");
        byte[] bytes = frame.payload();
        Wire.require(frame.version() != 0 && (frame.type() == 17 || frame.type() == 33)
                && Arrays.equals(frame.board(), event.id().board()) && frame.epoch() == event.id().epoch()
                && frame.seq() == event.id().seq() && bytes.length >= 64 && Arrays.equals(Arrays.copyOf(bytes, bytes.length - 64), event.original())
                && Arrays.equals(Arrays.copyOfRange(bytes, bytes.length - 64, bytes.length), event.sealed()),
                "COPY_MISMATCH");
        Ledger.durable(path(event, ".event"), bytes);
    }

    boolean canUpload(Access access, Handoff.Event event, boolean historical) {
        return online && !revoked && access.upload(name, historical && history) && Files.exists(path(event, ".event"));
    }

    void cacheAck(Handoff.Event event, byte[] ack) throws IOException {
        Ledger.durable(path(event, ".forward"), ack);
    }

    byte[] pendingAck(Handoff.Event event) throws IOException {
        Wire.require(connected, "DISCONNECTED");
        return Files.readAllBytes(path(event, ".forward"));
    }

    Path path(Handoff.Event event, String suffix) { return cache.resolve(event.id().key() + suffix); }
}
