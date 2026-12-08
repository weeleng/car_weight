# CP-000 软件现状及归属候选

固定调查基线 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`。以下结论来自只读源码、文件树与项目报告；部署和运行行为未测。

| 领域 | 已有实现及证据 | 新专项边界 |
| --- | --- | --- |
| IoT Gateway HTTP | `yudao-module-iot/yudao-module-iot-gateway` 的 `protocol/http/IotHttpProtocol` 通过 Vert.x 注册认证、注册、子设备注册及上行 POST；`IotHttpAuthHandler` 和 `IotHttpUpstreamHandler` 对接设备服务、上行消息及原始消息分发。已有 Direct/Gateway/SubDevice HTTP 集成测试源码。 | 上游通用设备接口；尚未证明其请求、终端授权及响应可满足本项目 T1。Gateway 独立部署，根 POM 的 IoT module 为注释。 |
| HTTP Controller 与规范 | IoT Biz 有 admin Device 等 Controller；通用 Web 栈有 CommonResult、GlobalExceptionHandler。[API 约定 ADR-008](../../../architecture/adr/ADR-008-api-conventions.md) 为 Proposed。 | 管理 API、通用响应及离线终端接入分别审查。状态码/业务码、版本、批量及响应提交语义未批准。 |
| 认证及租户 | 已有 `TokenAuthenticationFilter`、`OAuth2TokenServiceImpl`、`TenantSecurityWebFilter`、IoT `IotDeviceAuthUtils` 与独立授权实验。[ENG-002D](../../ENG-002D-authorization-validation-report.md) | 需明确独立终端主体、授权车/设备/项目、撤销、服务端租户推导及跨租户拒绝。现有主体模型不能直接证明适用。 |
| 车辆、设备与业务 | 环卫 Maven 树有 base/device/operation/event/gis/integration 等边界，基线目录为 POM 及骨架说明。IoT Biz 的设备管理源码可作为调查输入。[环卫模块](../../../../sanitation-modules/README.md) | 排查未见环卫 PAD/上位机称重上报 Controller 或完整车辆/收运新业务实现；模块骨架不作为已实现业务。 |
| DB、唯一性和 Outbox | `db/migration/{ingest,business,track}` 仅 README；[ENG-002C](../../ENG-002C-database-foundation-report.md)、[ENG-002E](../../ENG-002E-reliable-messaging-validation-report.md) 为底座及隔离验证。 | 尚未定位正式环卫事件唯一索引、原件+Outbox T1 迁移及回执实现。C-05 约束仍适用。 |
| 终端 | 固定树搜索 AndroidManifest.xml、Gradle 和 Android/PDA 项目入口未发现本项目原生客户端。设备/终端参考行为在 `script/vwcp/validation`。 | 客户端源码位置、实际部署与外部交付待确认，旧宿主模型仅作历史证据。 |
| 构建和测试 | 根 Reactor 包含 sanitation-modules；IoT 单独装配。Gateway 有 HTTP 定向测试源码，另有迁移、消息、暂存及 VWCP 隔离工程。 | 本轮仅静态核对；CI #14 跳测构建，HTTP 功能、IoT Reactor 和设备联调均 NOT_RUN。 |

## 模块归属比较

- **独立 Gateway 作为外部入口**，复用可审查的传输及接入能力，INGEST 保持权威提交、持久去重和业务分派。需单独证明凭据、限流、路由与提交结果通路；BLOCK-001 仍限制相关生产形态。
- **模块化单体的独立接入适配器作为备选**，端到平台路径可直达合规 INGEST 服务，需审查入口职责、部署隔离和是否改变 C-01/C-06。两者均应通过公开 API 或事件契约与业务模块交互。

建议 CP-01 比较两者，优先核实独立 Gateway 边界。当前无模块归属决定。
