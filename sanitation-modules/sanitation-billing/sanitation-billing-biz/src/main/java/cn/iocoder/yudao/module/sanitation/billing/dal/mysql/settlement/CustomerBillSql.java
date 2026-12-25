package cn.iocoder.yudao.module.sanitation.billing.dal.mysql.settlement;

final class CustomerBillSql {
    private CustomerBillSql() {}

    private static final String ACTIVE_GRANT = """
            EXISTS (
                SELECT 1 FROM sanitation_billing_customer_grant g
                 WHERE g.tenant_id=#{tenant} AND g.project_id=#{project}
                   AND g.producer_id=#{producer} AND g.user_id=#{user}
                   AND g.deleted=0 AND g.valid_from<=#{asOf} AND g.valid_to IS NULL
            )
            """;

    private static final String BILL_BASE = """
            FROM sanitation_billing_bill b
            JOIN sanitation_billing_run r
              ON r.tenant_id=b.tenant_id AND r.project_id=b.project_id
             AND r.id=b.run_id AND r.deleted=0
            LEFT JOIN sanitation_billing_bill_settlement s
              ON s.tenant_id=b.tenant_id AND s.project_id=b.project_id
             AND s.bill_id=b.id AND s.deleted=0
            WHERE b.tenant_id=#{tenant} AND b.project_id=#{project}
              AND b.producer_id=#{producer} AND b.deleted=0 AND r.status=1
            """ + "AND " + ACTIVE_GRANT;

    private static final String BILL_FROM = BILL_BASE + """
              AND r.service_month=#{month}
            """;

    static final String SCOPES_PAGE = """
            SELECT g.project_id, p.project_name, g.producer_id, pr.producer_name
              FROM sanitation_billing_customer_grant g
              JOIN sanitation_project p
                ON p.tenant_id=g.tenant_id AND p.id=g.project_id AND p.deleted=0
              JOIN sanitation_producer pr
                ON pr.tenant_id=g.tenant_id AND pr.project_id=g.project_id
               AND pr.id=g.producer_id AND pr.deleted=0
             WHERE g.tenant_id=#{tenant} AND g.user_id=#{user} AND g.deleted=0
               AND g.valid_from<=#{asOf} AND g.valid_to IS NULL
             ORDER BY g.project_id ASC, g.producer_id ASC
             LIMIT #{size} OFFSET #{offset}
            """;

    static final String SCOPES_COUNT = """
            SELECT COUNT(*)
              FROM sanitation_billing_customer_grant g
              JOIN sanitation_project p
                ON p.tenant_id=g.tenant_id AND p.id=g.project_id AND p.deleted=0
              JOIN sanitation_producer pr
                ON pr.tenant_id=g.tenant_id AND pr.project_id=g.project_id
               AND pr.id=g.producer_id AND pr.deleted=0
             WHERE g.tenant_id=#{tenant} AND g.user_id=#{user} AND g.deleted=0
               AND g.valid_from<=#{asOf} AND g.valid_to IS NULL
            """;

    static final String BILLS = """
            SELECT b.id, b.project_id, b.producer_id, b.producer_name_snapshot,
                   r.service_month, r.run_type, b.amount,
                   s.version AS state_version, s.paid_status, s.receipt_date, s.receipt_method,
                   s.receipt_ref, s.invoice_status, s.invoice_date, s.invoice_ref
            """ + BILL_FROM + """
             ORDER BY b.id DESC LIMIT #{size} OFFSET #{offset}
            """;

    static final String BILLS_COUNT = "SELECT COUNT(*) " + BILL_FROM;

    static final String BILLS_TOTALS = """
            SELECT COALESCE(SUM(CASE WHEN r.run_type IN (0,1) THEN b.amount ELSE 0 END),0) AS confirmed_original,
                   COALESCE(SUM(CASE WHEN r.run_type=2 THEN b.amount ELSE 0 END),0) AS confirmed_adjustment
            """ + BILL_FROM;

    private static final String DETAIL_FROM = BILL_BASE + """
              AND b.id=#{billId}
            """;

    static final String BILL_DETAIL = """
            SELECT b.id, b.project_id, b.producer_id, b.producer_name_snapshot,
                   r.service_month, r.run_type, b.amount,
                   s.version AS state_version, s.paid_status, s.receipt_date, s.receipt_method,
                   s.receipt_ref, s.invoice_status, s.invoice_date, s.invoice_ref
            """ + DETAIL_FROM;

    private static final String LINE_FROM = """
            FROM sanitation_billing_line l
            JOIN sanitation_billing_bill b
              ON b.tenant_id=l.tenant_id AND b.project_id=l.project_id
             AND b.id=l.bill_id AND b.deleted=0
            JOIN sanitation_billing_run r
              ON r.tenant_id=b.tenant_id AND r.project_id=b.project_id
             AND r.id=b.run_id AND r.deleted=0
            WHERE l.tenant_id=#{tenant} AND l.project_id=#{project} AND l.bill_id=#{billId}
              AND l.deleted=0 AND b.producer_id=#{producer} AND r.status=1
            """ + "AND " + ACTIVE_GRANT;

    static final String LINES = """
            SELECT l.id, l.line_type, l.waste_type, l.weight_kg, l.unit_price, l.amount
            """ + LINE_FROM + """
             ORDER BY l.id ASC LIMIT #{size} OFFSET #{offset}
            """;

    static final String LINES_COUNT = "SELECT COUNT(*) " + LINE_FROM;

    static final String ACTIVE_GRANT_CHECK = """
            SELECT COUNT(*)
              FROM sanitation_billing_customer_grant g
              JOIN sanitation_project p
                ON p.tenant_id=g.tenant_id AND p.id=g.project_id AND p.deleted=0
              JOIN sanitation_producer pr
                ON pr.tenant_id=g.tenant_id AND pr.project_id=g.project_id
               AND pr.id=g.producer_id AND pr.deleted=0
             WHERE g.tenant_id=#{tenant} AND g.project_id=#{project}
               AND g.producer_id=#{producer} AND g.user_id=#{user} AND g.deleted=0
               AND g.valid_from<=#{asOf} AND g.valid_to IS NULL
            """;
}
