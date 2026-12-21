package cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

public final class WeighingReviewPageReqVO {
    public enum Status { PENDING, CONFIRMED, CORRECTED, EXCLUDED, NEEDS_EVIDENCE }
    public enum ExceptionType { MEASUREMENT, TIME_OR_VEHICLE, ATTRIBUTION, UNALLOCATABLE }

    public String projectId;
    public String vehicleId;
    public String receivedFrom;
    public String receivedTo;
    public Status reviewStatus;
    public ExceptionType exceptionType;
    public Integer pageNo = 1;
    public Integer pageSize = 10;

    public void setProjectId(String value) { projectId = value; }
    public void setVehicleId(String value) { vehicleId = value; }
    public void setReceivedFrom(String value) { receivedFrom = value; }
    public void setReceivedTo(String value) { receivedTo = value; }
    public void setReviewStatus(Status value) { reviewStatus = value; }
    public void setExceptionType(ExceptionType value) { exceptionType = value; }
    public void setPageNo(Integer value) { pageNo = value; }
    public void setPageSize(Integer value) { pageSize = value; }

    public Criteria criteria() {
        var from = parse(receivedFrom);
        var to = parse(receivedTo);
        if (from != null && to != null && !from.isBefore(to)) throw exception(BAD_REQUEST);
        return new Criteria(WeighingReviewSubmitReqVO.id(projectId), WeighingReviewSubmitReqVO.id(vehicleId),
                from, to, reviewStatus == null ? null : reviewStatus.name(),
                exceptionType == null ? null : exceptionType.name(), offset(pageNo, pageSize), pageSize);
    }

    public static long offset(Integer no, Integer size) {
        if (no == null || no < 1 || size == null || size < 1 || size > 100) throw exception(BAD_REQUEST);
        return ((long) no - 1) * size;
    }

    private static LocalDateTime parse(String input) {
        if (input == null) return null;
        if (!input.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?Z")
                || input.compareTo("1000") < 0) throw exception(BAD_REQUEST);
        try {
            return LocalDateTime.ofInstant(Instant.parse(input), ZoneOffset.UTC);
        } catch (DateTimeParseException e) {
            throw exception(BAD_REQUEST);
        }
    }

    public record Criteria(Long projectId, Long vehicleId, LocalDateTime fromUtc, LocalDateTime toUtc,
                           String status, String exception, long offset, int limit) {}
}
