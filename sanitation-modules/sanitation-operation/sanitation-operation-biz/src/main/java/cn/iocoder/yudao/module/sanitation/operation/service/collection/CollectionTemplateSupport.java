package cn.iocoder.yudao.module.sanitation.operation.service.collection;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.collection.CollectionTaskMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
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
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HexFormat;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class CollectionTemplateSupport {
    private final ProjectAccessApi access;
    private final SqlSessionTemplate sessions;
    private final ObjectMapper json;
    private final CollectionTaskMapper clock;

    public record Context(long tenant, long project, long actor) {}

    public Context lockProject(long project, long expectedActor, Runnable reauthorize) {
        access.lockProject(project);
        var resource = TransactionSynchronizationManager.getResource(sessions.getSqlSessionFactory());
        if (!(resource instanceof SqlSessionHolder holder)) {
            throw new IllegalStateException("Expected transaction-bound MyBatis session");
        }
        holder.getSqlSession().clearCache();
        access.requireProject(project);
        access.requireAdministrator(project);
        Long currentActor = SecurityFrameworkUtils.getLoginUserId();
        if (currentActor == null || currentActor != expectedActor) {
            throw exception(FORBIDDEN);
        }
        reauthorize.run();
        return new Context(access.requireTenant(), project, currentActor);
    }

    public LocalDateTime nowUtc() {
        return clock.databaseTime();
    }

    public String digest(long tenant, long project, long actor, String action, Object payload) {
        String encoded;
        try {
            encoded = json.writer().with(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                    .writeValueAsString(Arrays.asList(Long.toString(tenant), Long.toString(project),
                            Long.toString(actor), action, payload));
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Cannot serialize template command", error);
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(encoded.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }
}
