package cn.iocoder.yudao.module.sanitation.analysis.controller.admin;

import cn.iocoder.yudao.framework.common.util.http.HttpUtils;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.sanitation.analysis.controller.admin.vo.AnalysisVO;
import cn.iocoder.yudao.module.sanitation.analysis.service.AnalysisRules;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

final class AnalysisExcel {
    private static final int MAX_ROWS = 1000;
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final List<List<String>> HEAD = List.of(
            List.of("项目"), List.of("年月"), List.of("查询时间(UTC)"), List.of("板块"),
            List.of("指标"), List.of("维度"), List.of("值"), List.of("单位"), List.of("时间口径"));

    private AnalysisExcel() {}

    static void write(HttpServletResponse response, AnalysisVO.MonthlyResp result) throws IOException {
        List<List<Object>> rows = rows(result);
        if (rows.size() > MAX_ROWS) {
            throw invalidParamException("综合月报超过 1000 行，请缩小查询范围");
        }
        String filename = "项目运营综合月报-" + result.projectId() + "-" + result.month() + ".xlsx";
        var buffered = new BufferedResponse(response);
        ExcelUtils.write(buffered, filename, "综合月报", HEAD, rows);
        byte[] bytes = buffered.toByteArray();
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=" + HttpUtils.encodeUtf8(filename));
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
    }

    static List<List<Object>> rows(AnalysisVO.MonthlyResp result) {
        List<List<Object>> rows = new ArrayList<>();
        for (String section : result.sections()) {
            switch (section) {
                case "WEIGHING" -> weighing(rows, result, result.weighing());
                case "TASK" -> task(rows, result, result.task());
                case "DELIVERY" -> delivery(rows, result, result.delivery());
                case "BILLING" -> billing(rows, result, result.billing());
                default -> throw new IllegalStateException("Unsupported analysis section: " + section);
            }
        }
        return rows;
    }

    private static void weighing(List<List<Object>> rows, AnalysisVO.MonthlyResp r, AnalysisVO.Weighing w) {
        if (w == null) throw new IllegalStateException("Missing weighing result");
        var o = w.overview();
        add(rows, r, "WEIGHING", "weighing.overview.recordCount", "PROJECT", o.recordCount(), "count", w.timeBasis());
        add(rows, r, "WEIGHING", "weighing.overview.effectiveCount", "PROJECT", o.effectiveCount(), "count", w.timeBasis());
        add(rows, r, "WEIGHING", "weighing.overview.effectiveKg", "PROJECT", o.effectiveKg(), "kg", w.timeBasis());
        add(rows, r, "WEIGHING", "weighing.overview.assignedKg", "PROJECT", o.assignedKg(), "kg", w.timeBasis());
        add(rows, r, "WEIGHING", "weighing.overview.unassignedKg", "PROJECT", o.unassignedKg(), "kg", w.timeBasis());
        add(rows, r, "WEIGHING", "weighing.overview.unallocatableKg", "PROJECT", o.unallocatableKg(), "kg", w.timeBasis());
        add(rows, r, "WEIGHING", "weighing.overview.conservationErrorCount", "PROJECT", o.conservationErrorCount(), "count", w.timeBasis());
        add(rows, r, "WEIGHING", "weighing.overview.conservationDifferenceKg", "PROJECT", o.conservationDifferenceKg(), "kg", w.timeBasis());
        add(rows, r, "WEIGHING", "weighing.overview.effectiveWeightKnownCount", "PROJECT", o.effectiveWeightKnownCount(), "count", w.timeBasis());
        add(rows, r, "WEIGHING", "weighing.overview.effectiveWeightUnknownCount", "PROJECT", o.effectiveWeightUnknownCount(), "count", w.timeBasis());
        for (var row : w.trend()) {
            Map<String, String> values = new LinkedHashMap<>();
            values.put("recordCount", row.recordCount());
            values.put("effectiveKg", row.effectiveKg());
            add(rows, r, "WEIGHING", "weighing.trend.daily", row.period(), json(values),
                    "count,kg", w.timeBasis());
        }
        for (var row : w.waste()) {
            add(rows, r, "WEIGHING", "weighing.waste.recordCount", safeDimension(row.wasteType()), row.recordCount(), "count", w.timeBasis());
            add(rows, r, "WEIGHING", "weighing.waste.effectiveKg", safeDimension(row.wasteType()), row.effectiveKg(), "kg", w.timeBasis());
        }
        var q = w.quality();
        add(rows, r, "WEIGHING", "weighing.quality.untrustedTimeCount", "PROJECT", q.untrustedTimeCount(), "count", w.qualityTimeBasis());
        add(rows, r, "WEIGHING", "weighing.quality.unknownWasteCount", "PROJECT", q.unknownWasteCount(), "count", w.qualityTimeBasis());
        add(rows, r, "WEIGHING", "weighing.quality.pendingCount", "PROJECT", q.pendingCount(), "count", w.qualityTimeBasis());
        add(rows, r, "WEIGHING", "weighing.quality.confirmedCount", "PROJECT", q.confirmedCount(), "count", w.qualityTimeBasis());
        add(rows, r, "WEIGHING", "weighing.quality.correctedCount", "PROJECT", q.correctedCount(), "count", w.qualityTimeBasis());
        add(rows, r, "WEIGHING", "weighing.quality.excludedCount", "PROJECT", q.excludedCount(), "count", w.qualityTimeBasis());
        add(rows, r, "WEIGHING", "weighing.quality.needsEvidenceCount", "PROJECT", q.needsEvidenceCount(), "count", w.qualityTimeBasis());
        add(rows, r, "WEIGHING", "weighing.quality.unallocatableCount", "PROJECT", q.unallocatableCount(), "count", w.qualityTimeBasis());
    }

    private static void task(List<List<Object>> rows, AnalysisVO.MonthlyResp r, AnalysisVO.Task t) {
        if (t == null) throw new IllegalStateException("Missing task result");
        var o = t.overview();
        add(rows, r, "TASK", "task.overview.waitingCount", "PROJECT", o.waitingCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.overview.runningCount", "PROJECT", o.runningCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.overview.completedCount", "PROJECT", o.completedCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.overview.cancelledCount", "PROJECT", o.cancelledCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.overview.totalCount", "PROJECT", o.totalCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.overview.completionRate", "PROJECT", o.completionRate(), "%", t.timeBasis());
        var p = t.points();
        add(rows, r, "TASK", "task.points.pendingCount", "PROJECT", p.pendingCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.points.collectedCount", "PROJECT", p.collectedCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.points.noWasteCount", "PROJECT", p.noWasteCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.points.closedCount", "PROJECT", p.closedCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.points.incompleteCount", "PROJECT", p.incompleteCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.points.eligibleCount", "PROJECT", p.eligibleCount(), "count", t.timeBasis());
        add(rows, r, "TASK", "task.points.resultRate", "PROJECT", p.resultRate(), "%", t.timeBasis());
    }

    private static void delivery(List<List<Object>> rows, AnalysisVO.MonthlyResp r, AnalysisVO.Delivery d) {
        if (d == null) throw new IllegalStateException("Missing delivery result");
        var b = d.batches();
        add(rows, r, "DELIVERY", "delivery.batches.draftCount", "PROJECT", b.draftCount(), "count", d.batchTimeBasis());
        add(rows, r, "DELIVERY", "delivery.batches.transitCount", "PROJECT", b.transitCount(), "count", d.batchTimeBasis());
        add(rows, r, "DELIVERY", "delivery.batches.deliveredCount", "PROJECT", b.deliveredCount(), "count", d.batchTimeBasis());
        add(rows, r, "DELIVERY", "delivery.batches.cancelledCount", "PROJECT", b.cancelledCount(), "count", d.batchTimeBasis());
        add(rows, r, "DELIVERY", "delivery.batches.totalCount", "PROJECT", b.totalCount(), "count", d.batchTimeBasis());
        var a = d.accepted();
        add(rows, r, "DELIVERY", "delivery.accepted.acceptedCount", "PROJECT", a.acceptedCount(), "count", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.accepted.receivedNetKnownCount", "PROJECT", a.receivedNetKnownCount(), "count", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.accepted.receivedNetUnknownCount", "PROJECT", a.receivedNetUnknownCount(), "count", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.accepted.receivedNetKnownKg", "PROJECT", a.receivedNetKnownKg(), "kg", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.accepted.reconciledCount", "PROJECT", a.reconciledCount(), "count", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.accepted.pendingReconciliationCount", "PROJECT", a.pendingReconciliationCount(), "count", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.accepted.uncomputableCount", "PROJECT", a.uncomputableCount(), "count", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.accepted.reconciledEffectiveKg", "PROJECT", a.reconciledEffectiveKg(), "kg", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.accepted.reconciledReceivedKg", "PROJECT", a.reconciledReceivedKg(), "kg", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.accepted.reconciledDifferenceKg", "PROJECT", a.reconciledDifferenceKg(), "kg", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.facility.groupCount", "PROJECT", d.facilityGroupCount(), "count", d.deliveryTimeBasis());
        add(rows, r, "DELIVERY", "delivery.facility.distinctIdCount", "PROJECT", d.distinctFacilityIdCount(), "count", d.deliveryTimeBasis());
        for (var row : d.facilities()) {
            String dimension = row.facilityId() + "|" + (row.facilityName() == null ? "" : AnalysisRules.safeText(row.facilityName()));
            Map<String, String> values = new LinkedHashMap<>();
            values.put("acceptedCount", row.acceptedCount());
            values.put("receivedNetKnownCount", row.receivedNetKnownCount());
            values.put("receivedNetUnknownCount", row.receivedNetUnknownCount());
            values.put("receivedNetKnownKg", row.receivedNetKnownKg());
            add(rows, r, "DELIVERY", "delivery.facility.group", dimension, json(values),
                    "count,count,count,kg", d.deliveryTimeBasis());
        }
    }

    private static void billing(List<List<Object>> rows, AnalysisVO.MonthlyResp r, AnalysisVO.Billing b) {
        if (b == null) throw new IllegalStateException("Missing billing result");
        add(rows, r, "BILLING", "billing.confirmedBaseAmount", "PROJECT", b.confirmedBaseAmount(), "CNY", b.timeBasis());
        add(rows, r, "BILLING", "billing.confirmedAdjustmentAmount", "PROJECT", b.confirmedAdjustmentAmount(), "CNY", b.timeBasis());
        add(rows, r, "BILLING", "billing.confirmedReceivableAmount", "PROJECT", b.confirmedReceivableAmount(), "CNY", b.timeBasis());
        for (var row : b.types()) {
            String dimension = row.runType() + ":" + row.runTypeName();
            add(rows, r, "BILLING", "billing.type.confirmedCount", dimension, row.confirmedCount(), "count", b.timeBasis());
            add(rows, r, "BILLING", "billing.type.confirmedAmount", dimension, row.confirmedAmount(), "CNY", b.timeBasis());
            add(rows, r, "BILLING", "billing.type.draftCount", dimension, row.draftCount(), "count", b.timeBasis());
            add(rows, r, "BILLING", "billing.type.voidCount", dimension, row.voidCount(), "count", b.timeBasis());
            add(rows, r, "BILLING", "billing.type.totalCount", dimension, row.totalCount(), "count", b.timeBasis());
        }
    }

    private static String safeDimension(String value) {
        return value == null ? null : AnalysisRules.safeText(value);
    }

    private static String json(Map<String, String> values) {
        try {
            return JSON.writeValueAsString(values);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Cannot encode analysis Excel value", error);
        }
    }

    private static void add(List<List<Object>> rows, AnalysisVO.MonthlyResp result, String section,
                            String metric, String dimension, String value, String unit, String timeBasis) {
        rows.add(Arrays.asList(result.projectId(), result.month(), result.queriedAt(), section, metric,
                dimension == null ? "" : dimension, value, unit, timeBasis));
    }

    private static final class BufferedResponse extends HttpServletResponseWrapper {
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        private final ServletOutputStream output = new ServletOutputStream() {
            @Override public void write(int b) { buffer.write(b); }
            @Override public void write(byte[] b, int off, int len) { buffer.write(b, off, len); }
            @Override public boolean isReady() { return true; }
            @Override public void setWriteListener(WriteListener listener) {}
        };

        private BufferedResponse(HttpServletResponse response) { super(response); }
        @Override public ServletOutputStream getOutputStream() { return output; }
        @Override public void setContentType(String type) {}
        @Override public void setHeader(String name, String value) {}
        @Override public void addHeader(String name, String value) {}
        @Override public void setContentLength(int len) {}
        private byte[] toByteArray() { return buffer.toByteArray(); }
    }
}
