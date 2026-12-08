# CP-04 候选机器契约

[事务状态](transaction-state.schema.json) · [权威结果](commit-result.schema.json) · [Outbox](outbox-event.schema.json) · [批次条目](batch-result.schema.json) · [合成向量](vectors.json)

| 字段 | 含义、来源及格式 |
|---|---|
| identity | 供应商四元组，复用 CP-03 并执行 U64 语义验证 |
| originalSha256 | INGEST 重算 64 位小写十六进制摘要 |
| requestId / index | 请求关联及当次批索引 0～49；结构不证明每条一一对应 |
| status | 内部状态，提交及重复提交才允许权威字段 |
| recordId / committedAt | 权威记录 ID，服务器时间 RFC 3339；处理中/未知不得带两字段 |
| logicalEventId、kind、version、payload、createdAt | INGEST 于 T1 形成，逻辑 ID 重投保持；内部消息 |

CP-01 外部响应仍为原有封装，PROCESSING 映射 PENDING，UNKNOWN 原样或 RESULT_UNKNOWN；REJECTED/UNAVAILABLE 按 HTTP 安全错误映射。CP-02 授权仅作为可信上下文输入。CP-03 批索引和完整身份兼容，候选字段变化须新版本审批，现有 OpenAPI 不改写。状态转换、归档及提交证据见[设计](../../CP-04-design.md)。
