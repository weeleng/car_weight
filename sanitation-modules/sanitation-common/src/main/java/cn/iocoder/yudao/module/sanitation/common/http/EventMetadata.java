package cn.iocoder.yudao.module.sanitation.common.http;

import java.time.OffsetDateTime;

/**
 * Internal DTO fragment. Absent readings remain null. The opaque references
 * carry no identity, authorization or deduplication policy.
 */
public record EventMetadata(ProtocolVersions versions, RequestCorrelation requestCorrelation,
                            SourceEventReference sourceEvent, WeightGrams weight,
                            OffsetDateTime observedAt) {

    public record RequestCorrelation(String value) {
    }

    public record SourceEventReference(String value) {
    }
}
