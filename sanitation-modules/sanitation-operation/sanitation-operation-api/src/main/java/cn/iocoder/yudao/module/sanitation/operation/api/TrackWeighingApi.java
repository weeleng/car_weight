package cn.iocoder.yudao.module.sanitation.operation.api;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

public interface TrackWeighingApi {
    record Weighing(long vehicleId, Long historyId, LocalDateTime occurredAt, String timeQuality,
                    BigDecimal longitude, BigDecimal latitude, String coordinateSystem) {}

    Optional<Weighing> find(long tenant,long project,long weighingId);
}
