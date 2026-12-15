package cn.iocoder.yudao.module.sanitation.operation.model.weighing;

import java.util.Objects;

public record BinMeasurement(int detailNo, String binPosition, String identificationType,
                             byte[] identificationValue, String identificationStatus, Long producerId,
                             Long servicePointId, String attributionStatus, WeightMeasurement weights) {
    public BinMeasurement {
        if (detailNo <= 0) throw new IllegalArgumentException("Invalid bin detail number");
        Objects.requireNonNull(identificationStatus);
        Objects.requireNonNull(attributionStatus);
        Objects.requireNonNull(weights);
        identificationValue = identificationValue == null ? null : identificationValue.clone();
    }

    @Override
    public byte[] identificationValue() {
        return identificationValue == null ? null : identificationValue.clone();
    }
}
