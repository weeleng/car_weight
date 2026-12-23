package cn.iocoder.yudao.module.sanitation.operation.service.delivery;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryLogDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryLogMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.TransportBatchMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.*;
import lombok.RequiredArgsConstructor;
import org.mybatis.spring.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.function.Supplier;

import static cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryRules.check;

@Service
@RequiredArgsConstructor
public class DeliveryCommandSupport {
    private final ProjectAccessApi access;
    private final DeliveryLogMapper logs;
    private final TransportBatchMapper clock;
    private final SqlSessionTemplate sessions;
    private final ObjectMapper json;

    public record Result(String id, int version, String batchId, Integer batchVersion, String revisionId,
                         String attachmentId) {
        static Result batch(long id, int version) {
            return new Result(Long.toString(id),version,null,null,null,null);
        }
    }

    record Change(Result result, Object before, Object after) {}

    Result execute(DeliveryVO.Command input, int target, String action, boolean admin, Object payload,
                   Supplier<Change> mutation) {
        long project = input.projectId();
        long tenant = access.requireTenant();
        var user = SecurityFrameworkUtils.getLoginUserId();
        check(user != null);
        access.lockProject(project);
        if (!(TransactionSynchronizationManager.getResource(sessions.getSqlSessionFactory()) instanceof SqlSessionHolder holder))
            throw new IllegalStateException("Expected transaction-bound MyBatis session");
        holder.getSqlSession().clearCache();
        access.requireProject(project);
        if (admin) access.requireAdministrator(project);
        String digest = hash(encode(List.of(action,project,target,user,input,payload)).getBytes(StandardCharsets.UTF_8));
        var prior = logs.selectOne(Wrappers.<DeliveryLogDO>lambdaQuery()
                .eq(DeliveryLogDO::getTenantId,tenant).eq(DeliveryLogDO::getProjectId,project)
                .eq(DeliveryLogDO::getRequestId,input.requestId()));
        if (prior != null) {
            check(prior.getActorUserId().equals(user) && prior.getRequestSha256().equals(digest));
            return json.convertValue(decode(prior.getAfterData()).get("result"),Result.class);
        }
        var change = mutation.get();
        if (change.after() == null) return change.result();
        var log = new DeliveryLogDO();
        log.setTenantId(tenant); log.setProjectId(project); log.setTargetType(target);
        log.setTargetId(Long.valueOf(change.result().id())); log.setActionCode(action);
        log.setRequestId(input.requestId()); log.setRequestSha256(digest); log.setActorUserId(user);
        log.setActedAt(clock.databaseTime()); log.setReason(input.reason());
        if (change.before() != null) log.setBeforeData(bounded(change.before()));
        log.setAfterData(bounded(Map.of("result",change.result(),"changes",change.after())));
        logs.insert(log);
        return change.result();
    }

    String bounded(Object value) {
        String encoded=encode(value);
        check(encoded.getBytes(StandardCharsets.UTF_8).length<=1_048_576);
        return encoded;
    }

    String encode(Object value) {
        try {
            return json.writer().with(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).writeValueAsString(value);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Cannot encode delivery data",e);
        }
    }

    com.fasterxml.jackson.databind.JsonNode decode(String value) {
        try {
            return json.readTree(value);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Cannot decode delivery data",e);
        }
    }

    static String hash(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
