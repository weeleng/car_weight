# CP-01 候选 HTTP 响应及权威状态

| HTTP（候选） | 业务结果或错误 | 接收端处理原则 |
| --- | --- | --- |
| 200 | COMMITTED、DUPLICATE_COMMITTED 或查询/批次结果 | 检查逐项 code；成功类需绑定权威 recordId/committedAt，重复复用原 T1 结果。查询可返回已受理或待处理。 |
| 202 | ACCEPTED、PENDING | 有限接收/保管承诺，当前无权威提交保证，查原 ID。 |
| 400 / 413 / 415 / 422 | INVALID_REQUEST / PAYLOAD_TOO_LARGE / UNSUPPORTED_MEDIA_TYPE / INVALID_EVENT 或 UNSUPPORTED_VERSION | 修复请求，保留源原件，避免原样盲重试。 |
| 401 / 403 | UNAUTHENTICATED / FORBIDDEN | 重新核验凭据或授权；禁止跨租户重试。 |
| 404 | NOT_FOUND | 无可披露状态，按权限及未知提交策略查证。 |
| 409（单条）、200 内逐项（批量） | CONFLICT | 保全既有原件与冲突依据，隔离并人工对账；同批重复身份候选在执行前拒绝。 |
| 429 / 503 | RATE_LIMITED / TEMPORARILY_UNAVAILABLE 或 RESULT_UNKNOWN | 有界退避，用同一身份/原件重试，未知结果先查询。 |
| 连接超时或断开 | UNKNOWN 候选客户端状态 | 可能已提交，保持待确认。 |

外层状态、事件结果和下游业务处理进度分列。即使收到 2xx，也须看逐条状态及经认证的真实提交证据。Gateway 消息 ID、接收、暂存或 Broker 入队均不能证明 T1；权威成功依原件及 Outbox 的真实同事务提交。终端取得权威状态与设备验证、持久收讫和释放独立。当前接口候选没有设备释放授权。错误不披露敏感记录、密钥或原件。[入口时序](CP-01-http-entry-architecture.md)
