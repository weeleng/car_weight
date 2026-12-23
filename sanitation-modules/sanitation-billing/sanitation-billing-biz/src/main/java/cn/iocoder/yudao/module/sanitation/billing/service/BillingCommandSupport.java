package cn.iocoder.yudao.module.sanitation.billing.service;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.BillingCommandDO;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.BillingCommandMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.*;
import lombok.RequiredArgsConstructor;
import org.mybatis.spring.SqlSessionHolder;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.function.Function;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class BillingCommandSupport {
    private final ProjectAccessApi access;
    private final SqlSessionTemplate sessions;
    private final BillingCommandMapper logs;
    private final ObjectMapper json;

    public record Command(String projectId, String id, Integer expectedVersion, String expectedDigest,
                          String requestId, String reason) {}
    public record Result(String id, int version, String digest) {}
    record Scope(long tenant, long project, long actor) {}
    record Change(Result result, Object before, Object after) {}

    Result execute(Command input, String action, Object payload, Function<Scope, Change> write) {
        require(input != null && text(input.reason(), 512) && input.requestId() != null
                && input.requestId().matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}"));
        long project = id(input.projectId());
        long tenant = access.requireTenant();
        Long actor = SecurityFrameworkUtils.getLoginUserId();
        if (actor == null) throw exception(FORBIDDEN);
        access.requireAdministrator(project);
        access.lockProject(project);
        if (!(TransactionSynchronizationManager.getResource(sessions.getSqlSessionFactory()) instanceof SqlSessionHolder holder))
            throw new IllegalStateException("Billing requires the project-lock transaction");
        holder.getSqlSession().clearCache();
        access.requireProject(project);
        access.requireAdministrator(project);
        var digest = hash(encode(Arrays.asList(Long.toString(tenant), Long.toString(project), Long.toString(actor),
                action, input, payload), 8 * 1024 * 1024));
        var prior = logs.selectOne(Wrappers.<BillingCommandDO>lambdaQuery()
                .eq(BillingCommandDO::getTenantId, tenant).eq(BillingCommandDO::getProjectId, project)
                .eq(BillingCommandDO::getRequestId, input.requestId()));
        if (prior != null) {
            require(prior.getActorUserId().equals(actor) && prior.getRequestSha256().equals(digest));
            return json.convertValue(decode(prior.getResultJson()).get("result"), Result.class);
        }
        var change = write.apply(new Scope(tenant, project, actor));
        var entry = new BillingCommandDO();
        entry.setTenantId(tenant);
        entry.setProjectId(project);
        entry.setActorUserId(actor);
        entry.setRequestId(input.requestId());
        entry.setRequestSha256(digest);
        entry.setAction(action);
        entry.setTargetId(id(change.result().id()));
        entry.setReason(input.reason());
        entry.setActedAt(logs.databaseTime());
        var snapshot = new TreeMap<String, Object>();
        snapshot.put("result", change.result());
        snapshot.put("before", change.before());
        snapshot.put("after", change.after());
        entry.setResultJson(encode(snapshot, 65535));
        logs.insert(entry);
        return change.result();
    }

    JsonNode decode(String value) {
        try {
            return json.readTree(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Invalid stored billing snapshot", ex);
        }
    }

    String encode(Object value, int limit) {
        try {
            String encoded = json.writer().with(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).writeValueAsString(value);
            require(encoded.getBytes(StandardCharsets.UTF_8).length <= limit);
            return encoded;
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot write billing snapshot", ex);
        }
    }

    static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static boolean text(String s, int limit) {
        return s != null && !s.isBlank() && s.length() <= limit && s.chars().noneMatch(Character::isISOControl);
    }

    public static long id(String input) {
        require(input != null && input.matches("[1-9][0-9]{0,18}"));
        try {
            return Long.parseLong(input);
        } catch (NumberFormatException ex) {
            throw exception(BAD_REQUEST);
        }
    }

    static void require(boolean condition) {
        if (!condition) throw exception(BAD_REQUEST);
    }
}
