# CP-000 正式约束对应

依据[架构目录与 C-01～06](../../../architecture/README.md)、[正式 DEC](../../../architecture/reviews/open-decision-register.md)、[ACR](../../../architecture/acr/README.md)、[生产门槛](../../../architecture/reviews/production-gate-approval-matrix.md)。40 份 ADR 保持 Proposed，ACR-001 待导入。下列仅核对适用性。

| 约束 | HTTP 专项必须落实与待批边界 |
| --- | --- |
| C-01 | JDK 21、Maven 3.9.12、编译 17，尊重模块化单体和独立 Gateway；具体入口待授权。 |
| C-02 | 源事件时间、接收与提交分别记录，UTC/ISO 8601 及时间质量；线上编码待 CP-01。 |
| C-03 | 克与精确换算、原始重量保留、父子防重；不得移植称重内部算法作为本期工作。 |
| C-04 | 保持经批准的硬件 UID、Epoch、Seq 等身份语义；请求 ID/终端 ID 独立。权威成功依真实 T1，HTTP 接收或暂存不赋予原件释放权。 |
| C-05 | 原件及全部 Outbox 意图同事务，数据库唯一键、消息至少一次、消费幂等、BUSINESS 独立提交。 |
| C-06 | 通过公开 API 或事件契约隔离模块，入口/登记/权威事务/业务职责需明确。 |
| DEC-001～004 | 均 PENDING。设备链路归独立项目；事件身份与历史重放要求跨项目；平台查证与设备回执分层；实际离线保全与释放由外部接口和设备证据证明。 |
| DEC-005/007/011 | 维持计量、RFID 业务归属与作业审批；仅做输入表示依赖。 |
| DEC-006/008/016/017 | 事务/可靠消息、租户项目权限、容量/HA、HTTP 表示/版本/错误及幂等窗口均待对应审查。 |
| BLOCK-001 | Gateway RabbitMQ/SQLite 双暂存仍按原门槛。 |
| BLOCK-002 | 真实设备安全、权威回执和收讫仍须专门证据。 |
| BLOCK-003 | 真实 INGEST/T1、Outbox/Inbox 及故障恢复仍需验收。 |
| BLOCK-004 | 会话撤销和缓存传播须正式验证。 |
| BLOCK-005 | 私有附件授权仍适用。 |
| BLOCK-006 | 财务自动化及开票门槛仍适用。 |
| BLOCK-007 | 高可用、容灾、故障域和恢复承诺仍须独立实证。 |

供应商身份字段缺失或拟改变权威成功/释放及模块职责时，先审 C-04/05/06 并走必要 ACR。历史 BLOCKED、NOT_RUN、EVIDENCE_PARTIAL 保留。
