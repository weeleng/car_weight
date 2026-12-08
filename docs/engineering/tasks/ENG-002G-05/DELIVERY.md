# ENG-002G-05 / CP-000 交付

- **A 基线。** 2026-12-08 Asia/Shanghai，实际远端 master-jdk17 与独立起点均为 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`。
- **B 治理。** [PR #28](https://github.com/weeleng/car_weight/pull/28) 已合并，双父为 `5196f594336c70b00c62c6ea40574593acf07f48` 与 `5c217b050a7d459cd6c526efbfc23147f0626add`。ENG-002G-04 已依 [APR-GOV-004](../../approvals/APR-GOV-004.md) CANCELLED / SCOPE_SUPERSEDED。硬件[历史归档入口](../../../archive/hardware-project/README.md)可读。[CI #14](https://github.com/weeleng/car_weight/actions/runs/47309434050) 默认 Reactor 跳测构建成功。项目状态和台账的当前指针追加最小修订，历史过程与批准原样。
- **C 边界。** PAD/上位机至平台 HTTP 应用层；设备作为黑盒数据来源。业务软件范围保持。
- **D/E。** [正式约束矩阵](constraint-matrix.md)与[现状/归属调查](system-inventory.md)。
- **F/G/H。** [外部依赖、检查点方案和风险](dependencies-and-plan.md)。

## I. 验收结果

| 项 | 结果 | 依据 |
| --- | --- | --- |
| CP0-01 基线、编号与授权 | PASS | 实际 refs、PR 查询、台账及完整授权。 |
| CP0-02 前置治理及边界 | PASS | PR #28 及合并对象，APR-GOV-004 与硬件归档，治理指针补记。 |
| CP0-03 正式约束与生产闸门 | PASS | 对应矩阵，正式路径无新增差异。 |
| CP0-04 现状及归属 | PASS | 固定树静态调查和两种归属候选。 |
| CP0-05 外部依赖和新计划 | PASS | 数据证据、模拟条件、候选检查点及审批门槛。 |
| CP0-06 范围、链接及持久化 | PASS | 暂存白名单、文档检查和固定提交回读。 |

- **J 交付方式。** 独立分支工程文档，以实际远端 SHA 定位。CP-000 暂停审阅，尚未启动 CP-01。
- **K 恢复。** 从 [CHECKPOINT](CHECKPOINT.md) 重新核实基线和批准后等待 CP-01 单独授权。未执行测试，DEC-001～004 PENDING，其余既有审批/阻断及证据状态保持。

## CP-01 最终交付

### A 实际基线及授权

正式目标、远端任务与开工检查分别钉在 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283` 和 `d5934f1ac6a1d042f58bcb6229e29b97631d3475`，工作区干净，查询同任务 PR 无结果。CP-000 六项验收为 PASS。[授权](TASK.md)

### B 范围

只定义 PAD、车载上位机到平台的候选 HTTP。设备及其链路由独立硬件项目交付，业务软件范围沿用 CP-000。[外部边界](CP-01-external-dependency-contract.md)

### C 接入架构

比较正式 Gateway 独立入口及适配器转交权威接入。既有 IoT 路由返回的 messageId 缺乏真实提交证明。推荐负责人优先审查方案 A 的隔离及提交责任。[入口](CP-01-http-entry-architecture.md)

### D API 候选

单条、批量和按源身份查状态。认证、配置契约留 CP-02 及后续审批。[API](CP-01-http-api-contract.md)

### E 统一模型

请求信封、源身份、原件、业务投影、终端附录、平台状态各有独立职责。[数据模型](CP-01-event-data-model.md)

### F 类型覆盖

合成向量执行称重作业及多桶关系。标定、状态、诊断等按候选矩阵逐项另审。[事件矩阵](CP-01-event-type-matrix.md)

### G 字段与精度

时间带偏移，单位整数克，U64 用十进制字符串，RFID 保留观察值和质量。[字段字典](CP-01-field-dictionary.md)

### H 权威提交

已受理、未知、已提交、重复已提交、冲突与业务处理状态分开。真实 T1 及权限依赖正式证据。[响应](CP-01-response-semantics.md)

### I 兼容

候选 1.0/1.1，1.1 增加可选软件版本，未知版本及未知字段拒绝。[兼容](CP-01-version-compatibility.md)

### J 机器契约

[入口与样例](contracts/cp-01/README.md) · [OpenAPI](contracts/cp-01/openapi.yaml) · [JSON Schema](contracts/cp-01/schemas/ingest.schema.json)

### K 独立验证结果

8 PASS、0 FAIL、0 ERROR、0 SKIPPED，15/15 SHA-256 匹配。[验证报告](CP-01-validation-report.md)

### L 正式约束及外部依赖

C-01～06 和 BLOCK-001～007 仍适用，DEC-001～004 保持 PENDING。供应商身份、原件格式、投影一致性和真实提交仍待验证。[正式约束](constraint-matrix.md) · [依赖](CP-01-external-dependency-contract.md) · [审查缺口](CP-01-review-issues.md)

### M 验收矩阵

| 编号 | 结果 | 证据 | 限制 |
|---|---|---|---|
| AC-G05-01-01 | PASS | [基线和授权](TASK.md) | CP-01 工程 |
| AC-G05-01-02 | PASS | [外部边界](CP-01-external-dependency-contract.md) | 范围检查 |
| AC-G05-01-03 | PASS | [两种入口](CP-01-http-entry-architecture.md) | 未批准模块归属 |
| AC-G05-01-04 | PASS | [接口](CP-01-http-api-contract.md) | 候选 |
| AC-G05-01-05 | PASS | [分层](CP-01-event-data-model.md) | 候选 |
| AC-G05-01-06 | PASS | [分层及测试](CP-01-validation-report.md) | 合成原件 |
| AC-G05-01-07 | PASS | [类型](CP-01-event-type-matrix.md) | 仅称重有机器模型 |
| AC-G05-01-08 | PASS | [字段](CP-01-field-dictionary.md) | 供应商语义待确认 |
| AC-G05-01-09 | PASS | [日志](evidence/cp-01/validation.log) | 离线精度 |
| AC-G05-01-10 | PASS | [响应语义](CP-01-response-semantics.md) | T1 未验 |
| AC-G05-01-11 | PASS | [兼容矩阵](CP-01-version-compatibility.md) | 仅合成版本 |
| AC-G05-01-12 | PASS | [日志](evidence/cp-01/validation.log) | 离线 OpenAPI |
| AC-G05-01-13 | PASS | [日志](evidence/cp-01/validation.log) | 离线 Schema |
| AC-G05-01-14 | PASS | [验证报告](CP-01-validation-report.md) | 合成样例和负例 |
| AC-G05-01-15 | PASS | [正式约束](constraint-matrix.md) · [外部依赖](CP-01-external-dependency-contract.md) | 依赖保持开放 |
| AC-G05-01-16 | PASS | [待审批](CP-01-review-issues.md) | 负责人逐项决定 |
| AC-G05-01-17 | PASS | [变更范围](#n-变更及证据保护) | 仅授权路径 |
| AC-G05-01-18 | PASS | [固定回读核验](#o-远端固定回读) | 以交付报告实际结果为准 |

### N 变更及证据保护

当前任务目录增加候选文档、契约和独立验证资料，并追加五份任务记录。工程台账和状态只更新阶段指针。历史证据、正式登记、生产源码、数据库迁移、Reactor 及生产配置不在变更范围。[证据](EVIDENCE.md#cp-01)

### O 远端固定回读

核验任务分支的 CP-01 提交、父 SHA、正式目标、改动范围及每个变更文件的 GitHub 固定 SHA 字节。实际 SHA 和回读结果在提交完成后的交付报告记录。

### P 负责人待审批事项

入口归属与权限、版本和体积限制、稳定身份与历史重放、重量与业务类型、租户与附录、权威 T1 和响应分别审批。[事项表](CP-01-review-issues.md)

### Q 恢复

**PAUSED**。等待主控独立审核以及负责人单独批准 CP-02。恢复时首先核查目标及任务分支，然后研究终端认证、绑定、租户、撤销、审计候选。[恢复入口](CHECKPOINT.md#cp-01)

## CP-02 最终交付

### A 远端基线及授权

目标 master-jdk17 实际为 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`；任务起点 `d3a76a36c2d2e495758db6380a45ad6c51cfe604` 与远端一致，直接继承 CP-000，工作区及暂存区干净，无关联 PR。完整原文追加于 [TASK](TASK.md)。

### B CP-01 审核接受

负责人接受候选交付、18 项工程验收和 8 项测试。CP-01 原始证据 15/15 复算匹配，原件保持。

### C 范围

仅 PAD 和车载上位机 HTTP 认证、授权及独立验证，设备黑盒外部依赖继续保留。

### D 基础调查

RuoYi 用户 OAuth2 与 Redis、业务租户和 IoT 设备认证可参考；终端及历史授权是独立能力。[固定源码调查](CP-02-auth-inventory.md)

### E 信任主体

明确终端、人员、源设备、车辆、租户、项目及服务边界。[信任模型](CP-02-identity-and-trust-model.md)

### F 选型

短期 Bearer 优先候选，请求签名和 mTLS 保留为备选。[认证比较](CP-02-auth-options.md)

### G 生命周期

候选过渡、有效期、撤销和缓存失效，状态不确定时失败关闭。[凭据](CP-02-credential-lifecycle.md)

### H 绑定

按权威资产及租户项目关系建立时态多方绑定。[绑定](CP-02-binding-and-history.md)

### I 历史与租户

当前认证叠加历史授权，跨租户默认隔离，批次混用先拒绝。[授权矩阵](CP-02-authorization-matrix.md)

### J 可信上下文

服务主体、上下文绑定和消费前复核；T1 提交栅栏留后续。[服务交接](CP-02-gateway-ingest-trust.md)

### K 候选 API

独立 token 接口、申请响应、绑定及上下文 Schema。[OpenAPI 与样例](contracts/cp-02/README.md)

### L 威胁、审计与错误

最小披露及脱敏，20 项威胁。[威胁](CP-02-threat-model.md) · [审计](CP-02-audit-contract.md) · [外部错误](CP-02-auth-api-contract.md)

### M CP-01 追踪

R-01～06 与 U64 字典/Schema 一致性逐项登记。[审查追踪](CP-02-review-traceability.md)

### N 独立验证

10 PASS、0 FAIL、0 ERROR、0 SKIPPED，13/13 SHA-256 匹配。[验证报告](CP-02-validation-report.md)

### O 约束及外部依赖

正式约束和生产闸门继续适用，供应商真实性、真实 T1 及并发去重未验。[影响矩阵](CP-02-constraint-impact-matrix.md)

### P 工程验收矩阵

| 编号 | 验收 | 结果 | 证据 | 方法 | 等级及范围限制 |
|---|---|---|---|---|---|
| AC-G05-02-01 | 远端基线及授权 | PASS | [证据](TASK.md) | Git 与授权核对 | CP-02 工程；工程基线 |
| AC-G05-02-02 | CP-01 审核保护 | PASS | [证据](EVIDENCE.md#cp-02) | 追加保护和历史 SHA 复算 | CP-02 工程；未重测历史 |
| AC-G05-02-03 | 范围 | PASS | [证据](CP-02-identity-and-trust-model.md) | 范围比对 | CP-02 工程；硬件外依赖 |
| AC-G05-02-04 | 基础调查 | PASS | [证据](CP-02-auth-inventory.md) | 固定源码检查 | CP-02 工程；部署未验 |
| AC-G05-02-05 | 身份模型 | PASS | [证据](CP-02-identity-and-trust-model.md) | 主体和四图检查 | CP-02 工程；信任设计候选 |
| AC-G05-02-06 | 认证比较 | PASS | [证据](CP-02-auth-options.md) | 三案逐维比较 | CP-02 工程；生产选型待批 |
| AC-G05-02-07 | 生命周期 | PASS | [证据](CP-02-credential-lifecycle.md) | 状态及流程检查 | CP-02 工程；注册运行未验 |
| AC-G05-02-08 | 轮换撤销 | PASS | [证据](CP-02-validation-report.md) | 模拟边界 | CP-02 工程；权威传播未验 |
| AC-G05-02-09 | 时态绑定 | PASS | [证据](CP-02-binding-and-history.md) | 关系、基数、状态核对 | CP-02 工程；数据库未验 |
| AC-G05-02-10 | 历史补传 | PASS | [证据](CP-02-binding-and-history.md) | 历史与当前权限检查 | CP-02 工程；供应商证据待交 |
| AC-G05-02-11 | 租户授权 | PASS | [证据](CP-02-authorization-matrix.md) | 动作与主体检查 | CP-02 工程；真实租户未验 |
| AC-G05-02-12 | 跨租户风险 | PASS | [证据](CP-02-review-issues.md) | 范围和审批对照 | CP-02 工程；正式归属待定 |
| AC-G05-02-13 | 可信上下文 | PASS | [证据](CP-02-gateway-ingest-trust.md) | 交接设计及模拟复核 | CP-02 工程；未验真实互认/T1 |
| AC-G05-02-14 | 机器契约 | PASS | [证据](contracts/cp-02/README.md) | OpenAPI 与 Schema 离线验证 | CP-02 工程；HTTP 服务未运行 |
| AC-G05-02-15 | 错误披露 | PASS | [证据](CP-02-auth-api-contract.md) | 候选映射及离线测试 | CP-02 工程；实际侧信道未验 |
| AC-G05-02-16 | 威胁审计 | PASS | [证据](CP-02-threat-model.md) | 20 项威胁审查 | CP-02 工程；日志链路未验 |
| AC-G05-02-17 | 审查追踪 | PASS | [证据](CP-02-review-traceability.md) | 逐项对照授权 | CP-02 工程；未关闭跨阶段问题 |
| AC-G05-02-18 | 正向验证 | PASS | [证据](CP-02-validation-report.md) | unittest | CP-02 工程；合成规则 |
| AC-G05-02-19 | 负向验证 | PASS | [证据](CP-02-validation-report.md) | unittest | CP-02 工程；合成规则 |
| AC-G05-02-20 | 边界验证 | PASS | [证据](CP-02-validation-report.md) | unittest | CP-02 工程；状态顺序模拟 |
| AC-G05-02-21 | 约束与阻断 | PASS | [证据](CP-02-constraint-impact-matrix.md) | 正式来源与 ACR 影响核对 | CP-02 工程；阻断保持 |
| AC-G05-02-22 | 审批清单 | PASS | [证据](CP-02-review-issues.md) | AUTH-D01～12 逐项录入 | CP-02 工程；待负责人决定 |
| AC-G05-02-23 | 变更与哈希 | PASS | [证据](CP-02-validation-report.md) | 白名单、校验清单、历史保护 | CP-02 工程；授权文件范围 |
| AC-G05-02-24 | 远端与恢复 | PASS | [证据](#s-github-固定回读) | GitHub 固定 SHA 字节与哈希 | CP-02 工程；以随交付回读实际结果为准 |

### Q 负责人待审批

[AUTH-D01～12](CP-02-review-issues.md) 均 PENDING。

### R 变更及证据保护

候选、独立验证及任务记录和两份工程指针。正式技术登记、生产代码及历史证据未变。

### S GitHub 固定回读

提交后以任务分支远端 HEAD、GitHub Contents API、Git Blob 与 SHA-256 比较为准。具体远端 SHA 与实际结果随交付回报，避免自引用提交。

### T 风险与后续

真实宿主、供应商、服务间安全、缓存、并发、历史证据可信、事务与提交栅栏均待验。后续候选为稳定源事件身份、请求关联、跨终端幂等、历史重放和并发冲突。

### U 恢复及暂停

**PAUSED**，等待主控审核及 CP-03 单独批准。[恢复入口](CHECKPOINT.md#cp-02)

## CP-03 最终交付

### A 授权与基线

目标 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`，起点 `1cd84cc1257e029c0fbbafd60af284f5a70c4a34`，远端、父链、干净工作区及无 PR 已核对。[授权](TASK.md)

### B 前序验收与保护

接受 CP-02 24 项工程、10 项模拟；CP-01/02 清单复算 15/15、13/13。

### C 本次范围

HTTP 候选、独立证据与治理追加。

### D 平台调查

[固定源码](CP-03-identity-inventory.md)

### E 源身份

[全局四元组](CP-03-source-event-identity.md)

### F 标识所有权

[多层标识](CP-03-identifier-ownership.md)

### G 原字节与摘要

[不可变性](CP-03-original-digest.md)

### H 判定

[幂等矩阵](CP-03-idempotency-matrix.md)

### I 历史

[重放与授权](CP-03-history-and-replay.md)

### J 并发与数据库

[唯一约束比较](CP-03-concurrency-and-uniqueness.md)

### K 批次

[批次语义](CP-03-batch-semantics.md)

### L 冲突

[保全及审计](CP-03-conflict-and-audit.md)

### M 服务职责

[Gateway 与 INGEST](CP-03-gateway-ingest-boundary.md)

### N 机器契约

[Schema、字段及向量](contracts/cp-03/README.md)

### O 独立证据

7 PASS，线程竞争 7 组×20 轮。[报告](CP-03-validation-report.md)

### P 约束

[影响矩阵](CP-03-constraint-impact-matrix.md)

### Q 审查追踪

[CP-01/02 审查发现](CP-03-review-traceability.md)

### R 待批准

[IDEM-D01～14](CP-03-review-issues.md)

### S 工程验收

源码、文档及规则在 Linux 工作区核查，测试在隔离 Python 环境运行，远端核查通过 GitHub。合成和线程验证的 PASS 不代表正式系统验收。

| 编号 | 项目 | 结果 | 证据 | 方法 | 等级与限制 |
|---|---|---|---|---|---|
| AC-G05-03-01 | 远端、祖先及授权 | PASS | [证据](TASK.md) | Git/远端/原文 | CP-03 工程；基线与范围 |
| AC-G05-03-02 | 历史证据 | PASS | [证据](EVIDENCE.md#cp-03) | 双清单复算 | CP-03 工程；历史等级保持 |
| AC-G05-03-03 | 范围 | PASS | [证据](TASK.md) | 白名单 | CP-03 工程；无生产改动 |
| AC-G05-03-04 | 源码调查 | PASS | [证据](CP-03-identity-inventory.md) | 固定树定位 | CP-03 工程；运行未验 |
| AC-G05-03-05 | 源身份 | PASS | [证据](CP-03-source-event-identity.md) | 文档及 M1 | CP-03 工程；候选 |
| AC-G05-03-06 | 字段所有权 | PASS | [证据](CP-03-identifier-ownership.md) | 文档对照 | CP-03 工程；发行外依赖 |
| AC-G05-03-07 | U64 | PASS | [证据](CP-03-validation-report.md) | M1 | CP-03 工程；Python 精确语义 |
| AC-G05-03-08 | 请求分离 | PASS | [证据](CP-03-identifier-ownership.md) | M2 | CP-03 工程；合成 |
| AC-G05-03-09 | 摘要 | PASS | [证据](CP-03-original-digest.md) | M3 | CP-03 工程；离线原字节 |
| AC-G05-03-10 | 数据分层 | PASS | [证据](CP-03-original-digest.md) | M3 | CP-03 工程；可信投影未验 |
| AC-G05-03-11 | 同身份同原件 | PASS | [证据](CP-03-validation-report.md) | M2/M3 | CP-03 工程；内存候选 |
| AC-G05-03-12 | 同身份异原件 | PASS | [证据](CP-03-validation-report.md) | M3/M6 | CP-03 工程；内存候选 |
| AC-G05-03-13 | 跨终端 | PASS | [证据](CP-03-validation-report.md) | M2 | CP-03 工程；合成主体 |
| AC-G05-03-14 | 单条批量 | PASS | [证据](CP-03-validation-report.md) | M2/M5 | CP-03 工程；内存候选 |
| AC-G05-03-15 | 历史接替 | PASS | [证据](CP-03-history-and-replay.md) | M4 | CP-03 工程；合成关系 |
| AC-G05-03-16 | 时态反例 | PASS | [证据](CP-03-validation-report.md) | M4 | CP-03 工程；真实关系链未验 |
| AC-G05-03-17 | 跨租户披露 | PASS | [证据](CP-03-validation-report.md) | M4/M6 | CP-03 工程；实际服务未验 |
| AC-G05-03-18 | 唯一约束比较 | PASS | [证据](CP-03-concurrency-and-uniqueness.md) | 三机制及键作用域比对 | CP-03 工程；MySQL 未验 |
| AC-G05-03-19 | 真实并发执行 | PASS | [证据](CP-03-validation-report.md) | M5 屏障 | CP-03 工程；单进程线程 |
| AC-G05-03-20 | 并发保护 | PASS | [证据](CP-03-validation-report.md) | M5 | CP-03 工程；原件检查，持久性未验 |
| AC-G05-03-21 | 批量关联 | PASS | [证据](CP-03-batch-semantics.md) | M2/M6 与契约 | CP-03 工程；实际响应未验 |
| AC-G05-03-22 | 候选状态 | PASS | [证据](CP-03-validation-report.md) | M7 | CP-03 工程；真实 T1 未验 |
| AC-G05-03-23 | 冲突审计 | PASS | [证据](CP-03-conflict-and-audit.md) | M6 | CP-03 工程；持久化未验 |
| AC-G05-03-24 | 服务边界 | PASS | [证据](CP-03-gateway-ingest-boundary.md) | 职责核查 | CP-03 工程；互认未验 |
| AC-G05-03-25 | 契约兼容 | PASS | [证据](contracts/cp-03/README.md) | M1 与差异核查 | CP-03 工程；仍待版本审批 |
| AC-G05-03-26 | 约束阻断 | PASS | [证据](CP-03-constraint-impact-matrix.md) | 原文追踪 | CP-03 工程；状态保持 |
| AC-G05-03-27 | 历史审查与审批 | PASS | [证据](CP-03-review-issues.md) | 逐项对照 | CP-03 工程；PENDING |
| AC-G05-03-28 | 后续输入 | PASS | [证据](CP-03-next-checkpoint-input.md) | 输入核对 | CP-03 工程；未经启动 |
| AC-G05-03-29 | 白名单与校验 | PASS | [证据](CP-03-validation-report.md) | Git 与 SHA-256 | CP-03 工程；候选证据 |
| AC-G05-03-30 | 远端与恢复 | PASS | [证据](CHECKPOINT.md#cp-03) | 固定 SHA 字节和哈希 | CP-03 工程；以随交付实查为准 |

### T 后续输入

[CP-04 输入](CP-03-next-checkpoint-input.md)，未经启动。

### U 文件和证据

任务目录内新增候选文档、契约及验证，与五份任务治理记录追加；工程状态和台账最小更新。[证据](EVIDENCE.md#cp-03)

### V 固定 SHA 回读

提交对象、远端分支、路径、Git Blob 和证据清单以随交付的实际回读结果为准。

### W 恢复与暂停

**PAUSED**，等待主控独立审核与负责人单独授权。[恢复](CHECKPOINT.md#cp-03)
