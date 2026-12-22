package cn.iocoder.yudao.module.sanitation.operation.controller.admin.statistics;

import cn.iocoder.yudao.framework.common.util.http.HttpUtils;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics.CollectionStatisticsMapper.View;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.CollectionStatisticsService.Result;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.StatisticsQuery;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

final class CollectionStatisticsExcel {
    private record Column(String field, String title) {}

    private static final Column WEIGHT = new Column("effectiveKg", "有效重量 (kg)");
    private static final Column RECORD_COUNT = new Column("recordCount", "称重记录数");
    private static final Column DETAIL_COUNT = new Column("detailCount", "明细数");
    private static final Column RFID_COUNT = new Column("rfidDetailCount", "可信 RFID 明细数");
    private static final Column PRODUCER = new Column("producerId", "责任主体 ID");
    private static final Column PRODUCER_NAME = new Column("producerName", "责任主体历史名称");
    private static final Column SERVICE_POINT = new Column("servicePointId", "来源单元 ID");
    private static final Column SERVICE_POINT_NAME = new Column("servicePointName", "来源单元历史名称");
    private static final Column VEHICLE = new Column("vehicleId", "车辆 ID");
    private static final Column VEHICLE_LABEL = new Column("vehicleLabel", "车辆历史标识");
    private static final Column WASTE = new Column("wasteType", "历史垃圾类别");
    private static final Column OCCURRED = new Column("occurredAt", "作业时间 (UTC)");
    private static final Column WEIGHING = new Column("weighingId", "称重 ID");
    private static final Column PROJECT = new Column("projectId", "项目 ID");
    private static final Column REVISION = new Column("revision", "最新审核版本");
    private static final Column MIN_REVISION = new Column("minRevision", "计入的最早版本号");
    private static final Column MAX_REVISION = new Column("maxRevision", "计入的最大版本号");
    private static final Column REVIEW = new Column("reviewStatus", "最新审核状态");

    private CollectionStatisticsExcel() {}

    static void write(HttpServletResponse response, StatisticsQuery query, View view, Result result) throws IOException {
        var columns = switch (view) {
            case PRODUCERS -> List.of(PRODUCER, PRODUCER_NAME, new Column("multipleProducerNames", "责任主体有多个历史名称"),
                    SERVICE_POINT, SERVICE_POINT_NAME, new Column("multipleServicePointNames", "来源单元有多个历史名称"),
                    RECORD_COUNT, DETAIL_COUNT, RFID_COUNT, WEIGHT, MIN_REVISION, MAX_REVISION);
            case PRODUCER_DETAILS -> List.of(WEIGHING, new Column("detailId", "明细 ID"),
                    new Column("detailNo", "桶位明细序号"), PROJECT, VEHICLE, OCCURRED, WASTE,
                    PRODUCER, PRODUCER_NAME, SERVICE_POINT, SERVICE_POINT_NAME, REVIEW, REVISION, WEIGHT);
            case VEHICLES -> List.of(VEHICLE, VEHICLE_LABEL, new Column("multipleVehicleLabels", "车辆有多个历史标识"),
                    WASTE, RECORD_COUNT, new Column("effectiveCount", "有效记录数"), DETAIL_COUNT, RFID_COUNT,
                    WEIGHT, MIN_REVISION, MAX_REVISION);
            case VEHICLE_DETAILS -> List.of(WEIGHING, PROJECT, VEHICLE, VEHICLE_LABEL, OCCURRED, WASTE,
                    new Column("weighingMode", "计量模式"), DETAIL_COUNT, RFID_COUNT, REVIEW, REVISION, WEIGHT);
            default -> throw new IllegalArgumentException("Not a collection ledger");
        };
        var title = switch (view) {
            case PRODUCERS -> "企业收运台账汇总";
            case PRODUCER_DETAILS -> "企业收运台账明细";
            case VEHICLES -> "车辆收运台账汇总";
            case VEHICLE_DETAILS -> "车辆收运台账明细";
            default -> throw new IllegalArgumentException("Not a collection ledger");
        };
        var window = result.window();
        String time = "可信作业时间 UTC [" + window.from() + ", " + window.to() + ") · 生成 " + window.queriedAt();
        String filters = "项目=" + Objects.toString(query.projectId(), "当前授权项目")
                + " · 车辆=" + Objects.toString(query.vehicleId(), "全部")
                + " · 责任主体=" + Objects.toString(query.producerId(), "全部")
                + " · 来源单元=" + Objects.toString(query.servicePointId(), "全部")
                + " · 垃圾类别=" + Objects.toString(query.wasteType(), "全部")
                + (view == View.PRODUCERS && Boolean.TRUE.equals(query.byServicePoint()) ? " · 按来源单元汇总" : "");
        String basis = "时区 " + result.zone() + " · 使用同一读取视图的最新审核版本 · 数量与重量以精确文本输出";
        var head = columns.stream().map(column -> List.of(title, time, filters, basis, column.title())).toList();
        List<List<Object>> rows = result.list().stream().map(row -> columns.stream().<Object>map(column -> {
            var value = row.get(column.field());
            return value == null ? null : value.toString();
        }).toList()).toList();
        String filename = title + ".xlsx";
        // The workbook writer can flush the servlet stream before returning.
        response.setHeader("Content-Disposition", "attachment;filename=" + HttpUtils.encodeUtf8(filename));
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        ExcelUtils.write(response, filename, "台账", head, rows);
    }
}
