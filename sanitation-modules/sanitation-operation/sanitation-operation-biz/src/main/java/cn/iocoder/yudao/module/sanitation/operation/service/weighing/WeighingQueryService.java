package cn.iocoder.yudao.module.sanitation.operation.service.weighing;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.event.api.ingest.IngestEventApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.*;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingDetailDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingDetailMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.weighing.WeighingRecordMapper;
import cn.iocoder.yudao.module.sanitation.operation.service.security.WeighingProjectAccessService;
import cn.iocoder.yudao.module.sanitation.operation.service.security.WeighingProjectAccessService.Scope;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public final class WeighingQueryService {
    public record Detail(WeighingRespVO record, List<WeighingDetailRespVO> bins) {}
    private final WeighingRecordMapper records;
    private final WeighingDetailMapper details;
    private final IngestEventApi events;
    private final WeighingProjectAccessService access;

    public WeighingQueryService(WeighingRecordMapper records, WeighingDetailMapper details,
                               IngestEventApi events, WeighingProjectAccessService access) {
        this.records = records;
        this.details = details;
        this.events = events;
        this.access = access;
    }

    public PageResult<WeighingRespVO> page(WeighingPageReqVO filters) {
        var scope = access.currentScope();
        if (scope.isEmpty()) return PageResult.empty();
        var result = records.selectPage(filters, filters(scope.orElseThrow(),filters)
                .orderByDesc("received_at","id"));
        return new PageResult<>(result.getList().stream().map(WeighingQueryService::toResponse).toList(), result.getTotal());
    }

    public Detail get(long id) {
        var row = accessible(id);
        var bins = details.selectList(Wrappers.<WeighingDetailDO>lambdaQuery()
                .eq(WeighingDetailDO::getTenantId,row.getTenantId()).eq(WeighingDetailDO::getWeighingId,row.getId())
                .orderByAsc(WeighingDetailDO::getDetailNo));
        return new Detail(toResponse(row),bins.stream().map(x -> new WeighingDetailRespVO(x.getDetailNo(),
                x.getBinPosition(),x.getIdentificationType(),base64(x.getIdentificationValue()),x.getIdentificationStatus(),
                x.getProducerId(),x.getServicePointId(),x.getAttributionStatus(),x.getGrossWeight(),
                x.getTareWeight(), x.getNetWeight(), x.getIdentificationNamespace(),
                x.getNormalizedIdentificationValue() == null ? null : java.util.HexFormat.of().withUpperCase()
                        .formatHex(x.getNormalizedIdentificationValue()),
                x.getRfidBindingId(), x.getCapacityLiter(), x.getProducerNameSnapshot(), x.getServicePointNameSnapshot())).toList());
    }

    public WeighingSummaryRespVO summary(WeighingPageReqVO filters) {
        var scope = access.currentScope();
        if (scope.isEmpty()) return new WeighingSummaryRespVO(0, BigDecimal.ZERO,0);
        var query = filters(scope.orElseThrow(), filters);
        if (filters.getProducerId() != null || filters.getServicePointId() != null) {
            var result = records.selectAttributionSummary(query.eq("deleted", false),
                    filters.getProducerId(), filters.getServicePointId());
            return summaryResponse(result);
        }
        var result = records.selectMaps(query.select("COUNT(*) AS record_count",
                "COALESCE(SUM(net_weight),0) AS net_total",
                "COALESCE(SUM(CASE WHEN measurement_status='CONFIRMED' THEN 1 ELSE 0 END),0) AS confirmed_count")).get(0);
        return summaryResponse(result);
    }

    private static WeighingSummaryRespVO summaryResponse(java.util.Map<String, Object> result) {
        var net = result.get("net_total");
        return new WeighingSummaryRespVO(((Number) result.get("record_count")).longValue(),
                net == null ? null : new BigDecimal(net.toString()),
                ((Number) result.get("confirmed_count")).longValue());
    }

    public WeighingOriginalRespVO original(long id) {
        var row = accessible(id);
        var source = events.findCommitted(row.getTenantId(),row.getSourceEventId())
                .filter(origin -> origin.projectId() == row.getProjectId() && origin.vehicleId() == row.getVehicleId())
                .orElseThrow(() -> exception(NOT_FOUND));
        return new WeighingOriginalRespVO(row.getId(),source.id(),base64(source.original()),source.sha256());
    }

    private WeighingRecordDO accessible(long id) {
        var scope = access.currentScope().orElseThrow(() -> exception(NOT_FOUND));
        var row = records.selectOne(new QueryWrapper<WeighingRecordDO>().eq("tenant_id", scope.tenantId())
                .in("project_id", scope.projects()).eq("id", id));
        if (row == null) throw exception(NOT_FOUND);
        return row;
    }

    private static QueryWrapper<WeighingRecordDO> filters(Scope scope, WeighingPageReqVO filters) {
        var query = new QueryWrapper<WeighingRecordDO>().eq("tenant_id", scope.tenantId())
                .in("project_id", scope.projects())
                .eq(filters.getProjectId() != null, "project_id", filters.getProjectId())
                .eq(filters.getVehicleId() != null, "vehicle_id", filters.getVehicleId());
        String exists = "EXISTS (SELECT 1 FROM sanitation_weighing_detail d "
                + "WHERE d.tenant_id = sanitation_weighing_record.tenant_id "
                + "AND d.weighing_id = sanitation_weighing_record.id AND d.deleted = 0";
        if (filters.getProducerId() != null && filters.getServicePointId() != null) {
            query.apply(exists + " AND d.producer_id={0} AND d.service_point_id={1})",
                    filters.getProducerId(), filters.getServicePointId());
        } else if (filters.getProducerId() != null) {
            query.apply(exists + " AND d.producer_id={0})", filters.getProducerId());
        } else if (filters.getServicePointId() != null) {
            query.apply(exists + " AND d.service_point_id={0})", filters.getServicePointId());
        }
        return query;
    }

    private static WeighingRespVO toResponse(WeighingRecordDO row) {
        return new WeighingRespVO(row.getId(),row.getSourceEventId(),row.getProjectId(),row.getVehicleId(),
                utc(row.getOccurredAt()),utc(row.getReceivedAt()),row.getTimeQuality(),row.getGrossWeight(),
                row.getTareWeight(),row.getNetWeight(),row.getWeighingMode(),row.getMeasurementStatus(),row.getProjectionVersion(),
                row.getVehicleHistoryId(), row.getWasteType(), row.getVehiclePlateSnapshot(), row.getProjectNameSnapshot());
    }

    private static Instant utc(LocalDateTime date) {
        return date == null ? null : date.toInstant(ZoneOffset.UTC);
    }

    private static String base64(byte[] original) {
        return original == null ? null : Base64.getEncoder().encodeToString(original);
    }
}
