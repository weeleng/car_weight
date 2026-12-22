package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import java.time.OffsetDateTime;

public record CollectionLedgerRespVO(CollectionTaskRespVO task, PageResult<Point> points,
                                     PageResult<Weighing> weighings, Totals totals) {
    public record Point(String id, String producerId, String servicePointId, String producerName, String pointName,
                        int sequenceNo, int result, String reason, OffsetDateTime resultAt) {}

    public record Weighing(String id, OffsetDateTime occurredAt, String review, String effectiveKg,
                           boolean uniqueCandidate) {}

    public record Totals(long records, long effectiveRecords, long qualityCount, String effectiveKg) {}
}
