package cn.iocoder.yudao.module.sanitation.common.http;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** ISO offset time codec. Business absolute time can be obtained with toInstant(). */
public final class OffsetTimeCodec {

    private OffsetTimeCodec() {
    }

    public static OffsetDateTime parse(String text) {
        return OffsetDateTime.parse(Objects.requireNonNull(text, "text"), DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    public static String format(OffsetDateTime value) {
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Objects.requireNonNull(value, "value"));
    }
}
