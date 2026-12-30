package cn.iocoder.yudao.module.system.api.tenant;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.dal.dataobject.tenant.TenantDO;
import cn.iocoder.yudao.module.system.dal.mysql.tenant.TenantMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class TenantRowLockApiImpl implements TenantRowLockApi {

    private final TenantMapper tenants;
    private final AdminUserApi users;

    public TenantRowLockApiImpl(TenantMapper tenants, AdminUserApi users) {
        this.tenants = tenants;
        this.users = users;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY, isolation = Isolation.READ_COMMITTED,
            rollbackFor = Exception.class)
    public void lockCurrentTenant() {
        requireReadCommittedWriteTransaction();
        long tenant = requireTrustedTenant();
        TenantDO row = tenants.selectOne(Wrappers.<TenantDO>lambdaQuery()
                .eq(TenantDO::getId, tenant).last("FOR UPDATE"));
        if (row == null || !Objects.equals(CommonStatusEnum.ENABLE.getStatus(), row.getStatus())) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        }
    }

    private long requireTrustedTenant() {
        Long tenant = TenantContextHolder.getTenantId();
        LoginUser login = SecurityFrameworkUtils.getLoginUser();
        if (tenant == null || tenant <= 0 || TenantContextHolder.isIgnore() || login == null
                || login.getId() == null || !tenant.equals(login.getTenantId())
                || login.getVisitTenantId() != null && !tenant.equals(login.getVisitTenantId())) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN);
        }
        users.validateUser(login.getId());
        return tenant;
    }

    private static void requireReadCommittedWriteTransaction() {
        Integer isolation = TransactionSynchronizationManager.getCurrentTransactionIsolationLevel();
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly()
                || !Integer.valueOf(TransactionDefinition.ISOLATION_READ_COMMITTED).equals(isolation)) {
            throw new IllegalStateException("Tenant lock requires an active READ_COMMITTED write transaction");
        }
    }
}
