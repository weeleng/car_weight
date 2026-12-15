package cn.iocoder.yudao.module.sanitation.event.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties("yudao.sanitation.ingest-relay")
public record IngestRelayProperties(boolean enabled, List<Long> tenants, @DefaultValue("100") int batchSize,
                                   @DefaultValue("10s") Duration confirmTimeout,
                                   @DefaultValue("60s") Duration lease,
                                   @DefaultValue("5s") Duration retryDelay,
                                   @DefaultValue("10") int maxAttempts) {
    public IngestRelayProperties {
        tenants = tenants == null ? List.of() : List.copyOf(tenants);
        if (enabled && (tenants.isEmpty() || tenants.stream().anyMatch(id -> id <= 0)
                || batchSize < 1 || batchSize > 100 || maxAttempts < 1 || maxAttempts > 10
                || !positive(confirmTimeout) || !positive(lease) || !positive(retryDelay)
                || lease.compareTo(confirmTimeout) <= 0)) {
            throw new IllegalArgumentException("Invalid isolated relay configuration");
        }
    }

    private static boolean positive(Duration time) {
        return time != null && !time.isNegative() && !time.isZero();
    }
}
