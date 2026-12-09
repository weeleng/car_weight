package cn.iocoder.yudao.module.sanitation.common.http;

import java.util.Objects;

/** Logical source identity. Epoch identifies an issuance generation, independent of time. */
public record SourceEventId(String issuer, String deviceUid, Unsigned64 epoch, Unsigned64 eventSeq) {

    public SourceEventId {
        validateIdentifier(issuer, "issuer");
        validateIdentifier(deviceUid, "deviceUid");
        Objects.requireNonNull(epoch, "epoch");
        Objects.requireNonNull(eventSeq, "eventSeq");
    }

    private static void validateIdentifier(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isEmpty() || value.length() > 64) {
            throw new IllegalArgumentException(field + " must contain 1 to 64 ASCII characters");
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!(c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9'
                    || c == '.' || c == '_' || c == ':' || c == '-')) {
                throw new IllegalArgumentException(field + " contains an invalid character");
            }
        }
    }
}
