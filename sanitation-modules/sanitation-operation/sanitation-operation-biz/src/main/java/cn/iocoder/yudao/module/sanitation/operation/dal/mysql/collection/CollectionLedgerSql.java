package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection;

final class CollectionLedgerSql {
    private CollectionLedgerSql() {}

    static final String LINKED = """
            FROM sanitation_collection_task_weighing l
            JOIN sanitation_weighing_record w ON w.id=l.weighing_id AND w.tenant_id=l.tenant_id
                AND w.project_id=l.project_id AND w.deleted=0
            LEFT JOIN sanitation_weighing_review r ON r.tenant_id=w.tenant_id AND r.project_id=w.project_id
                AND r.weighing_id=w.id AND r.deleted=0 AND r.revision=(
                    SELECT MAX(v.revision) FROM sanitation_weighing_review v
                    WHERE v.tenant_id=w.tenant_id AND v.project_id=w.project_id AND v.weighing_id=w.id AND v.deleted=0)
            WHERE l.tenant_id=#{tenant} AND l.project_id=#{project} AND l.task_id=#{task}
                AND l.status=1 AND l.deleted=0
            """;
    static final String KG = "CASE WHEN r.decision IN ('CONFIRMED','CORRECTED') THEN r.reviewed_net_weight END";
    static final String ROWS = "SELECT w.id,w.occurred_at,COALESCE(r.decision,'PENDING') AS review,"
            + KG + " AS kg " + LINKED + " ORDER BY w.occurred_at,w.id LIMIT #{limit} OFFSET #{offset}";
    static final String TOTALS = "SELECT COUNT(*) AS records,COUNT(" + KG + ") AS effective_records,"
            + "COUNT(*)-COUNT(" + KG + ") AS quality_count,SUM(" + KG + ") AS effective_kg " + LINKED;
}
