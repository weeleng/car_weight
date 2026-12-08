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
