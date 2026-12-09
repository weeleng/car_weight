package cn.iocoder.yudao.module.sanitation.common.http;

import java.util.List;

/**
 * Non-authoritative response fragment. Transport status and event results
 * are carried independently without assigning success or retry semantics.
 */
public record ResponseParts<R>(int httpStatus, List<R> eventResults) {

    public ResponseParts {
        if (httpStatus < 100 || httpStatus > 599) {
            throw new IllegalArgumentException("Expected an HTTP status in the range 100 through 599");
        }
        eventResults = List.copyOf(eventResults);
    }
}
