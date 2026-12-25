package cn.iocoder.yudao.module.sanitation.billing.service.settlement;

import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.settlement.BillSettlementMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.RequiredArgsConstructor;
import org.mybatis.spring.SqlSessionHolder;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class BillingSettlementCommandSupport {
    private static final DateTimeFormatter UTC = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

    private final ObjectMapper json;
    private final SqlSessionTemplate sessions;
    private final BillSettlementMapper settlements;

    public LocalDateTime nowUtc() {
        LocalDateTime value = settlements.databaseTime();
        if (value == null) throw new IllegalStateException("Database UTC time unavailable");
        return value;
    }

    public void requireLockTransaction() {
        if (!(TransactionSynchronizationManager.getResource(sessions.getSqlSessionFactory()) instanceof SqlSessionHolder holder)) {
            throw new IllegalStateException("Settlement requires the project-lock transaction");
        }
        holder.getSqlSession().clearCache();
    }

    public String digest(Object... fields) {
        try {
            String canonical = json.writer().with(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                    .writeValueAsString(Arrays.asList(fields));
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (JsonProcessingException | NoSuchAlgorithmException error) {
            throw new IllegalStateException("Cannot hash settlement command", error);
        }
    }

    public String encode(Object value) {
        try {
            String encoded = json.writer().with(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                    .writeValueAsString(value);
            if (encoded.getBytes(StandardCharsets.UTF_8).length > 65535) {
                throw new IllegalStateException("Settlement snapshot too large");
            }
            return encoded;
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Cannot write settlement snapshot", error);
        }
    }

    public JsonNode decode(String value) {
        try {
            return json.readTree(value);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Invalid stored settlement snapshot", error);
        }
    }

    public BillingSettlementRules.Snapshot decodeSnapshot(String value) {
        JsonNode node = decode(value);
        return new BillingSettlementRules.Snapshot(
                BillingSettlementRules.version(text(node, "version"), "版本"),
                integer(node, "paidStatus"),
                date(node, "receiptDate"),
                nullableInteger(node, "receiptMethod"),
                nullableText(node, "receiptRef"),
                integer(node, "invoiceStatus"),
                date(node, "invoiceDate"),
                nullableText(node, "invoiceRef"));
    }

    public String time(LocalDateTime value) {
        return value == null ? null : value.format(UTC);
    }

    public static String utcText(LocalDateTime value) {
        return value == null ? null : value.format(UTC);
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isTextual()) throw new IllegalStateException("Invalid snapshot " + field);
        return value.asText();
    }

    private static String nullableText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return null;
        if (!value.isTextual()) throw new IllegalStateException("Invalid snapshot " + field);
        return value.asText();
    }

    private static int integer(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.canConvertToInt()) throw new IllegalStateException("Invalid snapshot " + field);
        return value.asInt();
    }

    private static Integer nullableInteger(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return null;
        if (!value.canConvertToInt()) throw new IllegalStateException("Invalid snapshot " + field);
        return value.asInt();
    }

    private static LocalDate date(JsonNode node, String field) {
        String value = nullableText(node, field);
        return value == null ? null : BillingSettlementRules.date(value, field);
    }
}
