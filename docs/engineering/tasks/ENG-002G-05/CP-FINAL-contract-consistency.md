# 跨阶段契约一致性审查

| 对象 | 一致项、差异及待验 |
|---|---|
| HTTP 请求与版本 | CP-01 为 POST /terminal-ingest/v1/events、POST /terminal-ingest/v1/event-batches、GET /terminal-ingest/v1/event-status；必需 schemaVersion、requestId、terminalId、terminalType、sentAt、events。路径 v1 与 JSON 1.0/1.1 分离；1.1 可附 softwareVersion，未知字段拒绝；候选请求 262144 B、批量 1～50、原件 8192 B。CP-02 补认证、CP-03/04 补关联和状态。CP-05 只 POST /，请求有 identity/requestId/original/query，而非该信封，查询也非 GET；正式路由与双版本、大小及批次数未覆盖。 |
| 响应、批次及重试 | CP-01 每事件都有结果，requestId 仅关联；CP-02 候选整批授权预检拒绝，CP-03 增条目关联，CP-04 候选逐事件 T1 与部分提交。实现前需固定批请求级与事件级错误、缺项、重排和重试测试。HTTP 200/202 不等于业务已提交，错误状态与业务码需单独映射。未知结果按原身份走权威读。 |
| 稳定源身份 | issuer 发行域、deviceUid 源设备，均 ASCII 1～64 字节区分大小写，禁止剪裁或大小写折叠；四字段逐列比较，禁止歧义分隔拼接。epoch 和 eventSeq 为 U64 规范十进制字符串，拒绝前导零及溢出，业务边界检查补足 JSON Schema。数据库候选为 VARBINARY + BIGINT UNSIGNED，租户不进全局唯一键。设备替换/历史转移核对可信归属，不以租户、requestId、terminalId、vehicleId、重量、时间或 UUID 取代身份。 |
| 表示与发行 | HTTP 表示可容纳 0～18446744073709551615，MySQL 隔离证据支持精确存储，CP-05 也经 HTTP 验得最大值。历史 DEC-002 候选非零 Epoch、Seq 两端保留；平台接纳依外部有效发行轮廓及历史授权。禁止自动重编号、截断、哈希替代。 |
| 原件与摘要 | SHA-256 重算 Base64 解码后的原字节，业务投影和终端附录分离。同身份同原件重试，同身份异原件冲突而禁止覆盖，不同身份同原件独立。同摘要仍可对照原字节，摘要不证明真实来源。CP-05 验证原件未覆盖；审计可恢复性、冲突证据耐久与归档防重继续待验。 |
| 认证及授权 | CP-02 短期 Bearer、凭证签发/轮换/撤销、受众、时效与防重放仍候选。CP-05 对实验体作 HMAC，拒绝伪造头；MySQL 同库合成授权版本可锁定。真实服务身份、INGEST 复核、可信租户/项目、车辆设备时态绑定、混合批拒绝、查询授权及跨服务撤销均缺。 |
| 两个事务及投递 | INGEST 同一 T1 登记+原件+Outbox，BUSINESS 同一 T2 Inbox+业务副作用+必要业务 Outbox；正式分资源，账号权限和事务管理器待验。Relay 保持逻辑 ID，租约版本隔离过期发布者，确认与 mandatory return 同核查。Broker 确认只证明发布边界；ACK 在 T2 后，至少一次须配下游幂等。多 Relay、MySQL Inbox、死信、重放及归档需真实组合证据。 |
| UNKNOWN、回执及释放 | HTTP 收到、终端队列接纳、Gateway 接纳、INGEST 处理中、T1、查证、发布、T2、签发、设备持久收讫及释放相关但独立。候选使用 ACCEPTED/PENDING 或内部 PROCESSING、UNKNOWN、COMMITTED、DUPLICATE_COMMITTED、CONFLICT，拒绝映射 REJECTED 或 HTTP 错误。未确认响应不能含权威提交成功字段；查零行并不普遍证明此前事务未提交。成功签发绑定真实可查事务和隔离签发者，有效签名本身不足。终端和业务 ACK 都不能代替设备持久收讫。 |

[CP-01 契约](contracts/cp-01/README.md) · [CP-02 认证](contracts/cp-02/README.md) · [CP-03 身份](contracts/cp-03/README.md) · [CP-04 事务](contracts/cp-04/README.md) · [CP-05 分层实证](CP-05-validation-report.md)
