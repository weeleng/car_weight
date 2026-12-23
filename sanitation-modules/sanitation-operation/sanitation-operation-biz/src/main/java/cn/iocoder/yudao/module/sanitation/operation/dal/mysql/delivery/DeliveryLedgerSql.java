package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery;

final class DeliveryLedgerSql {
    private DeliveryLedgerSql() {}

    private static final String LATEST_REVIEW = """
            LEFT JOIN sanitation_weighing_review v ON v.weighing_id=w.id AND v.tenant_id=w.tenant_id
                AND v.project_id=w.project_id AND v.deleted=0 AND v.revision=(
                   SELECT MAX(n.revision) FROM sanitation_weighing_review n
                   WHERE n.tenant_id=w.tenant_id AND n.project_id=w.project_id AND n.weighing_id=w.id AND n.deleted=0)
            """;

    static final String CANDIDATE_REVIEWS = """
            <script>
            SELECT w.id AS weighing_id, COALESCE(v.decision,'PENDING') AS review_status
            FROM sanitation_weighing_record w
            """ + LATEST_REVIEW + """
            WHERE w.tenant_id=#{tenant} AND w.project_id=#{project} AND w.deleted=0 AND w.id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """;

    static final String BASIS = """
            SELECT l.weighing_id,l.id AS link_id,w.occurred_at,v.id AS review_id,
                   v.revision,v.decision,v.reviewed_net_weight AS weight
            FROM sanitation_transport_batch_weighing l
            JOIN sanitation_weighing_record w ON w.id=l.weighing_id AND w.tenant_id=l.tenant_id
                AND w.project_id=l.project_id AND w.deleted=0
            """ + LATEST_REVIEW + """
            WHERE l.tenant_id=#{tenant} AND l.project_id=#{project} AND l.batch_id=#{batch}
                AND l.status=1 AND l.deleted=0 ORDER BY l.weighing_id LIMIT 1001
            """;

    static final String SCOPE = """
            FROM sanitation_transport_batch b
            LEFT JOIN sanitation_delivery_record d ON d.tenant_id=b.tenant_id AND d.project_id=b.project_id
                AND d.batch_id=b.id AND d.deleted=0
            LEFT JOIN sanitation_delivery_revision r ON r.tenant_id=d.tenant_id AND r.project_id=d.project_id
                AND r.delivery_id=d.id AND r.deleted=0 AND r.revision=(
                   SELECT MAX(n.revision) FROM sanitation_delivery_revision n
                   WHERE n.tenant_id=d.tenant_id AND n.project_id=d.project_id AND n.delivery_id=d.id AND n.deleted=0)
            WHERE b.tenant_id=#{tenant} AND b.deleted=0 AND b.project_id IN
              <foreach collection="projects" item="p" open="(" separator="," close=")">#{p}</foreach>
              <if test="f.vehicleId != null">AND b.vehicle_id=#{f.vehicleId}</if>
              <if test="f.facilityId != null">AND b.facility_id=#{f.facilityId}</if>
              <if test="f.wasteType != null">AND b.waste_type=#{f.wasteType}</if>
              <if test="f.status != null">AND COALESCE(d.status,0)=#{f.status}</if>
              AND ((d.status=2 AND r.business_time &gt;= #{start} AND r.business_time &lt; #{end})
                OR ((d.status IS NULL OR d.status&lt;&gt;2) AND b.work_date BETWEEN #{f.dateFrom} AND #{f.dateTo}))
            """;

    static final String ROWS = """
            <script>
            SELECT b.id AS batch_id,b.project_id,b.vehicle_id,b.plate_snapshot AS plate,
                   b.facility_name_snapshot AS facility,b.waste_type,b.work_date,b.status AS batch_status,
                   d.id AS delivery_id,d.status AS delivery_status,d.version AS delivery_version,
                   r.business_time,CASE WHEN d.status=2 THEN r.received_net_weight END AS received_kg,
                   r.effective_kg AS snapshot_kg,r.basis_sha256 AS snapshot_digest,r.reconciliation_status
            """ + SCOPE + """
            ORDER BY CASE WHEN d.status=2 THEN r.business_time ELSE b.work_date END DESC,b.id DESC
            LIMIT #{limit} OFFSET #{offset}</script>
            """;
    static final String COUNT = "<script>SELECT COUNT(*) " + SCOPE + "</script>";
}
