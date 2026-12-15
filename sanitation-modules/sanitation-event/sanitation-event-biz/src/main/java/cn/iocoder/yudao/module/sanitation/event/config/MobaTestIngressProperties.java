package cn.iocoder.yudao.module.sanitation.event.config;

import cn.iocoder.yudao.module.sanitation.common.http.ProtocolVersions;
import cn.iocoder.yudao.module.sanitation.common.http.SourceEventId;
import cn.iocoder.yudao.module.sanitation.common.http.Unsigned64;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@ConfigurationProperties("yudao.sanitation.moba-test")
public record MobaTestIngressProperties(boolean enabled, String issuer, String epoch, List<Binding> bindings) {
    public static final ProtocolVersions ISOLATED_VERSIONS = new ProtocolVersions(1, "MOBA-ISOLATED", "MOBA-4");

    public record Binding(String scaleId, String terminalUid, String deviceUid,
                          long tenantId, long projectId, long vehicleId, String eventSeq) {
        public Binding {
            if (scaleId == null || scaleId.isBlank() || terminalUid == null || terminalUid.isBlank()
                    || tenantId <= 0 || projectId <= 0 || vehicleId <= 0) {
                throw new IllegalArgumentException("Invalid isolated MOBA mapping");
            }
            Objects.requireNonNull(deviceUid);
            Unsigned64.parse(eventSeq);
        }
    }

    public MobaTestIngressProperties {
        bindings = bindings == null ? List.of() : List.copyOf(bindings);
        if (enabled) {
            if (!"MOBA-TEST".equals(issuer) || !"0".equals(epoch) || bindings.isEmpty()
                    || bindings.stream().map(Binding::scaleId).distinct().count() != bindings.size()
                    || bindings.stream().map(Binding::deviceUid).distinct().count() != bindings.size()
                    || bindings.stream().map(Binding::terminalUid).distinct().count() != bindings.size()) {
                throw new IllegalArgumentException("Invalid isolated MOBA identity policy");
            }
            for (var binding : bindings) {
                new SourceEventId(issuer, binding.deviceUid(), Unsigned64.parse(epoch), Unsigned64.parse(binding.eventSeq()));
            }
        }
    }

    public Optional<Binding> find(String scaleId) {
        return enabled ? bindings.stream().filter(b -> b.scaleId().equals(scaleId)).findFirst() : Optional.empty();
    }
}
