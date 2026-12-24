package cn.iocoder.yudao.module.sanitation.event.config;

import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventId;
import cn.iocoder.yudao.module.sanitation.common.http.Unsigned64;
import cn.iocoder.yudao.module.sanitation.event.api.message.TrackIngestRoute;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

@ConfigurationProperties("yudao.sanitation.track-test")
public record TrackTestIngressProperties(boolean enabled, List<Binding> bindings) {
    public static final ProtocolVersions VERSIONS = new ProtocolVersions(1, "TRACK-ISOLATED", "TRACK-1");
    public static final String PROFILE = "sanitation-test & !prod & !production";

    public record Binding(String alias, String issuer, String deviceUid, String terminalUid,
                          long tenantId, long projectId, long vehicleId) {}

    public TrackTestIngressProperties {
        bindings = bindings == null ? List.of() : List.copyOf(bindings);
        if (enabled && bindings.isEmpty()) throw new IllegalArgumentException("Track isolation bindings required");
        var aliases = new HashSet<String>();
        var sources = new HashSet<List<String>>();
        for (var b : bindings) {
            if (b.alias() == null || !b.alias().matches("[A-Za-z0-9_-]{1,64}") || !aliases.add(b.alias())
                    || TrackIngestRoute.sourceKind(b.issuer()) < 0 || b.deviceUid() == null
                    || b.terminalUid() == null || b.terminalUid().isBlank()
                    || !sources.add(List.of(b.issuer(), b.deviceUid()))
                    || b.tenantId() <= 0 || b.projectId() <= 0 || b.vehicleId() <= 0) {
                throw new IllegalArgumentException("Invalid or ambiguous track binding");
            }
            new SourceEventId(b.issuer(), b.deviceUid(), Unsigned64.parse("0"), Unsigned64.parse("0"));
        }
    }

    public Optional<Binding> find(String alias) {
        return bindings.stream().filter(b -> b.alias().equals(alias)).findFirst();
    }
}
