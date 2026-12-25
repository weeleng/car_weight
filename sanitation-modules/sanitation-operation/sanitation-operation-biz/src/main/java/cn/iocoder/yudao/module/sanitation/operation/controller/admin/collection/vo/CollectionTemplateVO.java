package cn.iocoder.yudao.module.sanitation.operation.controller.admin.collection.vo;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Getter;
import lombok.Setter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

public final class CollectionTemplateVO {
    private CollectionTemplateVO() {}

    public static class Strict {
        @JsonIgnore
        private final Map<String, Object> unknownFields = new LinkedHashMap<>();

        @JsonAnySetter
        public void putUnknown(String name, Object value) {
            unknownFields.put(name, value);
        }

        @JsonIgnore
        public void rejectUnknown() {
            if (!unknownFields.isEmpty()) throw invalidParamException("不接受未知字段");
        }
    }

    public static final class StrictStringDeserializer extends JsonDeserializer<String> {
        @Override
        public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            if (parser.hasToken(JsonToken.VALUE_NULL)) return null;
            if (parser.hasToken(JsonToken.VALUE_STRING)) return parser.getText();
            return (String) context.handleUnexpectedToken(String.class, parser);
        }
    }

    public static final class StrictIntegerDeserializer extends JsonDeserializer<Integer> {
        @Override
        public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            if (parser.hasToken(JsonToken.VALUE_NULL)) return null;
            if (parser.hasToken(JsonToken.VALUE_NUMBER_INT)) return parser.getIntValue();
            return (Integer) context.handleUnexpectedToken(Integer.class, parser);
        }
    }

    @Getter
    @Setter
    public static class PointInput extends Strict {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String producerId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String servicePointId;
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        private Integer sequenceNo;
    }

    @Getter
    @Setter
    public static class SelectionInput extends Strict {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String scheduleId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String scheduleVersionId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String routeVersionId;
    }

    @Getter
    @Setter
    public static class RouteCreateCommand extends Strict {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String projectId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String requestId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String name;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String wasteType;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String remark;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String reason;
        private List<PointInput> points;

        @Override
        public void rejectUnknown() {
            super.rejectUnknown();
            if (points != null) points.forEach(PointInput::rejectUnknown);
        }
    }

    @Getter
    @Setter
    public static class RouteUpdateCommand extends RouteCreateCommand {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String id;
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        private Integer expectedVersion;
    }

    @Getter
    @Setter
    public static class EnabledCommand extends Strict {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String projectId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String requestId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String id;
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        private Integer expectedVersion;
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        private Integer enabled;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String reason;
    }

    @Getter
    @Setter
    public static class ScheduleCreateCommand extends Strict {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String projectId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String requestId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String name;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String routeId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String routeVersionId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String vehicleId;
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        private Integer weekMask;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String validFrom;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String validTo;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String startTime;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String endTime;
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        private Integer endDayOffset;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String remark;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String reason;
    }

    @Getter
    @Setter
    public static class ScheduleUpdateCommand extends ScheduleCreateCommand {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String id;
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        private Integer expectedVersion;
    }

    @Getter
    @Setter
    public static class GenerationCommand extends Strict {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String projectId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String requestId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String workDate;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String planName;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String remark;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String reason;
        private List<SelectionInput> selections;

        @Override
        public void rejectUnknown() {
            super.rejectUnknown();
            if (selections != null) selections.forEach(SelectionInput::rejectUnknown);
        }
    }

    public record VersionResult(String id, String versionId, int version, int enabled) {}

    public record RouteSummary(String id, String projectId, int currentVersion, String currentVersionId,
                               int enabled, String name, String wasteType, long pointCount, String remark) {}

    public record RouteVersionSummary(String id, String versionId, int version, int enabled, String name,
                                      String wasteType, String remark, String actorId, String actedAt,
                                      String reason) {}

    public record RoutePointView(String producerId, String servicePointId, int sequenceNo,
                                 String producerName, String pointName) {}

    public record RouteDetail(String id, String versionId, int version, int enabled, String name,
                              String wasteType, String remark, String actorId, String actedAt,
                              String reason, String projectId, int currentVersion, String currentVersionId,
                              int currentEnabled, List<RoutePointView> points) {}

    public record ScheduleSummary(String id, String projectId, int currentVersion, String currentVersionId,
                                  int enabled, String name, String routeId, String routeVersionId,
                                  String routeName, String wasteType, String vehicleId, int weekMask,
                                  String validFrom, String validTo, String startTime, String endTime,
                                  int endDayOffset, String remark) {}

    public record ScheduleVersionSummary(String id, String versionId, int version, int enabled, String name,
                                         String routeId, String routeVersionId, String routeName,
                                         String wasteType, String vehicleId, int weekMask, String validFrom,
                                         String validTo, String startTime, String endTime, int endDayOffset,
                                         String remark, String actorId, String actedAt, String reason) {}

    public record ScheduleDetail(String id, String versionId, int version, int enabled, String name,
                                 String routeId, String routeVersionId, String routeName, String wasteType,
                                 String vehicleId, int weekMask, String validFrom, String validTo,
                                 String startTime, String endTime, int endDayOffset, String remark,
                                 String actorId, String actedAt, String reason, String projectId,
                                 int currentVersion, String currentVersionId, int currentEnabled) {}

    public record PreviewRow(String scheduleId, String scheduleVersionId, String scheduleName,
                             String routeId, String routeVersionId, String routeName, String vehicleId,
                             String plate, String wasteType, String workDate, String plannedStart,
                             String plannedEnd, long pointCount, String status, String reasonCode,
                             String generationId) {}

    public record GenerationRow(String id, String projectId, String scheduleId, String scheduleVersionId,
                                String scheduleName, String routeId, String routeVersionId, String routeName,
                                String workDate, String planId, String taskId, String requestId,
                                String actorId, String generatedAt) {}
}
