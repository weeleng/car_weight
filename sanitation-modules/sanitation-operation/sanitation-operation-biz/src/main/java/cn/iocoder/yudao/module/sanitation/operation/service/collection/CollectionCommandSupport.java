package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.collection.CollectionTaskLogDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionTaskLogMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionTaskMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.RequiredArgsConstructor;
import org.mybatis.spring.SqlSessionHolder;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.function.Supplier;

import static cn.iocoder.yudao.module.sanitation.operation.service.collection.CollectionRules.check;

@Service
@RequiredArgsConstructor
public class CollectionCommandSupport {
    private final ProjectAccessApi access;
    private final CollectionTaskLogMapper logs;
    private final CollectionTaskMapper clock;
    private final SqlSessionTemplate sessions;
    private final ObjectMapper json;

    public record Result(String id, int version, String relatedId, Integer relatedVersion) {
        static Result of(long id, int version) {
            return new Result(Long.toString(id), version, null, null);
        }
    }

    record Change(Result result, Object before, Object after) {}

    Result command(long project, String request, int target, String action, String reason,
                   boolean administrator, Object payload, Supplier<Change> operation) {
        long tenant = access.requireTenant();
        var user = SecurityFrameworkUtils.getLoginUserId();
        check(user != null);
        access.lockProject(project);
        var resource = TransactionSynchronizationManager.getResource(sessions.getSqlSessionFactory());
        if (!(resource instanceof SqlSessionHolder holder)) {
            throw new IllegalStateException("Expected transaction-bound MyBatis session");
        }
        holder.getSqlSession().clearCache();
        access.requireProject(project);
        if (administrator) {
            access.requireAdministrator(project);
        }
        String digest = hash(encode(Arrays.asList(action, project, target, user, payload)));
        var existing = logs.selectOne(Wrappers.<CollectionTaskLogDO>lambdaQuery()
                .eq(CollectionTaskLogDO::getTenantId, tenant).eq(CollectionTaskLogDO::getProjectId, project)
                .eq(CollectionTaskLogDO::getRequestId, request));
        if (existing != null) {
            check(existing.getActorUserId().equals(user) && existing.getRequestSha256().equals(digest));
            return json.convertValue(parse(existing.getAfterData()).get("result"), Result.class);
        }
        var change = operation.get();
        var row = new CollectionTaskLogDO();
        row.setTenantId(tenant);
        row.setProjectId(project);
        row.setTargetType(target);
        row.setTargetId(Long.valueOf(change.result().id()));
        row.setRequestId(request);
        row.setRequestSha256(digest);
        row.setActionCode(action);
        row.setActorUserId(user);
        row.setActedAt(clock.databaseTime());
        row.setReason(reason);
        if (change.before() != null) {
            row.setBeforeData(bounded(change.before()));
        }
        row.setAfterData(bounded(java.util.Map.of("result", change.result(), "changes", change.after())));
        logs.insert(row);
        return change.result();
    }

    private String bounded(Object value) {
        var jsonValue = encode(value);
        check(jsonValue.getBytes(StandardCharsets.UTF_8).length <= 60_000);
        return jsonValue;
    }

    private String encode(Object value) {
        try {
            return json.writer().with(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).writeValueAsString(value);
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new IllegalStateException("Cannot serialize collection action", ex);
        }
    }

    private com.fasterxml.jackson.databind.JsonNode parse(String value) {
        try {
            return json.readTree(value);
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new IllegalStateException("Cannot read collection action result", ex);
        }
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
