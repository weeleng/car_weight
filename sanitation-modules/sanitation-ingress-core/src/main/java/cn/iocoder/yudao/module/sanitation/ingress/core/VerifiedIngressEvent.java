package cn.iocoder.yudao.module.sanitation.ingress.core;

import cn.iocoder.yudao.module.sanitation.auth.core.AuthenticatedTerminal;
import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventOriginal;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

/** Immutable input to persistence. Instances are issued inside the ingress module. */
public final class VerifiedIngressEvent {
    public enum TimeStatus { PRESENT, MISSING, UNSUPPORTED_RULE, INVALID }

    record TimeProjection(TimeStatus status, String rule, Instant value) {
        TimeProjection {
            Objects.requireNonNull(status);
            if ((status == TimeStatus.PRESENT) != (value != null)
                    || (status == TimeStatus.UNSUPPORTED_RULE ? rule != null : rule == null || rule.isBlank())) {
                throw new IllegalArgumentException("Invalid device time projection");
            }
        }
    }

    @FunctionalInterface
    interface DeviceTimeParser {
        TimeProjection parse(ProtocolVersions versions, byte[] originalBytes);
    }

    private static final Instant MIN_MYSQL = Instant.parse("1000-01-01T00:00:00Z");
    private static final Instant MAX_MYSQL = Instant.parse("9999-12-31T23:59:59.999Z");
    private final SourceEventOriginal event;
    private final ProtocolVersions versions;
    private final AuthenticatedTerminal terminal;
    private final ResolvedSourceScope scope;
    private final Instant serverObservedAt;
    private final TimeProjection deviceTime;

    VerifiedIngressEvent(SourceEventOriginal event, ProtocolVersions versions, AuthenticatedTerminal terminal,
                         ResolvedSourceScope scope, Instant serverObservedAt, DeviceTimeParser parser) {
        this.event = Objects.requireNonNull(event);
        this.versions = Objects.requireNonNull(versions);
        this.terminal = Objects.requireNonNull(terminal);
        this.scope = Objects.requireNonNull(scope);
        this.serverObservedAt = Objects.requireNonNull(serverObservedAt).truncatedTo(ChronoUnit.MILLIS);
        if (!representable(this.serverObservedAt)) {
            throw new IllegalArgumentException("Server observation is outside persistence range");
        }
        var parsed = Objects.requireNonNull(parser.parse(versions, event.original().copyBytes()));
        this.deviceTime = parsed.value() == null || representable(parsed.value())
                ? parsed : new TimeProjection(TimeStatus.INVALID, parsed.rule(), null);
    }

    static TimeProjection unsupportedDeviceTime(ProtocolVersions versions, byte[] originalBytes) {
        return new TimeProjection(TimeStatus.UNSUPPORTED_RULE, null, null);
    }

    private static boolean representable(Instant value) {
        return !value.isBefore(MIN_MYSQL) && !value.isAfter(MAX_MYSQL) && value.getNano() % 1_000_000 == 0;
    }

    public SourceEventOriginal event() { return event; }
    public ProtocolVersions versions() { return versions; }
    public AuthenticatedTerminal terminal() { return terminal; }
    public ResolvedSourceScope scope() { return scope; }
    public Instant serverObservedAt() { return serverObservedAt; }
    public Optional<Instant> deviceEventTime() { return Optional.ofNullable(deviceTime.value()); }
    public TimeStatus deviceTimeStatus() { return deviceTime.status(); }
    public Optional<String> deviceTimeRule() { return Optional.ofNullable(deviceTime.rule()); }
}
