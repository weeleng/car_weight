# CP-01 HTTP API 候选

所有路径、字段、响应码、大小及数量为 **CANDIDATE**。PAD 与车载上位机共享 HTTPS/JSON、OpenAPI 3.1 和统一事件模型。[OpenAPI](contracts/cp-01/openapi.yaml)

| 接口 | 请求及前置 | 响应与重试 |
| --- | --- | --- |
| POST /terminal-ingest/v1/events | Authorization: Bearer 候选前置；Content-Type: application/json，Accept: application/json；SingleRequest，events 正好 1 项 | 200 判定、202 受理、409 身份冲突；错误见语义矩阵。按原 ID 重试或查询。 |
| POST /terminal-ingest/v1/event-batches | 同认证和介质；BatchRequest，1～50 项，事件模型与单条相同 | 外层 200 表示有逐条结果，202 表示受理；每项分别核验，整批结构/同一批身份重复或冲突在入库前拒绝。候选不承诺批次原子性。 |
| GET /terminal-ingest/v1/event-status | Authorization，Accept: application/json，无请求体。四个源身份查询参数：issuer、deviceUid、epoch、eventSeq；相同类型及业务范围 | 200 返回可披露状态，404 无可披露记录（不证明从未提交）。只读，可有界重试。 |
| 版本及能力 | 路径 v1 与 schemaVersion 显式匹配；未知版本拒绝，无隐式降级。能力发现端点待独立审批 | 沿获准共同版本重试，原件内容保持。 |
| 终端认证与配置查询 | CP-02 依赖；此阶段不分配路由或冻结认证流程。配置权限与上报权限分别审议 | 配置不参与稳定事件身份；凭据错误及回退按后续审议。 |

POST 候选解码前 UTF-8 JSON 大小 262144 B，拒绝重复 JSON 属性，单原件解码不超过 8192 B；内容编码、超时、速率与可用配额仍待审批。敏感数据按最小披露，不回显原件和凭据；查询参数中的设备标识在访问日志中脱敏。路由版本迁移见[兼容矩阵](CP-01-version-compatibility.md)。
