package cn.iocoder.yudao.module.sanitation.event.service.ingest;

/** Internal persistence result. No timing-dependent processing or wire acknowledgement is implied. */
public enum IngestResult {
    COMMITTED,
    DUPLICATE_COMMITTED,
    REJECTED,
    EXTERNAL_TRANSACTION,
    UNAVAILABLE
}
