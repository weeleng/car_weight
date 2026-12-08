# CP-02 机器可读候选契约

[OpenAPI](openapi.yaml) · [Schema](auth.schema.json) · [错误语义](../../CP-02-auth-api-contract.md) · [候选权限](../../CP-02-authorization-matrix.md)

所有示例都是合成数据。[凭据申请](examples/token-request.json) · [响应](examples/token-response.json) · [绑定](examples/binding.json) · [过期](examples/expired.json) · [撤销](examples/revoked.json)。后两者外观相同，原因只在内部审计。

| 字段 | 所有者、用途与边界 |
|---|---|
| terminalId / credentialId / credentialProof | 平台登记终端 ID、注册凭据引用、证明；证明只写且敏感，不可进入日志 |
| accessToken / tokenType / expiresIn | 认证服务签发；令牌敏感，固定 Bearer，期限秒数（候选 1～300） |
| tenantId / projectId / vehicleRef / sourceDeviceRef | 平台授权关系派生，禁止客户端覆写 |
| audience / action | 受众 INGEST；提交、批量提交或状态查询 |
| eventIdentity / originalSha256 | 完整源身份的服务端稳定引用与原件摘要；身份字面规范留 CP-03 |
| bindingVersion / historyEvidence | 权威版本与可选历史授权引用，后者仅历史路径使用 |
| requestId / auditId | 独立请求和审计关联号 |
| serverTime / expiresAt / validFrom / validUntil | RFC 3339，服务端时间；有效区间含起点不含终点 |
| state / code | 绑定生命周期及外部通用结果，枚举见 Schema |

除 historyEvidence 外按对象 required 表执行，拒绝未知字段，Schema 不验证签发者、当前授权及事务。内部上下文不是外部 API 请求模型。
