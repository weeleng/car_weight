package cn.iocoder.yudao.module.system.api.tenant;

/**
 * 当前可信租户的事务行锁契约。
 */
public interface TenantRowLockApi {

    /**
     * 在当前已存在的写事务中锁定真实登录用户所属的租户行。
     */
    void lockCurrentTenant();
}
