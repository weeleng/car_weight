package cn.iocoder.yudao.module.sanitation.operation.api;

import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase.OperationExceptionSourceMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase.OperationExceptionSourceMapper.DeliveryRow;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase.OperationExceptionSourceMapper.TaskPointRow;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase.OperationExceptionSourceMapper.TaskRow;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.exceptioncase.OperationExceptionSourceMapper.WeighingRow;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY, readOnly = true)
public class OperationExceptionSourceApiImpl implements OperationExceptionSourceApi {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final String WEIGHING_QUERY = "sanitation:weighing:query";
    private static final String WEIGHING_REVIEW_QUERY = "sanitation:weighing-review:query";
    private static final String COLLECTION_QUERY = "sanitation:collection:query";
    private static final String DELIVERY_QUERY = "sanitation:delivery:query";
    private static final Set<String> WEIGHING_EXCEPTIONS = Set.of(
            "WEIGHING_NEEDS_EVIDENCE", "WEIGHING_QUALITY", "WEIGHING_UNRESOLVED");
    private static final Set<String> DELIVERY_EXCEPTIONS = Set.of(
            "DELIVERY_UNCOMPUTABLE", "DELIVERY_DIFFERENCE");
    private static final String OBSERVED_WEIGHING = "WEIGHING_RECEIVED_AT";
    private static final String OBSERVED_TASK = "TASK_PLANNED_END_UTC<DB_CUTOFF";
    private static final String OBSERVED_TASK_POINT = "TASK_WORK_DATE_ASIA_SHANGHAI";
    private static final String OBSERVED_DELIVERY = "DELIVERY_LATEST_ACCEPTED_REVISION_BUSINESS_TIME";

    private static final ObjectMapper CANONICAL_MAPPER = new ObjectMapper();
    private static final ObjectWriter CANONICAL_WRITER = canonicalWriter();

    private final ProjectAccessApi projects;
    private final SecurityFrameworkService security;
    private final OperationExceptionSourceMapper mapper;

    @Override
    public CandidatePage readPage(CandidateQuery query) {
        validateQuery(query);
        long tenant = scope(query.projectId(), query.sourceType());
        int limit = query.pageSize();
        long offset = Math.multiplyExact((long) query.pageNo() - 1, (long) limit);
        List<Candidate> rows = new ArrayList<>();
        long total;
        switch (query.sourceType()) {
            case WEIGHING -> {
                LocalDateTime fromUtc = utcStart(query.from());
                LocalDateTime toUtc = utcStart(query.to());
                total = mapper.weighingCount(tenant, query.projectId(), null, fromUtc, toUtc, null);
                for (WeighingRow row : mapper.weighingPage(tenant, query.projectId(), null,
                        fromUtc, toUtc, null, limit, offset)) {
                    rows.add(weighingCandidate(query.projectId(), row));
                }
            }
            case TASK -> {
                LocalDateTime fromUtc = utcStart(query.from());
                LocalDateTime toUtc = utcStart(query.to());
                LocalDateTime cutoff = databaseTime();
                total = mapper.taskCount(tenant, query.projectId(), fromUtc, toUtc, cutoff);
                for (TaskRow row : mapper.taskPage(tenant, query.projectId(), fromUtc, toUtc, cutoff,
                        limit, offset)) {
                    rows.add(taskCandidate(query.projectId(), row));
                }
            }
            case TASK_POINT -> {
                total = mapper.taskPointCount(tenant, query.projectId(), query.from(), query.to());
                for (TaskPointRow row : mapper.taskPointPage(tenant, query.projectId(), query.from(),
                        query.to(), limit, offset)) {
                    rows.add(taskPointCandidate(query.projectId(), row));
                }
            }
            case DELIVERY -> {
                LocalDateTime fromUtc = utcStart(query.from());
                LocalDateTime toUtc = utcStart(query.to());
                total = mapper.deliveryCount(tenant, query.projectId(), fromUtc, toUtc);
                for (DeliveryRow row : mapper.deliveryPage(tenant, query.projectId(), fromUtc, toUtc,
                        limit, offset)) {
                    rows.add(deliveryCandidate(query.projectId(), row));
                }
            }
            default -> throw exception(BAD_REQUEST);
        }
        return new CandidatePage(total, rows);
    }

    @Override
    public Candidate resolve(SourceKey key) {
        validateKey(key);
        long tenant = scope(key.projectId(), key.sourceType());
        return switch (key.sourceType()) {
            case WEIGHING -> {
                WeighingRow row = mapper.weighingById(tenant, key.projectId(), key.sourceId(), key.exceptionType());
                yield row == null ? null : weighingCandidate(key.projectId(), row);
            }
            case TASK -> {
                TaskRow row = mapper.taskById(tenant, key.projectId(), key.sourceId(), databaseTime());
                yield row == null ? null : taskCandidate(key.projectId(), row);
            }
            case TASK_POINT -> {
                TaskPointRow row = mapper.taskPointById(tenant, key.projectId(), key.sourceId());
                yield row == null ? null : taskPointCandidate(key.projectId(), row);
            }
            case DELIVERY -> {
                DeliveryRow row = mapper.deliveryById(tenant, key.projectId(), key.sourceId(), key.exceptionType());
                yield row == null ? null : deliveryCandidate(key.projectId(), row);
            }
        };
    }

    private long scope(long projectId, SourceType sourceType) {
        if (projectId <= 0 || sourceType == null) throw exception(BAD_REQUEST);
        long tenant = projects.requireTenant();
        projects.requireProject(projectId);
        requirePermissions(sourceType);
        return tenant;
    }

    private void requirePermissions(SourceType sourceType) {
        boolean allowed = switch (sourceType) {
            case WEIGHING -> permission(WEIGHING_QUERY) && permission(WEIGHING_REVIEW_QUERY);
            case TASK, TASK_POINT -> permission(COLLECTION_QUERY);
            case DELIVERY -> permission(DELIVERY_QUERY) && permission(WEIGHING_QUERY)
                    && permission(WEIGHING_REVIEW_QUERY);
        };
        if (!allowed) throw exception(FORBIDDEN);
    }

    private boolean permission(String value) {
        return security != null && security.hasPermission(value);
    }

    private LocalDateTime databaseTime() {
        LocalDateTime value = mapper.databaseTime();
        if (value == null) throw new IllegalStateException("Missing database UTC time");
        return value;
    }

    private static void validateQuery(CandidateQuery query) {
        if (query == null || query.projectId() <= 0 || query.sourceType() == null
                || query.from() == null || query.to() == null || !query.from().isBefore(query.to())
                || ChronoUnit.DAYS.between(query.from(), query.to()) > 31
                || query.pageNo() < 1 || query.pageSize() < 1 || query.pageSize() > 100) {
            throw exception(BAD_REQUEST);
        }
    }

    private static void validateKey(SourceKey key) {
        if (key == null || key.projectId() <= 0 || key.sourceType() == null || key.sourceId() <= 0
                || key.exceptionType() == null || key.exceptionType().isBlank()) {
            throw exception(BAD_REQUEST);
        }
        boolean validType = switch (key.sourceType()) {
            case WEIGHING -> WEIGHING_EXCEPTIONS.contains(key.exceptionType());
            case TASK -> "TASK_OVERDUE".equals(key.exceptionType());
            case TASK_POINT -> "TASK_POINT_INCOMPLETE".equals(key.exceptionType());
            case DELIVERY -> DELIVERY_EXCEPTIONS.contains(key.exceptionType());
        };
        if (!validType) throw exception(BAD_REQUEST);
    }

    private static Candidate weighingCandidate(long projectId, WeighingRow row) {
        if (row == null || row.receivedAt() == null || row.reviewDecision() == null
                || row.reviewRevision() < 0 || !WEIGHING_EXCEPTIONS.contains(row.exceptionType())) {
            throw new IllegalStateException("Invalid weighing candidate");
        }
        String sourceVersion = Integer.toString(row.reviewRevision());
        String businessTime = utcIso(row.receivedAt());
        LinkedHashMap<String, Object> snapshot = baseSnapshot(projectId, SourceType.WEIGHING,
                row.sourceId(), row.exceptionType(), sourceVersion, businessTime);
        snapshot.put("reviewRevision", row.reviewRevision());
        snapshot.put("reviewDecision", row.reviewDecision());
        snapshot.put("occurredAt", utcIso(row.occurredAt()));
        snapshot.put("timeQuality", row.timeQuality());
        snapshot.put("measurementStatus", row.measurementStatus());
        snapshot.put("weighingMode", row.weighingMode());
        snapshot.put("netWeight", decimal(row.netWeight()));
        snapshot.put("vehicleHistoryId", row.vehicleHistoryId() == null ? null : Long.toString(row.vehicleHistoryId()));
        snapshot.put("measurementProblem", row.measurementProblem());
        snapshot.put("timeProblem", row.timeProblem());
        snapshot.put("attributionProblem", row.attributionProblem());
        snapshot.put("unallocatable", row.unallocatable());
        snapshot.put("accepted", row.accepted());
        snapshot.put("unresolved", row.unresolved());
        return candidate(projectId, SourceType.WEIGHING, row.sourceId(), row.exceptionType(),
                sourceVersion, businessTime, OBSERVED_WEIGHING, snapshot);
    }

    private static Candidate taskCandidate(long projectId, TaskRow row) {
        if (row == null || row.taskVersion() <= 0 || (row.taskStatus() != 0 && row.taskStatus() != 1)
                || row.workDate() == null || row.plannedEnd() == null) {
            throw new IllegalStateException("Invalid task candidate");
        }
        String sourceVersion = Integer.toString(row.taskVersion());
        String businessTime = utcIso(row.plannedEnd());
        LinkedHashMap<String, Object> snapshot = baseSnapshot(projectId, SourceType.TASK,
                row.sourceId(), "TASK_OVERDUE", sourceVersion, businessTime);
        snapshot.put("taskVersion", row.taskVersion());
        snapshot.put("taskStatus", row.taskStatus());
        snapshot.put("workDate", row.workDate().toString());
        snapshot.put("plannedStart", utcIso(row.plannedStart()));
        snapshot.put("plannedEnd", businessTime);
        return candidate(projectId, SourceType.TASK, row.sourceId(), "TASK_OVERDUE",
                sourceVersion, businessTime, OBSERVED_TASK, snapshot);
    }

    private static Candidate taskPointCandidate(long projectId, TaskPointRow row) {
        if (row == null || row.taskId() <= 0 || row.taskVersion() <= 0 || row.taskStatus() != 2
                || row.workDate() == null || row.resultStatus() != 4) {
            throw new IllegalStateException("Invalid task point candidate");
        }
        String resultAt = utcIso(row.resultAt());
        String sourceVersion = sha256Hex("taskVersion=" + row.taskVersion() + ";resultStatus="
                + row.resultStatus() + ";resultAt=" + (resultAt == null ? "null" : resultAt));
        String businessTime = row.workDate().atStartOfDay(BUSINESS_ZONE).toInstant()
                .truncatedTo(ChronoUnit.MILLIS).toString();
        LinkedHashMap<String, Object> snapshot = baseSnapshot(projectId, SourceType.TASK_POINT,
                row.sourceId(), "TASK_POINT_INCOMPLETE", sourceVersion, businessTime);
        snapshot.put("taskId", Long.toString(row.taskId()));
        snapshot.put("taskVersion", row.taskVersion());
        snapshot.put("taskStatus", row.taskStatus());
        snapshot.put("workDate", row.workDate().toString());
        snapshot.put("resultStatus", row.resultStatus());
        snapshot.put("resultAt", resultAt);
        return candidate(projectId, SourceType.TASK_POINT, row.sourceId(), "TASK_POINT_INCOMPLETE",
                sourceVersion, businessTime, OBSERVED_TASK_POINT, snapshot);
    }

    private static Candidate deliveryCandidate(long projectId, DeliveryRow row) {
        if (row == null || row.deliveryStatus() != 2 || row.resultStatus() != 2 || row.revision() <= 0
                || row.businessTime() == null || !DELIVERY_EXCEPTIONS.contains(row.exceptionType())) {
            throw new IllegalStateException("Invalid delivery candidate");
        }
        validateDeliveryCondition(row);
        String sourceVersion = Integer.toString(row.revision());
        String businessTime = utcIso(row.businessTime());
        LinkedHashMap<String, Object> snapshot = baseSnapshot(projectId, SourceType.DELIVERY,
                row.sourceId(), row.exceptionType(), sourceVersion, businessTime);
        snapshot.put("deliveryStatus", row.deliveryStatus());
        snapshot.put("resultStatus", row.resultStatus());
        snapshot.put("revision", row.revision());
        snapshot.put("reconciliationStatus", row.reconciliationStatus());
        snapshot.put("pendingCount", row.pendingCount());
        snapshot.put("effectiveKg", decimal(row.effectiveKg()));
        snapshot.put("receivedNetWeight", decimal(row.receivedNetWeight()));
        snapshot.put("differenceKg", decimal(row.differenceKg()));
        snapshot.put("reminderPct", decimal(row.reminderPct()));
        snapshot.put("basisSha256", row.basisSha256());
        snapshot.put("basisAt", utcIso(row.basisAt()));
        return candidate(projectId, SourceType.DELIVERY, row.sourceId(), row.exceptionType(),
                sourceVersion, businessTime, OBSERVED_DELIVERY, snapshot);
    }

    private static void validateDeliveryCondition(DeliveryRow row) {
        if ("DELIVERY_UNCOMPUTABLE".equals(row.exceptionType())) {
            boolean uncomputable = (row.reconciliationStatus() != null && row.reconciliationStatus() == 0)
                    || (row.pendingCount() != null && row.pendingCount() > 0);
            if (!uncomputable) throw new IllegalStateException("Invalid uncomputable delivery candidate");
            return;
        }
        boolean exceeded = row.differenceKg() != null && row.effectiveKg() != null
                && row.effectiveKg().signum() > 0
                && row.reminderPct() != null && row.reminderPct().signum() >= 0
                && row.pendingCount() != null && row.pendingCount() == 0
                && row.differenceKg().abs().multiply(BigDecimal.valueOf(100))
                        .compareTo(row.reminderPct().multiply(row.effectiveKg())) > 0;
        if (!exceeded) throw new IllegalStateException("Invalid difference delivery candidate");
    }

    private static LinkedHashMap<String, Object> baseSnapshot(long projectId, SourceType sourceType,
                                                               long sourceId, String exceptionType,
                                                               String sourceVersion, String businessTime) {
        LinkedHashMap<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("projectId", Long.toString(projectId));
        snapshot.put("sourceType", sourceType.name());
        snapshot.put("sourceId", Long.toString(sourceId));
        snapshot.put("exceptionType", exceptionType);
        snapshot.put("sourceVersion", sourceVersion);
        snapshot.put("businessTime", businessTime);
        return snapshot;
    }

    private static Candidate candidate(long projectId, SourceType sourceType, long sourceId,
                                       String exceptionType, String sourceVersion, String businessTime,
                                       String observedBasis, LinkedHashMap<String, Object> snapshot) {
        String json = canonicalJson(snapshot);
        return new Candidate(new SourceKey(projectId, sourceType, sourceId, exceptionType),
                sourceVersion, businessTime, observedBasis, sha256Hex(json), json);
    }

    private static String canonicalJson(LinkedHashMap<String, Object> snapshot) {
        try {
            return CANONICAL_WRITER.writeValueAsString(snapshot).replace("\r\n", "\n").replace('\r', '\n');
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Cannot serialize exception source snapshot", error);
        }
    }

    private static ObjectWriter canonicalWriter() {
        DefaultPrettyPrinter printer = new DefaultPrettyPrinter();
        DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
        printer.indentObjectsWith(indenter);
        printer.indentArraysWith(indenter);
        return CANONICAL_MAPPER.writer(printer);
    }

    private static String sha256Hex(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    private static LocalDateTime utcStart(LocalDate date) {
        return date.atStartOfDay(BUSINESS_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    private static String utcIso(LocalDateTime utc) {
        return utc == null ? null : utc.toInstant(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS).toString();
    }

    private static String decimal(BigDecimal value) {
        return value == null ? null : value.toPlainString();
    }
}
