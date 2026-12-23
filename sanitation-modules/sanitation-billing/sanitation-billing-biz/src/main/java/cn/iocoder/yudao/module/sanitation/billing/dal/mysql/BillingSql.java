package cn.iocoder.yudao.module.sanitation.billing.dal.mysql;

final class BillingSql {
    private BillingSql() {}

    private static final String SCOPE = """
            FROM sanitation_billing_bill b
            JOIN sanitation_billing_run r ON r.tenant_id=b.tenant_id AND r.project_id=b.project_id
                 AND r.id=b.run_id AND r.deleted=0
            WHERE b.tenant_id=#{tenant} AND b.project_id=#{project} AND b.deleted=0 AND r.service_month=#{month}
              AND (#{producer} IS NULL OR b.producer_id=#{producer})
            """;

    static final String BILLS = """
            SELECT b.id,b.producer_id,b.producer_name_snapshot AS producer,r.id AS run_id,r.run_type,r.status,
                   r.service_month,b.amount
            """ + SCOPE + """
            ORDER BY b.id DESC LIMIT #{size} OFFSET #{offset}
            """;
    static final String COUNT = "SELECT COUNT(*) " + SCOPE;
    static final String TOTALS = """
            SELECT COALESCE(SUM(CASE WHEN r.run_type IN (0,1) THEN b.amount END),0) AS original,
                   COALESCE(SUM(CASE WHEN r.run_type=2 THEN b.amount END),0) AS adjustment
            """ + SCOPE + " AND r.status=1";
}
