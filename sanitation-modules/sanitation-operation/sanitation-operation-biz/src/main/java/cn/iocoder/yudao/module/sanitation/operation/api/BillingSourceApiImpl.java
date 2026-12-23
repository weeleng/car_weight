package cn.iocoder.yudao.module.sanitation.operation.api;

import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.billing.BillingSourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ArrayList;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class BillingSourceApiImpl implements BillingSourceApi {
    private final ProjectAccessApi access;
    private final BillingSourceMapper mapper;

    @Override
    public List<Header> listScope(long tenant, long project, LocalDateTime start, LocalDateTime end, int limit) {
        checkScope(tenant, project);
        if (start == null || end == null || !start.isBefore(end) || end.isAfter(start.plusDays(31))
                || limit < 1 || limit > 10001) {
            throw exception(BAD_REQUEST);
        }
        return collect(mapper.scope(tenant, project, start, end, limit));
    }

    @Override
    public List<Header> readClaims(long tenant, long project, List<Long> ids) {
        checkScope(tenant, project);
        if (ids == null || ids.size() > 1000 || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw exception(BAD_REQUEST);
        }
        return ids.isEmpty() ? List.of() : collect(mapper.claims(tenant, project, ids));
    }

    private void checkScope(long tenant, long project) {
        if (tenant != access.requireTenant()) throw exception(FORBIDDEN);
        access.requireProject(project);
    }

    private static List<Header> collect(List<BillingSourceMapper.Row> rows) {
        record Parent(BillingSourceMapper.Row row, List<Detail> details) {}
        var grouped = new LinkedHashMap<Long, Parent>();
        for (var row : rows) {
            var parent = grouped.computeIfAbsent(row.weighingId(), ignored -> new Parent(row, new ArrayList<>()));
            if (row.detailId() != null) {
                parent.details().add(new Detail(row.detailId(), row.detailNo(), row.reviewedDetailNo(),
                        row.detailWeight(), row.attributionState(), row.producerId(), row.producerName(),
                        row.servicePointId(), row.servicePointName()));
            }
        }
        return grouped.values().stream().map(p -> {
            var r = p.row();
            var delivery = r.deliveryId() == null ? null
                    : new Delivery(r.deliveryId(), r.deliveryRevisionId(), r.deliveryBasisDigest());
            return new Header(r.weighingId(), r.occurredAt(), r.receivedAt(), r.timeQuality(), r.trustedVehicle(),
                    r.wasteType(), r.mode(), r.reviewId(), r.reviewRevision(), r.decision(),
                    r.reviewedWeight(), r.reviewDetailCount(), delivery, p.details());
        }).toList();
    }
}
