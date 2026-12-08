# CP-02 候选认证接口

推荐 A。终端管理和一次性激活通过审批后的管理流程，其路由待审。候选 POST /terminal-auth/v1/token 在 HTTPS 下接受已安全交付的注册凭据并返回短期 Bearer，重复取新令牌仍检查当前状态。已冻结的 CP-01 证据保持，接口对接在后续候选版本记录。令牌形态及发行方式待审，样例是不可用的合成标记。

| 外部响应 | 边界 | 内部候选原因 |
|---|---|---|
| 401 UNAUTHENTICATED | 缺失、无效、过期、撤销、停用或非终端凭据 | UNAUTHENTICATED、INVALID_CREDENTIAL、CREDENTIAL_EXPIRED、CREDENTIAL_REVOKED、TERMINAL_DISABLED |
| 403 FORBIDDEN | 接入声明与当前权限不一致，统一拒绝 | TERMINAL_ID_MISMATCH、TERMINAL_TYPE_MISMATCH、DEVICE_NOT_AUTHORIZED、VEHICLE_BINDING_MISMATCH、PROJECT_NOT_AUTHORIZED、TENANT_SCOPE_VIOLATION、HISTORICAL_SCOPE_UNRESOLVED、INSUFFICIENT_SCOPE |
| 404 NOT_FOUND | 状态查询无可披露记录，未授权和无记录等形 | 查询上的授权原因仅内部审计 |
| 429 RATE_LIMITED | 限流，等待策略待正式验证 | RATE_LIMITED |
| 503 AUTH_SERVICE_UNAVAILABLE | 认证或撤销信息不可用，保持原件后退避重试 | AUTH_SERVICE_UNAVAILABLE |

外部响应只有通用 code，不披露其他租户、设备存在性、权威记录 ID、原件或凭据。不直接映射内部详细原因。认证成功的 200 只表示令牌申请成功。[机器契约](contracts/cp-02/README.md)
