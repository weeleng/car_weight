package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase;

import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingReviewMapper;

/** Read-only source queries for G22 exception candidates. */
final class OperationExceptionSourceSql {
    private OperationExceptionSourceSql() {}

    private static final String WEIGHING_INNER =
            "SELECT w.id AS sourceId, "
            + "COALESCE(v.revision,0) AS reviewRevision, "
            + "COALESCE(v.decision,'PENDING') AS reviewDecision, "
            + "w.received_at AS receivedAt, "
            + "w.occurred_at AS occurredAt, "
            + "w.time_quality AS timeQuality, "
            + "w.measurement_status AS measurementStatus, "
            + "w.weighing_mode AS weighingMode, "
            + "w.net_weight AS netWeight, "
            + "w.vehicle_history_id AS vehicleHistoryId, "
            + "CASE WHEN " + WeighingReviewMapper.MEASUREMENT + " THEN 1 ELSE 0 END AS measurementProblem, "
            + "CASE WHEN " + WeighingReviewMapper.TIME + " THEN 1 ELSE 0 END AS timeProblem, "
            + "CASE WHEN " + WeighingReviewMapper.ATTRIBUTION + " THEN 1 ELSE 0 END AS attributionProblem, "
            + "CASE WHEN " + WeighingReviewMapper.UNALLOCATABLE + " THEN 1 ELSE 0 END AS unallocatable, "
            + "CASE WHEN " + WeighingReviewMapper.ACCEPTED + " THEN 1 ELSE 0 END AS accepted, "
            + "CASE WHEN " + WeighingReviewMapper.UNRESOLVED + " THEN 1 ELSE 0 END AS unresolved, "
            + "CASE "
            + "WHEN v.decision='NEEDS_EVIDENCE' THEN 'WEIGHING_NEEDS_EVIDENCE' "
            + "WHEN v.id IS NULL AND (" + WeighingReviewMapper.MEASUREMENT + " OR "
            + WeighingReviewMapper.TIME + " OR " + WeighingReviewMapper.ATTRIBUTION + " OR "
            + WeighingReviewMapper.UNALLOCATABLE + ") THEN 'WEIGHING_QUALITY' "
            + "WHEN " + WeighingReviewMapper.ACCEPTED + " AND " + WeighingReviewMapper.UNRESOLVED
            + " THEN 'WEIGHING_UNRESOLVED' ELSE NULL END AS exceptionType "
            + "FROM sanitation_weighing_record w "
            + "LEFT JOIN sanitation_weighing_review v "
            + "ON v.tenant_id=w.tenant_id AND v.project_id=w.project_id AND v.weighing_id=w.id AND v.deleted=0 "
            + "AND v.revision=(SELECT MAX(last_version.revision) FROM sanitation_weighing_review last_version "
            + "WHERE last_version.tenant_id=w.tenant_id AND last_version.project_id=w.project_id "
            + "AND last_version.weighing_id=w.id AND last_version.deleted=0) "
            + "WHERE w.tenant_id=#{tenant} AND w.project_id=#{project} AND w.deleted=0 "
            + "<if test=\"sourceId != null\">AND w.id=#{sourceId}</if> "
            + "<if test=\"fromUtc != null\">AND w.received_at &gt;= #{fromUtc}</if> "
            + "<if test=\"toUtc != null\">AND w.received_at &lt; #{toUtc}</if> ";

    static final String WEIGHING_PAGE = "<script>SELECT q.* FROM (" + WEIGHING_INNER + ") q "
            + "WHERE q.exceptionType IS NOT NULL "
            + "<if test=\"exceptionType != null\">AND q.exceptionType=#{exceptionType}</if> "
            + "ORDER BY q.receivedAt DESC, q.sourceId DESC, q.exceptionType ASC "
            + "LIMIT #{limit} OFFSET #{offset}</script>";

    static final String WEIGHING_COUNT = "<script>SELECT COUNT(*) FROM (" + WEIGHING_INNER + ") q "
            + "WHERE q.exceptionType IS NOT NULL "
            + "<if test=\"exceptionType != null\">AND q.exceptionType=#{exceptionType}</if></script>";

    static final String TASK_PAGE = """
            SELECT t.id AS sourceId, t.version AS taskVersion, t.status AS taskStatus,
                   t.work_date AS workDate, t.planned_start AS plannedStart, t.planned_end AS plannedEnd
            FROM sanitation_collection_task t
            WHERE t.tenant_id=#{tenant} AND t.project_id=#{project} AND t.deleted=0
              AND t.status IN (0,1)
              AND t.planned_end < #{dbCutoff}
              AND t.planned_end >= #{fromUtc} AND t.planned_end < #{toUtc}
            ORDER BY t.planned_end DESC, t.id DESC
            LIMIT #{limit} OFFSET #{offset}
            """;

    static final String TASK_COUNT = """
            SELECT COUNT(*)
            FROM sanitation_collection_task t
            WHERE t.tenant_id=#{tenant} AND t.project_id=#{project} AND t.deleted=0
              AND t.status IN (0,1)
              AND t.planned_end < #{dbCutoff}
              AND t.planned_end >= #{fromUtc} AND t.planned_end < #{toUtc}
            """;

    static final String TASK_BY_ID = """
            SELECT t.id AS sourceId, t.version AS taskVersion, t.status AS taskStatus,
                   t.work_date AS workDate, t.planned_start AS plannedStart, t.planned_end AS plannedEnd
            FROM sanitation_collection_task t
            WHERE t.tenant_id=#{tenant} AND t.project_id=#{project} AND t.deleted=0
              AND t.id=#{sourceId}
              AND t.status IN (0,1)
              AND t.planned_end < #{dbCutoff}
            LIMIT 1
            """;

    static final String TASK_POINT_PAGE = """
            SELECT p.id AS sourceId, p.task_id AS taskId, t.version AS taskVersion, t.status AS taskStatus,
                   t.work_date AS workDate, p.result_status AS resultStatus, p.result_at AS resultAt
            FROM sanitation_collection_task t
            JOIN sanitation_collection_task_point p
              ON p.tenant_id=t.tenant_id AND p.project_id=t.project_id AND p.task_id=t.id
            WHERE t.tenant_id=#{tenant} AND t.project_id=#{project} AND t.deleted=0 AND p.deleted=0
              AND t.status=2 AND p.active=1 AND p.result_status=4
              AND t.work_date >= #{fromDate} AND t.work_date < #{toDate}
            ORDER BY t.work_date DESC, p.id DESC
            LIMIT #{limit} OFFSET #{offset}
            """;

    static final String TASK_POINT_COUNT = """
            SELECT COUNT(*)
            FROM sanitation_collection_task t
            JOIN sanitation_collection_task_point p
              ON p.tenant_id=t.tenant_id AND p.project_id=t.project_id AND p.task_id=t.id
            WHERE t.tenant_id=#{tenant} AND t.project_id=#{project} AND t.deleted=0 AND p.deleted=0
              AND t.status=2 AND p.active=1 AND p.result_status=4
              AND t.work_date >= #{fromDate} AND t.work_date < #{toDate}
            """;

    static final String TASK_POINT_BY_ID = """
            SELECT p.id AS sourceId, p.task_id AS taskId, t.version AS taskVersion, t.status AS taskStatus,
                   t.work_date AS workDate, p.result_status AS resultStatus, p.result_at AS resultAt
            FROM sanitation_collection_task t
            JOIN sanitation_collection_task_point p
              ON p.tenant_id=t.tenant_id AND p.project_id=t.project_id AND p.task_id=t.id
            WHERE t.tenant_id=#{tenant} AND t.project_id=#{project} AND t.deleted=0 AND p.deleted=0
              AND p.id=#{sourceId}
              AND t.status=2 AND p.active=1 AND p.result_status=4
            LIMIT 1
            """;

    private static final String DELIVERY_FROM = """
            FROM sanitation_delivery_record d
            JOIN sanitation_transport_batch b
              ON b.tenant_id=d.tenant_id AND b.project_id=d.project_id AND b.id=d.batch_id AND b.deleted=0
            JOIN sanitation_delivery_revision r
              ON r.tenant_id=d.tenant_id AND r.project_id=d.project_id AND r.delivery_id=d.id AND r.deleted=0
             AND r.revision=(SELECT MAX(n.revision) FROM sanitation_delivery_revision n
                             WHERE n.tenant_id=d.tenant_id AND n.project_id=d.project_id
                               AND n.delivery_id=d.id AND n.deleted=0)
            CROSS JOIN (SELECT 'DELIVERY_UNCOMPUTABLE' AS exceptionType
                        UNION ALL SELECT 'DELIVERY_DIFFERENCE') e
            WHERE d.tenant_id=#{tenant} AND d.project_id=#{project} AND d.deleted=0
              AND d.status=2 AND r.result_status=2 AND r.facility_id=b.facility_id
            """;

    private static final String DELIVERY_STATUS_FILTER = """
              AND (
                (e.exceptionType='DELIVERY_UNCOMPUTABLE' AND (r.reconciliation_status=0 OR r.pending_count > 0))
                OR (e.exceptionType='DELIVERY_DIFFERENCE'
                    AND r.difference_kg IS NOT NULL
                    AND r.effective_kg IS NOT NULL AND r.effective_kg > 0
                    AND r.reminder_pct IS NOT NULL AND r.reminder_pct >= 0
                    AND r.pending_count=0
                    AND ABS(r.difference_kg) * 100 > r.reminder_pct * r.effective_kg)
              )
            """;

    static final String DELIVERY_PAGE = """
            SELECT d.id AS sourceId, d.status AS deliveryStatus, r.revision AS revision,
                   r.result_status AS resultStatus, r.reconciliation_status AS reconciliationStatus,
                   r.pending_count AS pendingCount, r.effective_kg AS effectiveKg,
                   r.received_net_weight AS receivedNetWeight, r.difference_kg AS differenceKg,
                   r.reminder_pct AS reminderPct, r.business_time AS businessTime,
                   r.basis_at AS basisAt, r.basis_sha256 AS basisSha256, e.exceptionType AS exceptionType
            """ + DELIVERY_FROM + """
              AND r.business_time >= #{fromUtc} AND r.business_time < #{toUtc}
            """ + DELIVERY_STATUS_FILTER + """
            ORDER BY r.business_time DESC, d.id DESC, e.exceptionType ASC
            LIMIT #{limit} OFFSET #{offset}
            """;

    static final String DELIVERY_COUNT = """
            SELECT COUNT(*)
            """ + DELIVERY_FROM + """
              AND r.business_time >= #{fromUtc} AND r.business_time < #{toUtc}
            """ + DELIVERY_STATUS_FILTER;

    static final String DELIVERY_BY_ID = """
            SELECT d.id AS sourceId, d.status AS deliveryStatus, r.revision AS revision,
                   r.result_status AS resultStatus, r.reconciliation_status AS reconciliationStatus,
                   r.pending_count AS pendingCount, r.effective_kg AS effectiveKg,
                   r.received_net_weight AS receivedNetWeight, r.difference_kg AS differenceKg,
                   r.reminder_pct AS reminderPct, r.business_time AS businessTime,
                   r.basis_at AS basisAt, r.basis_sha256 AS basisSha256, e.exceptionType AS exceptionType
            """ + DELIVERY_FROM + """
              AND d.id=#{sourceId} AND e.exceptionType=#{exceptionType}
            """ + DELIVERY_STATUS_FILTER + """
            LIMIT 1
            """;
}
