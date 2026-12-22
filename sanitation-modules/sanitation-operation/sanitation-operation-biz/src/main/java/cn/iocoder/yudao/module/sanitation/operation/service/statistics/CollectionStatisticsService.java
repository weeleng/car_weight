package cn.iocoder.yudao.module.sanitation.operation.service.statistics;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics.CollectionStatisticsMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics.CollectionStatisticsMapper.View;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class CollectionStatisticsService {
    private static final int MAX_EXPORT_ROWS = 10_000;
    public record Result(StatisticsQuery.Window window, String timeBasis, String zone,
                         Map<String, Object> summary, List<Map<String, Object>> list, Long total) {}

    private final ProjectAccessApi projects;
    private final CollectionStatisticsMapper mapper;

    public CollectionStatisticsService(ProjectAccessApi projects, CollectionStatisticsMapper mapper) {
        this.projects = projects;
        this.mapper = mapper;
    }

    public Result overview(StatisticsQuery query) {
        requireNoEnterpriseFilter(query);
        var window = query.window(Clock.systemUTC());
        var filter = filter(query, window, false);
        var totals = mapped(mapper.select(filter, View.OVERVIEW, false)).get(0);
        return result(window, "OCCURRED_AT", totals, mapped(mapper.select(filter, View.WASTE, false)), null);
    }

    public Result quality(StatisticsQuery query) {
        requireNoEnterpriseFilter(query);
        var window = query.window(Clock.systemUTC());
        var summary = mapped(mapper.select(filter(query, window, false), View.QUALITY, false)).get(0);
        return result(window, "OCCURRED_AT_TRUSTED_RECEIVED_AT_UNTRUSTED", summary, List.of(), null);
    }

    public Result trend(StatisticsQuery query) {
        var window = query.window(Clock.systemUTC());
        var view = query.enterpriseFilter() ? View.PRODUCER_TREND : View.TREND;
        return result(window, "OCCURRED_AT", Map.of(), mapped(mapper.select(filter(query, window, true), view, false)), null);
    }

    public Result page(StatisticsQuery query, View view) {
        if (view == View.VEHICLES || view == View.VEHICLE_DETAILS) requireNoEnterpriseFilter(query);
        var window = query.window(Clock.systemUTC());
        var filter = filter(query, window, false);
        long total = ((Number) mapper.select(filter, view, true).get(0).get("rowTotal")).longValue();
        var rows = total == 0 ? List.<Map<String, Object>>of() : mapped(mapper.select(filter, view, false));
        return result(window, "OCCURRED_AT", Map.of(), rows, total);
    }

    public Result export(StatisticsQuery query, View view) {
        if (view == View.VEHICLES || view == View.VEHICLE_DETAILS) requireNoEnterpriseFilter(query);
        var window = query.window(Clock.systemUTC());
        var rows = mapper.select(filter(query, window, false, MAX_EXPORT_ROWS + 1), view, false);
        if (rows.size() > MAX_EXPORT_ROWS) throw invalidParamException("导出超过 10000 行，请缩小查询范围");
        return result(window, "OCCURRED_AT", Map.of(), mapped(rows), (long) rows.size());
    }

    private StatisticsQuery.Filter filter(StatisticsQuery query, StatisticsQuery.Window window, boolean trend) {
        return filter(query, window, trend, null);
    }

    private StatisticsQuery.Filter filter(StatisticsQuery query, StatisticsQuery.Window window, boolean trend,
                                          Integer exportLimit) {
        var actor = SecurityFrameworkUtils.getLoginUser();
        var tenant = TenantContextHolder.getTenantId();
        if (actor == null || actor.getId() == null || actor.getId() <= 0 || tenant == null || tenant <= 0
                || !tenant.equals(actor.getTenantId()) || TenantContextHolder.isIgnore()) throw exception(FORBIDDEN);
        Set<Long> scope = projects.currentScope().filter(value -> value.tenantId() == tenant)
                .map(ProjectAccessApi.Scope::projects).orElse(Set.of());
        Long project = StatisticsQuery.id(query.projectId());
        if (project != null) {
            if (!scope.contains(project)) throw exception(FORBIDDEN);
            scope = Set.of(project);
        }
        return query.filter(tenant, scope, window, trend, exportLimit);
    }

    private static void requireNoEnterpriseFilter(StatisticsQuery query) {
        if (query.enterpriseFilter()) throw exception(BAD_REQUEST);
    }

    private static Result result(StatisticsQuery.Window window, String timeBasis, Map<String, Object> summary,
                                 List<Map<String, Object>> list, Long total) {
        return new Result(window, timeBasis, StatisticsQuery.BUSINESS_ZONE.getId(), summary, list, total);
    }

    private static List<Map<String, Object>> mapped(List<Map<String, Object>> rows) {
        return rows.stream().<Map<String, Object>>map(row -> {
            var mapped = new LinkedHashMap<String, Object>();
            row.forEach((name, value) -> mapped.put(name, wire(value)));
            // MyBatis omits SQL NULL cell entries unless callSettersOnNulls is enabled globally.
            mapped.putIfAbsent("effectiveKg", null);
            return mapped;
        }).toList();
    }

    private static Object wire(Object value) {
        if (value instanceof BigDecimal decimal) return decimal.toPlainString();
        if (value instanceof Number number) return number.toString();
        if (value instanceof LocalDateTime utc) return utc.toInstant(ZoneOffset.UTC).toString();
        if (value instanceof java.sql.Timestamp utc) return utc.toLocalDateTime().toInstant(ZoneOffset.UTC).toString();
        return value;
    }
}
