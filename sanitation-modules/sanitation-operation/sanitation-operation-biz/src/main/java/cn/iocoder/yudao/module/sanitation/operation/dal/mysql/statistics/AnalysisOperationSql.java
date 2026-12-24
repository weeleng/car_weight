package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics;

final class AnalysisOperationSql {
    private AnalysisOperationSql() {}

    static final String WEIGHING_COVERAGE = """
            SELECT COUNT(CASE WHEN v.decision IN ('CONFIRMED','CORRECTED') THEN 1 END) AS effectiveCount,
                   COUNT(CASE WHEN v.decision IN ('CONFIRMED','CORRECTED')
                       AND v.reviewed_net_weight IS NOT NULL THEN 1 END) AS knownCount,
                   COUNT(CASE WHEN v.decision IN ('CONFIRMED','CORRECTED')
                       AND v.reviewed_net_weight IS NULL THEN 1 END) AS unknownCount
            FROM sanitation_weighing_record w
            LEFT JOIN sanitation_weighing_review v ON v.tenant_id=w.tenant_id AND v.project_id=w.project_id
                AND v.weighing_id=w.id AND v.deleted=0 AND v.revision=(
                    SELECT MAX(h.revision) FROM sanitation_weighing_review h
                    WHERE h.tenant_id=w.tenant_id AND h.project_id=w.project_id
                      AND h.weighing_id=w.id AND h.deleted=0)
            WHERE w.tenant_id=#{tenant} AND w.project_id=#{project} AND w.deleted=0
              AND w.occurred_at IS NOT NULL
              AND COALESCE(w.time_quality,'')='VERIFIED_DEVICE_TIME'
              AND w.vehicle_history_id IS NOT NULL
              AND w.occurred_at >= #{fromUtc} AND w.occurred_at < #{toUtc}
            """;

    static final String TASK_STATUS = """
            SELECT COUNT(*) AS totalCount,
                   COUNT(CASE WHEN status=0 THEN 1 END) AS waitingCount,
                   COUNT(CASE WHEN status=1 THEN 1 END) AS runningCount,
                   COUNT(CASE WHEN status=2 THEN 1 END) AS completedCount,
                   COUNT(CASE WHEN status=3 THEN 1 END) AS cancelledCount,
                   COUNT(CASE WHEN status IS NULL OR status NOT IN (0,1,2,3) THEN 1 END) AS invalidCount
            FROM sanitation_collection_task
            WHERE tenant_id=#{tenant} AND project_id=#{project} AND deleted=0
              AND work_date >= #{monthStart} AND work_date < #{monthEnd}
            """;

    static final String TASK_POINT_RESULTS = """
            SELECT COUNT(p.id) AS eligibleCount,
                   COUNT(CASE WHEN p.result_status=0 THEN 1 END) AS pendingCount,
                   COUNT(CASE WHEN p.result_status=1 THEN 1 END) AS collectedCount,
                   COUNT(CASE WHEN p.result_status=2 THEN 1 END) AS noWasteCount,
                   COUNT(CASE WHEN p.result_status=3 THEN 1 END) AS closedCount,
                   COUNT(CASE WHEN p.result_status=4 THEN 1 END) AS incompleteCount,
                   COUNT(CASE WHEN p.result_status IS NULL OR p.result_status NOT IN (0,1,2,3,4) THEN 1 END) AS invalidCount
            FROM sanitation_collection_task t
            JOIN sanitation_collection_task_point p ON p.tenant_id=t.tenant_id
                AND p.project_id=t.project_id AND p.task_id=t.id
            WHERE t.tenant_id=#{tenant} AND t.project_id=#{project} AND t.deleted=0 AND t.status<>3
              AND t.work_date >= #{monthStart} AND t.work_date < #{monthEnd}
              AND p.deleted=0 AND p.active=1
            """;

    static final String DELIVERY_BATCHES = """
            SELECT COUNT(*) AS totalCount,
                   COUNT(CASE WHEN status=0 THEN 1 END) AS draftCount,
                   COUNT(CASE WHEN status=1 THEN 1 END) AS transitCount,
                   COUNT(CASE WHEN status=2 THEN 1 END) AS deliveredCount,
                   COUNT(CASE WHEN status=3 THEN 1 END) AS cancelledCount,
                   COUNT(CASE WHEN status IS NULL OR status NOT IN (0,1,2,3) THEN 1 END) AS invalidCount
            FROM sanitation_transport_batch
            WHERE tenant_id=#{tenant} AND project_id=#{project} AND deleted=0
              AND work_date >= #{monthStart} AND work_date < #{monthEnd}
            """;

    private static final String ACCEPTED_SCOPE = """
            FROM sanitation_delivery_record d
            JOIN sanitation_transport_batch b ON b.tenant_id=d.tenant_id
                AND b.project_id=d.project_id AND b.id=d.batch_id AND b.deleted=0
            JOIN sanitation_delivery_revision r ON r.tenant_id=d.tenant_id
                AND r.project_id=d.project_id AND r.delivery_id=d.id AND r.deleted=0
                AND r.revision=(
                    SELECT MAX(n.revision) FROM sanitation_delivery_revision n
                    WHERE n.tenant_id=d.tenant_id AND n.project_id=d.project_id
                      AND n.delivery_id=d.id AND n.deleted=0)
            WHERE d.tenant_id=#{tenant} AND d.project_id=#{project} AND d.deleted=0
              AND d.status=2 AND r.result_status=2 AND r.facility_id=b.facility_id
              AND r.business_time >= #{fromUtc} AND r.business_time < #{toUtc}
            """;

    static final String DELIVERY_ACCEPTED = """
            SELECT COUNT(*) AS acceptedCount,
                   COUNT(r.received_net_weight) AS receivedKnownCount,
                   COUNT(*) - COUNT(r.received_net_weight) AS receivedUnknownCount,
                   CASE WHEN COUNT(*)=0 THEN 0 ELSE SUM(r.received_net_weight) END AS receivedKnownKg,
                   COUNT(CASE WHEN r.reconciliation_status=2 AND r.pending_count=0
                       AND r.received_net_weight IS NOT NULL AND r.effective_kg IS NOT NULL
                       AND r.difference_kg IS NOT NULL THEN 1 END) AS reconciledCount,
                   COUNT(CASE WHEN r.reconciliation_status=1 THEN 1 END) AS pendingReconciliationCount,
                   COUNT(CASE WHEN r.reconciliation_status=0
                       OR (r.reconciliation_status=2 AND NOT (r.pending_count=0
                           AND r.received_net_weight IS NOT NULL AND r.effective_kg IS NOT NULL
                           AND r.difference_kg IS NOT NULL)) THEN 1 END) AS uncomputableCount,
                   COUNT(CASE WHEN r.reconciliation_status IS NULL
                       OR r.reconciliation_status NOT IN (0,1,2) THEN 1 END) AS invalidReconciliationCount,
                   CASE WHEN COUNT(*)=0 THEN 0 ELSE SUM(CASE WHEN r.reconciliation_status=2
                       AND r.pending_count=0 AND r.received_net_weight IS NOT NULL
                       AND r.effective_kg IS NOT NULL AND r.difference_kg IS NOT NULL
                       THEN r.effective_kg END) END AS reconciledEffectiveKg,
                   CASE WHEN COUNT(*)=0 THEN 0 ELSE SUM(CASE WHEN r.reconciliation_status=2
                       AND r.pending_count=0 AND r.received_net_weight IS NOT NULL
                       AND r.effective_kg IS NOT NULL AND r.difference_kg IS NOT NULL
                       THEN r.received_net_weight END) END AS reconciledReceivedKg,
                   CASE WHEN COUNT(*)=0 THEN 0 ELSE SUM(CASE WHEN r.reconciliation_status=2
                       AND r.pending_count=0 AND r.received_net_weight IS NOT NULL
                       AND r.effective_kg IS NOT NULL AND r.difference_kg IS NOT NULL
                       THEN r.difference_kg END) END AS reconciledDifferenceKg
            """ + ACCEPTED_SCOPE;

    static final String DELIVERY_FACILITIES = """
            SELECT b.facility_id AS facilityId,
                   b.facility_name_snapshot AS facilityName,
                   COUNT(*) AS acceptedCount,
                   COUNT(r.received_net_weight) AS receivedKnownCount,
                   COUNT(*) - COUNT(r.received_net_weight) AS receivedUnknownCount,
                   CASE WHEN COUNT(*)=0 THEN 0 ELSE SUM(r.received_net_weight) END AS receivedKnownKg
            """ + ACCEPTED_SCOPE + """
            GROUP BY b.facility_id, b.facility_name_snapshot
            ORDER BY b.facility_id, b.facility_name_snapshot
            LIMIT #{limit}
            """;
}
