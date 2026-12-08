# CP-01 HTTP 接入架构候选

状态 **CANDIDATE / PENDING**。依据 [CP-000 调查](system-inventory.md)、[正式约束](constraint-matrix.md)及固定基线的 IotHttpProtocol、IotHttpAuthHandler 和 IotHttpUpstreamHandler。

| 责任 | A：独立 Gateway | B：单体内独立适配器 |
| --- | --- | --- |
| HTTPS 入口、限流、请求校验 | 独立边缘进程，可隔离连接、资源和故障 | 独立 HTTP 适配器，共用进程，需隔离线程、队列、限流和路由 |
| 终端认证与授权 | 统一接入认证，授权上下文经获批服务契约传给 INGEST | 适配器可复用通用认证组件，终端凭据与用户/设备凭据分域 |
| 权威提交、事件去重、Outbox | INGEST 自有本地事务，经公开 API 调用或可靠内部交接，无 Gateway 直连业务表 | 仍由 INGEST 拥有，适配器仅调用公开契约 |
| 查询与结果 | Gateway 转发经授权的权威结果，或受理后提供查询 | 适配器代理权威查询，避免 HTTP 层自行推断成功 |
| 部署与风险 | 多一跳、独立部署与观测；依 C-01 有较好故障域隔离；受影响 RabbitMQ/SQLite 形态仍受 BLOCK-001 | 部署链路较短，入口负载与业务相互影响；需审查是否改变 C-01 独立 Gateway 或 C-06 职责 |
| 两者共同 | BLOCK-003 仍要求真实 INGEST、T1、Outbox/Inbox 和故障实证 | 同左 |

优先研究 A，保留 B。现有处理器可供复核 Vert.x 路由、反序列化、worker 执行与错误映射的做法。现设备认证围绕产品/设备主体，不能替代终端接入凭据及服务端租户授权。IotHttpUpstreamHandler 的 JSON 路径在 sendDeviceMessage 完成后返回 messageId，透传另有 worker 和截止行为；该值只关联现有传输流程，与权威 T1 的证明独立。

同步候选时序：终端 → 入口验证和授权 → INGEST 原件与 Outbox 本地事务 → 返回权威结果 → 入口传给终端。异步候选：终端 → 入口验证 → 可靠受理（仅承诺已验证的保管级别）→ 返回 202 → INGEST 后续提交 → 终端按原身份查权威结果。入口超时或断链时保留结果未知。两种模式及是否采用可靠接入组件均待审批。只要保留原职责可走详细设计审批；修改已生效的 C-01/C-04/C-05/C-06 时须先独立 ACR。
