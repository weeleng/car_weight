package cn.iocoder.yudao.module.sanitation.billing.controller.admin.settlement.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonAnySetter;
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

public final class BillingSettlementVO {
    private BillingSettlementVO() {}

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
            if (parser.hasToken(JsonToken.VALUE_STRING)) {
                return parser.getText();
            }
            return (String) context.handleUnexpectedToken(String.class, parser);
        }
    }

    public static final class StrictIntegerDeserializer extends JsonDeserializer<Integer> {
        @Override
        public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            if (parser.hasToken(JsonToken.VALUE_NULL)) return null;
            if (parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
                return parser.getIntValue();
            }
            return (Integer) context.handleUnexpectedToken(Integer.class, parser);
        }
    }

    @Getter
    @Setter
    public static class GrantCommand extends Strict {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String projectId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String producerId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String userId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String expectedVersion;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String requestId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String reason;
    }

    @Getter
    @Setter
    public static class BatchStatusCommand extends Strict {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String projectId;
        @JsonDeserialize(contentUsing = StrictStringDeserializer.class)
        private List<String> billIds;
    }

    @Getter
    @Setter
    public static class TransitionCommand extends Strict {
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String projectId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String billId;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String expectedVersion;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String requestId;
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        private Integer action;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String reason;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String receiptDate;
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        private Integer receiptMethod;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String receiptRef;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String invoiceDate;
        @JsonDeserialize(using = StrictStringDeserializer.class)
        private String invoiceRef;
    }
}
