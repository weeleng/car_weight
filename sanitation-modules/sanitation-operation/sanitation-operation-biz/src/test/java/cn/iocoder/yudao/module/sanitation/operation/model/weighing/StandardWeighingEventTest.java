package cn.iocoder.yudao.module.sanitation.operation.model.weighing;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StandardWeighingEventTest {
    @Test
    void handlesSingleAndIndependentDoubleWithoutInventingAggregateDetails() {
        var empty = new WeightMeasurement(null, null, null);
        var unit = new WeightMeasurement(1422L, 1000L, 422L);
        var a = bin(1, unit);
        var b = bin(2, unit);
        assertEquals(new BigDecimal("0.422"), WeightMeasurement.kilograms(unit.netGrams()));
        assertEquals(1, projection(WeighingMode.SINGLE_BIN, List.of(a)).bins().size());
        assertEquals(2, projection(WeighingMode.DOUBLE_BIN_INDEPENDENT, List.of(a, b)).bins().size());
        assertThrows(IllegalArgumentException.class, () -> projection(WeighingMode.DOUBLE_BIN_AGGREGATE, List.of(a, b)));
        assertNull(projection(WeighingMode.DOUBLE_BIN_AGGREGATE, List.of(bin(1, empty), bin(2, empty)))
                .bins().get(0).weights().netGrams());
        assertThrows(IllegalArgumentException.class, () -> new WeightMeasurement(null, null, Long.MAX_VALUE));
    }

    private static BinMeasurement bin(int detail, WeightMeasurement weight) {
        return new BinMeasurement(detail, null, null, null, "UNKNOWN", null, null, "UNKNOWN", weight);
    }

    private static StandardWeighingEvent projection(WeighingMode mode, List<BinMeasurement> items) {
        return new StandardWeighingEvent(1, 1, 1, 1, null, null, Instant.EPOCH, "UNKNOWN",
                new WeightMeasurement(null, null, 844L), mode, MeasurementStatus.UNVERIFIED,
                null, null, null, null, null, "fixture", items);
    }
}
