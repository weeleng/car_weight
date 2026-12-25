package cn.iocoder.yudao.module.sanitation.billing.service.settlement;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.billing.dal.dataobject.settlement.CustomerGrantDO;
import cn.iocoder.yudao.module.sanitation.billing.dal.mysql.settlement.CustomerGrantMapper;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.sanitation.billing.service.settlement.BillingSettlementRules.GRANT_CONFLICT;
import static cn.iocoder.yudao.module.sanitation.billing.service.settlement.BillingSettlementRules.REQUEST_CONFLICT;
import static cn.iocoder.yudao.module.sanitation.billing.service.settlement.BillingSettlementRules.TARGET_CONFLICT;

@Service
@RequiredArgsConstructor
public class CustomerGrantService {
    private final BillingSettlementPermissions permissions;
    private final ProjectAccessApi access;
    private final CustomerGrantMapper grants;
    private final AdminUserApi users;
    private final BillingSettlementCommandSupport commands;

    public record GrantResult(String grantId, String version, String validFrom, String validTo) {}
    public record GrantRow(String id, String projectId, String producerId, String producerName,
                           String userId, String version, String validFrom, String validTo,
                           String grantActorUserId, String grantReason,
                           String revokeActorUserId, String revokeReason) {}
    public record GrantPage(List<GrantRow> list, long total) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public GrantPage history(String projectText, String producerText, String userText,
                             Integer pageNo, Integer pageSize) {
        long project = BillingSettlementRules.id(projectText, "项目编号");
        long producer = BillingSettlementRules.id(producerText, "责任主体编号");
        Long user = userText == null || userText.isBlank() ? null
                : BillingSettlementRules.id(userText, "用户编号");
        BillingSettlementRules.Paging paging = BillingSettlementRules.paging(pageNo, pageSize);
        long tenant = permissions.requireGrantRead(project);
        String producerName = grants.producerName(tenant, project, producer);
        if (producerName == null) throw exception(GlobalErrorCodeConstants.NOT_FOUND);
        var query = Wrappers.<CustomerGrantDO>lambdaQuery()
                .eq(CustomerGrantDO::getTenantId, tenant).eq(CustomerGrantDO::getProjectId, project)
                .eq(CustomerGrantDO::getProducerId, producer)
                .eq(user != null, CustomerGrantDO::getUserId, user)
                .orderByDesc(CustomerGrantDO::getId);
        var result = grants.selectPage(new Page<>(paging.pageNo(), paging.pageSize()), query);
        return new GrantPage(result.getRecords().stream().map(row -> new GrantRow(
                row.getId().toString(), row.getProjectId().toString(), row.getProducerId().toString(), producerName,
                row.getUserId().toString(), row.getVersion().toString(), commands.time(row.getValidFrom()),
                commands.time(row.getValidTo()), row.getGrantActorUserId().toString(), row.getGrantReason(),
                row.getRevokeActorUserId() == null ? null : row.getRevokeActorUserId().toString(),
                row.getRevokeReason())).toList(), result.getTotal());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public GrantResult grant(String projectText, String producerText, String userText,
                             String expectedText, String requestIdText, String reasonText) {
        long project = BillingSettlementRules.id(projectText, "项目编号");
        long producer = BillingSettlementRules.id(producerText, "责任主体编号");
        long user = BillingSettlementRules.id(userText, "用户编号");
        long expected = BillingSettlementRules.version(expectedText, "预期版本");
        String requestId = BillingSettlementRules.requestId(requestIdText);
        String reason = BillingSettlementRules.reason(reasonText);

        long tenant = permissions.requireGrantWrite(project);
        long actor = permissions.actor();
        access.lockProject(project);
        commands.requireLockTransaction();
        tenant = permissions.requireGrantWrite(project);
        long lockedActor = permissions.actor();
        if (actor != lockedActor) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        if (grants.producer(tenant, project, producer) != 1L) throw exception(GlobalErrorCodeConstants.NOT_FOUND);

        String digest = grantDigest(tenant, project, actor, "GRANT", producer, user, expected, reason, requestId);
        CustomerGrantDO prior = grants.selectByGrantRequest(tenant, project, requestId);
        if (prior != null) {
            if (!prior.getGrantActorUserId().equals(actor) || !prior.getGrantRequestSha256().equals(digest)) {
                throw exception(REQUEST_CONFLICT);
            }
            if (!prior.getProducerId().equals(producer) || !prior.getUserId().equals(user)) {
                throw exception(REQUEST_CONFLICT);
            }
            return grantResult(prior, null);
        }

        if (grants.enabledTenantUser(tenant, user) != 1L) throw exception(GlobalErrorCodeConstants.NOT_FOUND);
        users.validateUser(user);
        LocalDateTime now = commands.nowUtc();
        CustomerGrantDO latest = grants.selectLatestForUpdate(tenant, project, producer, user);
        if (latest != null && latest.getValidTo() == null) throw exception(TARGET_CONFLICT);
        long current = latest == null ? 0L : latest.getVersion();
        if (expected != current) throw exception(GRANT_CONFLICT);
        if (latest != null && !now.isAfter(latest.getValidTo())) throw exception(GRANT_CONFLICT);
        if (current == Long.MAX_VALUE) throw exception(GRANT_CONFLICT);

        CustomerGrantDO row = new CustomerGrantDO();
        row.setTenantId(tenant);
        row.setProjectId(project);
        row.setProducerId(producer);
        row.setUserId(user);
        row.setVersion(current + 1L);
        row.setValidFrom(now);
        row.setGrantActorUserId(actor);
        row.setGrantRequestId(requestId);
        row.setGrantRequestSha256(digest);
        row.setGrantReason(reason);
        row.setCreator(Long.toString(actor));
        row.setUpdater(Long.toString(actor));
        grants.insert(row);
        return grantResult(row, null);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public GrantResult revoke(String projectText, String producerText, String userText,
                              String expectedText, String requestIdText, String reasonText) {
        long project = BillingSettlementRules.id(projectText, "项目编号");
        long producer = BillingSettlementRules.id(producerText, "责任主体编号");
        long user = BillingSettlementRules.id(userText, "用户编号");
        long expected = BillingSettlementRules.version(expectedText, "预期版本");
        String requestId = BillingSettlementRules.requestId(requestIdText);
        String reason = BillingSettlementRules.reason(reasonText);

        long tenant = permissions.requireGrantWrite(project);
        long actor = permissions.actor();
        access.lockProject(project);
        commands.requireLockTransaction();
        tenant = permissions.requireGrantWrite(project);
        long lockedActor = permissions.actor();
        if (actor != lockedActor) throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        if (grants.producer(tenant, project, producer) != 1L) throw exception(GlobalErrorCodeConstants.NOT_FOUND);

        String digest = grantDigest(tenant, project, actor, "REVOKE", producer, user, expected, reason, requestId);
        CustomerGrantDO prior = grants.selectByRevokeRequest(tenant, project, requestId);
        if (prior != null) {
            if (!prior.getRevokeActorUserId().equals(actor) || !prior.getRevokeRequestSha256().equals(digest)) {
                throw exception(REQUEST_CONFLICT);
            }
            if (!prior.getProducerId().equals(producer) || !prior.getUserId().equals(user)) {
                throw exception(REQUEST_CONFLICT);
            }
            return grantResult(prior, prior.getValidTo());
        }

        CustomerGrantDO active = grants.selectActiveForUpdate(tenant, project, producer, user);
        if (active == null) {
            CustomerGrantDO latest = grants.selectLatestForUpdate(tenant, project, producer, user);
            if (latest == null) throw exception(GlobalErrorCodeConstants.NOT_FOUND);
            throw exception(GRANT_CONFLICT);
        }
        if (!active.getVersion().equals(expected)) throw exception(GRANT_CONFLICT);
        LocalDateTime now = commands.nowUtc();
        if (!now.isAfter(active.getValidFrom())) throw exception(GRANT_CONFLICT);
        int updated = grants.update(null, Wrappers.<CustomerGrantDO>lambdaUpdate()
                .eq(CustomerGrantDO::getTenantId, tenant).eq(CustomerGrantDO::getProjectId, project)
                .eq(CustomerGrantDO::getProducerId, producer).eq(CustomerGrantDO::getUserId, user)
                .eq(CustomerGrantDO::getId, active.getId()).eq(CustomerGrantDO::getVersion, expected)
                .isNull(CustomerGrantDO::getValidTo)
                .set(CustomerGrantDO::getValidTo, now)
                .set(CustomerGrantDO::getRevokeActorUserId, actor)
                .set(CustomerGrantDO::getRevokeRequestId, requestId)
                .set(CustomerGrantDO::getRevokeRequestSha256, digest)
                .set(CustomerGrantDO::getRevokeReason, reason)
                .set(CustomerGrantDO::getUpdater, Long.toString(actor)));
        if (updated != 1) throw exception(GRANT_CONFLICT);
        return grantResult(active, now);
    }

    private String grantDigest(long tenant, long project, long actor, String action, long producer,
                               long user, long expected, String reason, String requestId) {
        return commands.digest(Long.toString(tenant), Long.toString(project), Long.toString(actor),
                action, Long.toString(producer), Long.toString(user), Long.toString(expected),
                reason, requestId);
    }

    private GrantResult grantResult(CustomerGrantDO row, LocalDateTime validTo) {
        return new GrantResult(row.getId().toString(), row.getVersion().toString(),
                commands.time(row.getValidFrom()), commands.time(validTo));
    }
}
