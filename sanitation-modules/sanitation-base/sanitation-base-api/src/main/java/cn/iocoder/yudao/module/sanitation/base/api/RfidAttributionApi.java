package cn.iocoder.yudao.module.sanitation.base.api;

import java.time.Instant;
import java.util.Objects;

public interface RfidAttributionApi {
    record Identification(String type, String namespace, byte[] value) {
        public Identification {
            Objects.requireNonNull(type);
            Objects.requireNonNull(namespace);
            if (value == null || value.length == 0 || value.length > 128 || type.length() > 32
                    || !type.matches("[A-Za-z0-9_.:-]+") || namespace.length() > 64
                    || !namespace.matches("[A-Za-z0-9_.:/-]+")) {
                throw new IllegalArgumentException("Invalid RFID logical key");
            }
            if ("ISO15693_UID".equals(type) && (!"GLOBAL".equals(namespace) || value.length != 8
                    || Byte.toUnsignedInt(value[0]) != 0xe0)) {
                throw new IllegalArgumentException("Invalid canonical ISO15693 UID");
            }
            value = value.clone();
        }

        @Override
        public byte[] value() {
            return value.clone();
        }
    }

    record Binding(long id, long projectId, long producerId, Long servicePointId, int capacityLiter,
                   String producerName, String servicePointName) {
    }

    Binding findAt(long tenantId, Identification identification, Instant occurredAt);
}
