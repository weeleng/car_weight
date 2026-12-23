package cn.iocoder.yudao.module.sanitation.operation.api;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Scoped immutable source facts for billing. Requires a caller-owned transaction. */
public interface BillingSourceApi {
    record Header(long weighingId, LocalDateTime occurredAt, LocalDateTime receivedAt,
                  String timeQuality, boolean trustedVehicle, String wasteType, String mode,
                  Long reviewId, Integer reviewRevision, String decision, BigDecimal reviewedWeight,
                  int reviewDetailCount, Delivery delivery, List<Detail> details) {
        public Header {
            details = List.copyOf(details);
        }
    }

    record Detail(long id, int detailNo, Integer reviewedDetailNo, BigDecimal reviewedWeight,
                  String attributionState, Long producerId, String producerName,
                  Long servicePointId, String servicePointName) {}

    record Delivery(long id, long revisionId, String basisDigest) {}

    List<Header> listScope(long tenant, long project, LocalDateTime start, LocalDateTime end, int limit);

    List<Header> readClaims(long tenant, long project, List<Long> ids);
}
