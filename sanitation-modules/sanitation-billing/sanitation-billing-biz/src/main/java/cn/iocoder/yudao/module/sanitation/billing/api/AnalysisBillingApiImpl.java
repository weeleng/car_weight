package cn.iocoder.yudao.module.sanitation.billing.api;

import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.AnalysisBillingMapper;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.BillingBillMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY, readOnly = true)
public class AnalysisBillingApiImpl implements AnalysisBillingApi {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final String TIME_BASIS = "SERVICE_MONTH_FULL_MONTH";
    private static final BigDecimal ZERO_MONEY = BigDecimal.ZERO.setScale(2);

    private final ProjectAccessApi projects;
    private final SecurityFrameworkService security;
    private final BillingBillMapper bills;
    private final AnalysisBillingMapper analysis;

    @Override
    public BillingData billing(long projectId, YearMonth month, boolean export) {
        if (projectId <= 0 || month == null || month.isAfter(YearMonth.now(BUSINESS_ZONE))) {
            throw invalidParamException("非法项目或年月");
        }
        long tenant = projects.requireTenant();
        projects.requireProject(projectId);
        if (!security.hasPermission(BILLING_QUERY)) throw exception(FORBIDDEN);
        if (export && !security.hasPermission(BILLING_EXPORT)) throw exception(FORBIDDEN);

        var totals = Objects.requireNonNull(bills.totals(tenant, projectId, month.atDay(1), null),
                "Missing billing totals");
        var rows = analysis.breakdown(tenant, projectId, month.atDay(1));
        BigDecimal[][] amounts = new BigDecimal[3][3];
        long[][] counts = new long[3][3];
        for (int type = 0; type < 3; type++) {
            for (int status = 0; status < 3; status++) amounts[type][status] = ZERO_MONEY;
        }
        for (var row : rows) {
            if (row == null || row.runType() == null || row.status() == null
                    || row.runType() < 0 || row.runType() > 2 || row.status() < 0 || row.status() > 2
                    || row.billCount() == null || row.nonNullAmountCount() == null || row.amountSum() == null
                    || !row.billCount().equals(row.nonNullAmountCount())) {
                throw new IllegalStateException("Invalid billing source state or null amount");
            }
            int type = row.runType();
            int status = row.status();
            counts[type][status] = Math.addExact(counts[type][status], row.billCount());
            amounts[type][status] = amounts[type][status].add(row.amountSum());
        }
        BigDecimal base = totals.original();
        BigDecimal adjustment = totals.adjustment();
        if (base == null || adjustment == null) throw new IllegalStateException("Null billing total");
        base = exactMoney(base);
        adjustment = exactMoney(adjustment);
        BigDecimal breakdownBase = exactMoney(amounts[0][1].add(amounts[1][1]));
        BigDecimal breakdownAdjustment = exactMoney(amounts[2][1]);
        if (base.compareTo(breakdownBase) != 0 || adjustment.compareTo(breakdownAdjustment) != 0) {
            throw new IllegalStateException("Inconsistent billing totals");
        }

        List<TypeSummary> types = new ArrayList<>(3);
        String[] names = {"ORIGINAL", "SUPPLEMENT", "ADJUSTMENT"};
        for (int type = 0; type < 3; type++) {
            types.add(new TypeSummary(Integer.toString(type), names[type],
                    Long.toString(counts[type][1]), money(amounts[type][1]),
                    Long.toString(counts[type][0]), Long.toString(counts[type][2]),
                    Long.toString(Math.addExact(Math.addExact(counts[type][0], counts[type][1]), counts[type][2]))));
        }
        return new BillingData(TIME_BASIS, money(base), money(adjustment), money(base.add(adjustment)), types);
    }

    private static BigDecimal exactMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    private static String money(BigDecimal value) {
        return exactMoney(value).toPlainString();
    }
}
