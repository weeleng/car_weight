package cn.iocoder.yudao.module.sanitation.operation.model.weighing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** A projection of a previously accepted original. Ownership comes from the INGEST record. */
public record StandardWeighingEvent(long sourceEventId, long tenantId, long projectId, long vehicleId,
                                    Instant occurredAt, Instant sourceRecordAt, Instant receivedAt, String timeQuality,
                                    WeightMeasurement weights, WeighingMode mode, MeasurementStatus status,
                                    BigDecimal longitude, BigDecimal latitude, String coordinateSystem,
                                    String sourceStatus, String sourceErrorCode, String projectionVersion,
                                    List<BinMeasurement> bins) {
    public StandardWeighingEvent {
        if (sourceEventId <= 0 || tenantId <= 0 || projectId <= 0 || vehicleId <= 0) {
            throw new IllegalArgumentException("Expected trusted ownership");
        }
        Objects.requireNonNull(receivedAt);
        Objects.requireNonNull(timeQuality);
        Objects.requireNonNull(weights);
        Objects.requireNonNull(mode);
        Objects.requireNonNull(status);
        Objects.requireNonNull(projectionVersion);
        bins = List.copyOf(bins);
        if (new HashSet<>(bins.stream().map(BinMeasurement::detailNo).toList()).size() != bins.size()
                || bins.size() > 2
                || (mode == WeighingMode.SINGLE_BIN && bins.size() != 1)
                || (mode == WeighingMode.DOUBLE_BIN_INDEPENDENT && bins.size() != 2)) {
            throw new IllegalArgumentException("Invalid bin details");
        }
        if (mode == WeighingMode.DOUBLE_BIN_AGGREGATE && bins.stream().anyMatch(b ->
                b.weights().grossGrams() != null || b.weights().tareGrams() != null || b.weights().netGrams() != null)) {
            throw new IllegalArgumentException("Aggregate weight cannot be attributed to a bin");
        }
    }
}
