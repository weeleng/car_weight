package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.billing;

final class BillingSourceSql {
    private BillingSourceSql() {}

    private static final String PARENT = """
            SELECT w.id,w.tenant_id,w.project_id,w.vehicle_id,w.vehicle_history_id,w.occurred_at,
                   w.received_at,w.time_quality,w.waste_type,w.weighing_mode
            FROM sanitation_weighing_record w
            WHERE w.tenant_id=#{tenant} AND w.project_id=#{project} AND w.deleted=0
            """;

    private static final String FACTS = """
            SELECT w.id AS weighing_id,w.occurred_at,w.received_at,w.time_quality,
                   (h.id IS NOT NULL) AS trusted_vehicle,w.waste_type,w.weighing_mode AS mode,
                   v.id AS review_id,v.revision AS review_revision,v.decision,v.reviewed_net_weight AS reviewed_weight,
                   (SELECT COUNT(*) FROM sanitation_weighing_review_detail x WHERE x.tenant_id=w.tenant_id
                      AND x.project_id=w.project_id AND x.weighing_id=w.id AND x.review_id=v.id
                      AND x.deleted=0) AS review_detail_count,
                   d.id AS detail_id,d.detail_no,j.detail_no AS reviewed_detail_no,
                   j.reviewed_net_weight AS detail_weight,j.attribution_state,j.producer_id,
                   j.producer_name_snapshot AS producer_name,j.service_point_id,j.service_point_name_snapshot AS service_point_name,
                   CASE WHEN rr.id IS NOT NULL THEN r.id END AS delivery_id,rr.id AS delivery_revision_id,
                   rr.basis_sha256 AS delivery_basis_digest
            FROM source_rows w
            LEFT JOIN sanitation_vehicle_history h ON h.id=w.vehicle_history_id AND h.tenant_id=w.tenant_id
                 AND h.project_id=w.project_id AND h.vehicle_id=w.vehicle_id AND h.waste_type=w.waste_type
                 AND h.deleted=0 AND h.valid_from &lt;= w.occurred_at
                 AND (h.valid_to IS NULL OR h.valid_to &gt; w.occurred_at)
            LEFT JOIN sanitation_weighing_review v ON v.tenant_id=w.tenant_id AND v.project_id=w.project_id
                 AND v.weighing_id=w.id AND v.deleted=0 AND v.revision=(
                    SELECT MAX(n.revision) FROM sanitation_weighing_review n WHERE n.tenant_id=w.tenant_id
                      AND n.project_id=w.project_id AND n.weighing_id=w.id AND n.deleted=0)
            LEFT JOIN sanitation_weighing_detail d ON d.tenant_id=w.tenant_id AND d.weighing_id=w.id AND d.deleted=0
            LEFT JOIN sanitation_weighing_review_detail j ON j.tenant_id=w.tenant_id AND j.project_id=w.project_id
                 AND j.weighing_id=w.id AND j.review_id=v.id AND j.weighing_detail_id=d.id AND j.deleted=0
            LEFT JOIN sanitation_transport_batch_weighing l ON l.tenant_id=w.tenant_id AND l.project_id=w.project_id
                 AND l.weighing_id=w.id AND l.status=1 AND l.deleted=0
            LEFT JOIN sanitation_transport_batch b ON b.tenant_id=w.tenant_id AND b.project_id=w.project_id
                 AND b.id=l.batch_id AND b.status=2 AND b.deleted=0
            LEFT JOIN sanitation_delivery_record r ON r.tenant_id=w.tenant_id AND r.project_id=w.project_id
                 AND r.batch_id=b.id AND r.status=2 AND r.deleted=0
            LEFT JOIN sanitation_delivery_revision rr ON rr.tenant_id=w.tenant_id AND rr.project_id=w.project_id
                 AND rr.delivery_id=r.id AND rr.result_status=2 AND rr.deleted=0 AND rr.revision=(
                    SELECT MAX(n.revision) FROM sanitation_delivery_revision n WHERE n.tenant_id=w.tenant_id
                      AND n.project_id=w.project_id AND n.delivery_id=r.id AND n.deleted=0)
            ORDER BY w.id,d.id
            </script>
            """;

    static final String SCOPE = """
            <script>WITH source_rows AS (
            """ + PARENT + """
            AND ((w.time_quality='VERIFIED_DEVICE_TIME' AND w.occurred_at IS NOT NULL
                  AND w.occurred_at &gt;= #{start} AND w.occurred_at &lt; #{end})
                 OR ((w.time_quality IS NULL OR w.time_quality&lt;&gt;'VERIFIED_DEVICE_TIME' OR w.occurred_at IS NULL)
                     AND w.received_at &gt;= #{start} AND w.received_at &lt; #{end}))
            ORDER BY w.id LIMIT #{limit})
            """ + FACTS;

    static final String CLAIMS = """
            <script>WITH source_rows AS (
            """ + PARENT + """
            AND w.id IN <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>)
            """ + FACTS;
}
