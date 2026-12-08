# CP-03 机器契约

[身份](identity.schema.json) · [候选结果扩展](idempotency.schema.json) · [内部冲突](conflict.schema.json) · [合成向量及溢出反例](vectors.json)

OpenAPI 补充草案保留 CP-01 三个端点及现有响应；后续可在批量结果扩展加入 batchItemRef，经版本审批后与每次请求逐项对应。当前 CP-01 关闭额外属性，不能在原 1.0/1.1 响应中直接加入。PROCESSING 是课题内部候选状态，CP-01 的平台处理中及提交状态仍各自独立；外部映射用 PENDING 或 UNKNOWN 视是否可确认。冲突 Schema 属于受控存储，不是客户端错误模型。

| 字段 | 类型、长度及所有权 | 兼容及附加校验 |
|---|---|---|
| issuer、deviceUid | ASCII 字符串 1～64，供应商身份域及源设备 | CP-01 名称、必填、格式完全沿用，区分大小写 |
| epoch、eventSeq | 1～20 位规范十进制字符串，源设备 | CP-01 结构沿用；业务校验须拒绝 U64 溢出 |
| identity、requestId | 完整对象与 1～128 字符关联；入口/终端 | CP-01 requestId 长度上限 64，处于 HTTP 边界时仍执行 64；内部候选最大 128，外部扩展须先保持原限或经版本审批 |
| batchItemRef、code | 平台形成 0～49 序号及结果枚举 | 内部候选，关联完整性需真实 CP-04 验证 |
| existingSha256、submittedSha256 | 64 位小写十六进制，平台核验 | 冲突对象内用，不能对外泄露 |
| terminalId、tenantId、projectId、receivedAt | 从可信授权与平台接收时间派生，字符串及 RFC 3339 | CP-02 沿用可信归属，上下文字段仍需签名及受众复核 |
| reason、state、auditId、evidenceRef | 存储端生成原因、状态、审计号及受控证据引用 | 内部专用、不能作为权威业务确认 |

三个模型各自 required 表给出必填；不接受 null 和未声明字段。CP-02 的 eventIdentity 字符串仍有效，CP-03 字段完整身份只作为候选扩展，后续须定义无歧义交接映射。
