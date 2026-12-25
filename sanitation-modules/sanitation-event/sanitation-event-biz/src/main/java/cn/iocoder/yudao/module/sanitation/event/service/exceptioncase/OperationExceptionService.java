package cn.iocoder.yudao.module.sanitation.event.service.exceptioncase;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.CandidateRow;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.CreateReq;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.EventDetail;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.EventRow;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.LogRow;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.Result;
import cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo.OperationExceptionVO.TransitionReq;
import cn.iocoder.yudao.module.sanitation.event.dal.dataobject.exceptioncase.OperationExceptionDO;
import cn.iocoder.yudao.module.sanitation.event.dal.dataobject.exceptioncase.OperationExceptionLogDO;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.exceptioncase.OperationExceptionLogMapper;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.exceptioncase.OperationExceptionMapper;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.exceptioncase.OperationExceptionMapper.ActiveKey;
import cn.iocoder.yudao.module.sanitation.event.service.exceptioncase.OperationExceptionRules.Action;
import cn.iocoder.yudao.module.sanitation.event.service.exceptioncase.OperationExceptionRules.Transition;
import cn.iocoder.yudao.module.sanitation.event.service.exceptioncase.OperationExceptionRules.Window;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.Candidate;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.CandidatePage;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.CandidateQuery;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.SourceKey;
import cn.iocoder.yudao.module.sanitation.operation.api.OperationExceptionSourceApi.SourceType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.mybatis.spring.SqlSessionHolder;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.NOT_FOUND;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

@Service
@RequiredArgsConstructor
public class OperationExceptionService {
    private static final TypeReference<LinkedHashMap<String, Object>> SNAPSHOT_TYPE = new TypeReference<>() {};

    private final OperationExceptionMapper exceptions;
    private final OperationExceptionLogMapper logs;
    private final OperationExceptionSourceApi sources;
    private final ProjectAccessApi projects;
    private final SecurityFrameworkService security;
    private final SqlSessionTemplate sessions;
    private final ObjectMapper json;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public PageResult<CandidateRow> candidates(String projectIdValue, String sourceTypeValue,
                                               String from, String to, int pageNo, int pageSize) {
        long projectId = OperationExceptionRules.id(projectIdValue, "项目编号");
        String sourceType = OperationExceptionRules.sourceType(sourceTypeValue, true);
        Window window = OperationExceptionRules.window(from, to);
        OperationExceptionRules.page(pageNo, pageSize);

        long tenant = projects.requireTenant();
        projects.requireProject(projectId);
        OperationExceptionPermissions.requireQuery(security);
        OperationExceptionPermissions.requireSourceQuery(security, sourceType);
        if ("MANUAL".equals(sourceType)) {
            return new PageResult<>(List.of(), 0L);
        }

        SourceType domainType = sourceEnum(sourceType);
        CandidatePage page = sources.readPage(new CandidateQuery(projectId, domainType,
                window.from(), window.to(), pageNo, pageSize));
        Map<String, Long> active = activeEventIds(tenant, projectId, sourceType, page.rows());
        List<CandidateRow> rows = new ArrayList<>(page.rows().size());
        for (Candidate candidate : page.rows()) {
            if (candidate == null || candidate.key() == null
                    || candidate.key().projectId() != projectId
                    || candidate.key().sourceType() != domainType
                    || candidate.canonicalDigest() == null || candidate.sourceSnapshot() == null) {
                throw new IllegalStateException("Inconsistent exception source candidate");
            }
            if (!OperationExceptionRules.sha256Hex(candidate.sourceSnapshot()).equals(candidate.canonicalDigest())) {
                throw new IllegalStateException("Exception source snapshot digest mismatch");
            }
            Long activeId = active.get(candidateKey(candidate.key().sourceId(), candidate.key().exceptionType()));
            rows.add(new CandidateRow(Long.toString(projectId), sourceType,
                    Long.toString(candidate.key().sourceId()), candidate.key().exceptionType(),
                    candidate.sourceVersion(), candidate.sourceBusinessTime(), candidate.observedBasis(),
                    candidate.canonicalDigest(), parseSnapshot(candidate.sourceSnapshot()),
                    activeId == null ? null : Long.toString(activeId)));
        }
        return new PageResult<>(rows, page.total());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public PageResult<EventRow> page(String projectIdValue, String sourceTypeValue, String from, String to,
                                     Integer statusValue, String exceptionTypeValue, int pageNo, int pageSize) {
        long projectId = OperationExceptionRules.id(projectIdValue, "项目编号");
        String sourceType = OperationExceptionRules.sourceType(sourceTypeValue, true);
        Window window = OperationExceptionRules.window(from, to);
        Integer status = OperationExceptionRules.status(statusValue);
        String exceptionType = OperationExceptionRules.exceptionType(sourceType, exceptionTypeValue, false);
        long offset = OperationExceptionRules.offset(pageNo, pageSize);

        long tenant = projects.requireTenant();
        projects.requireProject(projectId);
        OperationExceptionPermissions.requireQuery(security);
        OperationExceptionPermissions.requireSourceQuery(security, sourceType);
        long total = exceptions.pageCount(tenant, projectId, sourceType, window.fromUtc(), window.toUtc(),
                status, exceptionType);
        List<EventRow> rows = exceptions.page(tenant, projectId, sourceType, window.fromUtc(), window.toUtc(),
                status, exceptionType, pageSize, offset).stream().map(this::eventRow).toList();
        return new PageResult<>(rows, total);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public EventDetail get(String projectIdValue, String idValue) {
        long projectId = OperationExceptionRules.id(projectIdValue, "项目编号");
        long id = OperationExceptionRules.id(idValue, "事件编号");
        long tenant = projects.requireTenant();
        projects.requireProject(projectId);
        OperationExceptionPermissions.requireQuery(security);
        OperationExceptionDO row = exceptions.selectScoped(tenant, projectId, id);
        if (row == null) throw exception(NOT_FOUND);
        OperationExceptionPermissions.requireSourceQuery(security, row.getSourceType());
        return detail(row);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public PageResult<LogRow> logs(String projectIdValue, String idValue, int pageNo, int pageSize) {
        long projectId = OperationExceptionRules.id(projectIdValue, "项目编号");
        long id = OperationExceptionRules.id(idValue, "事件编号");
        long offset = OperationExceptionRules.offset(pageNo, pageSize);
        long tenant = projects.requireTenant();
        projects.requireProject(projectId);
        OperationExceptionPermissions.requireQuery(security);
        OperationExceptionDO row = exceptions.selectScoped(tenant, projectId, id);
        if (row == null) throw exception(NOT_FOUND);
        OperationExceptionPermissions.requireSourceQuery(security, row.getSourceType());
        long total = logs.count(tenant, projectId, id);
        List<LogRow> rows = logs.page(tenant, projectId, id, pageSize, offset).stream()
                .map(this::logRow).toList();
        return new PageResult<>(rows, total);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result create(CreateReq req) {
        if (req == null) throw invalidParamException("缺少登记请求");
        long projectId = OperationExceptionRules.id(req.getProjectId(), "项目编号");
        String sourceType = OperationExceptionRules.sourceType(req.getSourceType(), true);
        String title = OperationExceptionRules.text(req.getTitle(), 128, "标题");
        String description = OperationExceptionRules.text(req.getDescription(), 512, "描述");
        int severity = OperationExceptionRules.severity(req.getSeverity());
        String requestId = OperationExceptionRules.requestId(req.getRequestId());
        boolean manual = "MANUAL".equals(sourceType);
        Long sourceId;
        String exceptionType;
        String expectedDigest;
        if (manual) {
            if (req.getSourceId() != null && !req.getSourceId().isBlank()) {
                throw invalidParamException("人工登记不接受来源编号");
            }
            if (req.getExpectedDigest() != null && !req.getExpectedDigest().isBlank()) {
                throw invalidParamException("人工登记不接受来源摘要");
            }
            if (req.getExceptionType() != null && !req.getExceptionType().isBlank()
                    && !"MANUAL".equals(req.getExceptionType())) {
                throw invalidParamException("人工登记异常类型必须为MANUAL");
            }
            sourceId = null;
            exceptionType = "MANUAL";
            expectedDigest = null;
        } else {
            sourceId = OperationExceptionRules.id(req.getSourceId(), "来源编号");
            exceptionType = OperationExceptionRules.exceptionType(sourceType, req.getExceptionType(), true);
            expectedDigest = OperationExceptionRules.expectedDigest(req.getExpectedDigest(), true);
        }

        long tenant = projects.requireTenant();
        long actor = actor();
        OperationExceptionPermissions.requireCreate(security);
        OperationExceptionPermissions.requireSourceQuery(security, sourceType);
        String requestSha = OperationExceptionRules.createDigest(tenant, projectId, actor, requestId,
                sourceType, sourceId, exceptionType, expectedDigest, title, description, severity);

        projects.lockProject(projectId);
        clearSessionCache();
        projects.requireProject(projectId);
        OperationExceptionPermissions.requireCreate(security);
        OperationExceptionPermissions.requireSourceQuery(security, sourceType);

        OperationExceptionLogDO prior = logs.selectByRequestIdForUpdate(tenant, projectId, requestId);
        if (prior != null) {
            ensureRequest(prior, actor, "CREATE", requestSha);
            return new Result(Long.toString(prior.getExceptionId()), prior.getToStatus(), prior.getResultVersion());
        }

        String sourceVersion = null;
        String sourceSnapshot = null;
        String sourceSha = null;
        if (!manual) {
            Candidate resolved = sources.resolve(new SourceKey(projectId, sourceEnum(sourceType),
                    sourceId, exceptionType));
            if (resolved == null || resolved.key() == null
                    || resolved.key().projectId() != projectId
                    || resolved.key().sourceType() != sourceEnum(sourceType)
                    || resolved.key().sourceId() != sourceId
                    || !exceptionType.equals(resolved.key().exceptionType())
                    || resolved.sourceVersion() == null
                    || resolved.sourceSnapshot() == null || resolved.canonicalDigest() == null
                    || !OperationExceptionRules.sha256Hex(resolved.sourceSnapshot())
                            .equals(resolved.canonicalDigest())
                    || !resolved.canonicalDigest().equals(expectedDigest)) {
                throw exception(OperationExceptionRules.SOURCE_CONFLICT);
            }
            OperationExceptionDO active = exceptions.selectActiveForUpdate(tenant, projectId,
                    sourceType, sourceId, exceptionType);
            if (active != null) throw exception(OperationExceptionRules.ACTIVE_CONFLICT);
            sourceVersion = resolved.sourceVersion();
            sourceSnapshot = resolved.sourceSnapshot();
            sourceSha = resolved.canonicalDigest();
        }

        LocalDateTime observedAt = exceptions.databaseTime();
        if (observedAt == null) throw new IllegalStateException("Missing database UTC time");
        OperationExceptionDO row = new OperationExceptionDO();
        row.setTenantId(tenant);
        row.setProjectId(projectId);
        row.setSourceType(sourceType);
        row.setSourceId(sourceId);
        row.setExceptionType(exceptionType);
        row.setSourceVersion(sourceVersion);
        row.setSourceSnapshot(sourceSnapshot);
        row.setSourceSha256(sourceSha);
        row.setObservedAt(observedAt);
        row.setTitle(title);
        row.setDescription(description);
        row.setSeverity(severity);
        row.setStatus(OperationExceptionRules.STATUS_WAITING);
        row.setVersion(1);
        row.setActiveMarker(1);
        row.setCreatedByUserId(actor);
        row.setCreator(Long.toString(actor));
        row.setUpdater(Long.toString(actor));
        row.setDeleted(false);
        if (exceptions.insert(row) != 1 || row.getId() == null) {
            throw new IllegalStateException("Exception event insertion failed");
        }

        OperationExceptionLogDO log = new OperationExceptionLogDO();
        log.setTenantId(tenant);
        log.setProjectId(projectId);
        log.setExceptionId(row.getId());
        log.setRequestId(requestId);
        log.setRequestSha256(requestSha);
        log.setActionType("CREATE");
        log.setFromStatus(null);
        log.setToStatus(OperationExceptionRules.STATUS_WAITING);
        log.setResultVersion(1);
        log.setActorUserId(actor);
        log.setActedAt(observedAt);
        log.setReason(title);
        log.setCreator(Long.toString(actor));
        log.setUpdater(Long.toString(actor));
        log.setDeleted(false);
        if (logs.insert(log) != 1) throw new IllegalStateException("Exception log insertion failed");
        return new Result(Long.toString(row.getId()), OperationExceptionRules.STATUS_WAITING, 1);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Result transition(TransitionReq req) {
        if (req == null) throw invalidParamException("缺少处置请求");
        long projectId = OperationExceptionRules.id(req.getProjectId(), "项目编号");
        long eventId = OperationExceptionRules.id(req.getId(), "事件编号");
        int expectedVersion = OperationExceptionRules.expectedVersion(req.getExpectedVersion());
        Action action = OperationExceptionRules.action(req.getAction());
        String requestId = OperationExceptionRules.requestId(req.getRequestId());
        String reason = OperationExceptionRules.text(req.getReason(), 512, "处理说明");

        long tenant = projects.requireTenant();
        long actor = actor();
        OperationExceptionPermissions.requireAction(security, action);
        String requestSha = OperationExceptionRules.transitionDigest(tenant, projectId, actor, requestId,
                eventId, expectedVersion, action, reason);

        projects.lockProject(projectId);
        clearSessionCache();
        projects.requireProject(projectId);
        OperationExceptionPermissions.requireAction(security, action);

        OperationExceptionDO row = exceptions.selectScopedForUpdate(tenant, projectId, eventId);
        if (row == null) throw exception(NOT_FOUND);
        OperationExceptionPermissions.requireSourceQuery(security, row.getSourceType());

        OperationExceptionLogDO prior = logs.selectByRequestIdForUpdate(tenant, projectId, requestId);
        if (prior != null) {
            ensureRequest(prior, actor, action.name(), requestSha);
            return new Result(Long.toString(prior.getExceptionId()), prior.getToStatus(), prior.getResultVersion());
        }

        if (row.getStatus() == null || !Objects.equals(row.getVersion(), expectedVersion)) {
            throw exception(OperationExceptionRules.STATE_CONFLICT);
        }
        Transition next = OperationExceptionRules.transition(row.getStatus(), expectedVersion, action);
        int updated = exceptions.updateStatus(tenant, projectId, eventId, row.getStatus(), expectedVersion,
                next.toStatus(), next.version(), next.activeMarker(), Long.toString(actor));
        if (updated != 1) throw exception(OperationExceptionRules.STATE_CONFLICT);

        LocalDateTime actedAt = exceptions.databaseTime();
        if (actedAt == null) throw new IllegalStateException("Missing database UTC time");
        OperationExceptionLogDO log = new OperationExceptionLogDO();
        log.setTenantId(tenant);
        log.setProjectId(projectId);
        log.setExceptionId(eventId);
        log.setRequestId(requestId);
        log.setRequestSha256(requestSha);
        log.setActionType(action.name());
        log.setFromStatus(row.getStatus());
        log.setToStatus(next.toStatus());
        log.setResultVersion(next.version());
        log.setActorUserId(actor);
        log.setActedAt(actedAt);
        log.setReason(reason);
        log.setCreator(Long.toString(actor));
        log.setUpdater(Long.toString(actor));
        log.setDeleted(false);
        if (logs.insert(log) != 1) throw new IllegalStateException("Exception log insertion failed");
        return new Result(Long.toString(eventId), next.toStatus(), next.version());
    }

    private Map<String, Long> activeEventIds(long tenant, long projectId, String sourceType, List<Candidate> candidates) {
        LinkedHashSet<Long> sourceIds = new LinkedHashSet<>();
        for (Candidate candidate : candidates) {
            if (candidate != null && candidate.key() != null) sourceIds.add(candidate.key().sourceId());
        }
        if (sourceIds.isEmpty()) return Map.of();
        Map<String, Long> result = new HashMap<>();
        for (ActiveKey row : exceptions.activeForCandidates(tenant, projectId, sourceType,
                new ArrayList<>(sourceIds))) {
            if (row.sourceId() == null || row.exceptionType() == null) {
                throw new IllegalStateException("Invalid active exception row");
            }
            if (result.put(candidateKey(row.sourceId(), row.exceptionType()), row.id()) != null) {
                throw new IllegalStateException("Duplicate active exception event");
            }
        }
        return result;
    }

    private void ensureRequest(OperationExceptionLogDO prior, long actor, String action, String digest) {
        if (prior.getActorUserId() == null || prior.getActorUserId() != actor
                || !Objects.equals(prior.getActionType(), action)
                || !Objects.equals(prior.getRequestSha256(), digest)) {
            throw exception(OperationExceptionRules.REQUEST_CONFLICT);
        }
    }

    private static String candidateKey(long sourceId, String exceptionType) {
        return sourceId + "|" + exceptionType;
    }

    private long actor() {
        Long actor = SecurityFrameworkUtils.getLoginUserId();
        if (actor == null || actor <= 0) throw exception(FORBIDDEN);
        return actor;
    }

    private void clearSessionCache() {
        if (!(TransactionSynchronizationManager.getResource(sessions.getSqlSessionFactory())
                instanceof SqlSessionHolder holder)) {
            throw new IllegalStateException("Expected transaction-bound MyBatis session");
        }
        holder.getSqlSession().clearCache();
    }

    private static SourceType sourceEnum(String sourceType) {
        return switch (sourceType) {
            case "WEIGHING" -> SourceType.WEIGHING;
            case "TASK" -> SourceType.TASK;
            case "TASK_POINT" -> SourceType.TASK_POINT;
            case "DELIVERY" -> SourceType.DELIVERY;
            default -> throw invalidParamException("无效来源类型");
        };
    }

    private EventRow eventRow(OperationExceptionDO row) {
        if (row == null || row.getId() == null || row.getProjectId() == null || row.getSourceType() == null
                || row.getExceptionType() == null || row.getObservedAt() == null || row.getCreatedByUserId() == null) {
            throw new IllegalStateException("Invalid exception event row");
        }
        return new EventRow(Long.toString(row.getId()), Long.toString(row.getProjectId()), row.getSourceType(),
                row.getSourceId() == null ? null : Long.toString(row.getSourceId()), row.getExceptionType(),
                row.getSourceVersion(), utcIso(row.getObservedAt()), row.getTitle(), row.getDescription(),
                required(row.getSeverity(), "severity"), required(row.getStatus(), "status"),
                required(row.getVersion(), "version"), Long.toString(row.getCreatedByUserId()));
    }

    private EventDetail detail(OperationExceptionDO row) {
        EventRow base = eventRow(row);
        return new EventDetail(base.id(), base.projectId(), base.sourceType(), base.sourceId(),
                base.exceptionType(), base.sourceVersion(), base.observedAt(), base.title(), base.description(),
                base.severity(), base.status(), base.version(), base.createdByUserId(),
                row.getSourceSha256(), parseSnapshot(row.getSourceSnapshot()));
    }

    private LogRow logRow(OperationExceptionLogDO row) {
        if (row == null || row.getId() == null || row.getProjectId() == null || row.getExceptionId() == null
                || row.getActorUserId() == null || row.getActedAt() == null) {
            throw new IllegalStateException("Invalid exception log row");
        }
        return new LogRow(Long.toString(row.getId()), Long.toString(row.getProjectId()),
                Long.toString(row.getExceptionId()), row.getRequestId(), row.getActionType(),
                row.getFromStatus(), required(row.getToStatus(), "toStatus"),
                required(row.getResultVersion(), "resultVersion"), Long.toString(row.getActorUserId()),
                utcIso(row.getActedAt()), row.getReason());
    }

    private Map<String, Object> parseSnapshot(String value) {
        if (value == null) return null;
        try {
            return json.readValue(value, SNAPSHOT_TYPE);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Invalid exception source snapshot", error);
        }
    }

    private static int required(Integer value, String field) {
        if (value == null) throw new IllegalStateException("Missing " + field);
        return value;
    }

    private static String utcIso(LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS).toString();
    }
}
