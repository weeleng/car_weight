# 项目状态与恢复入口

车载称重系统服务环卫清运作业、设备计量与运营对账。后端为模块化单体，IoT Gateway 独立部署。当前处于工程底座、协议候选与可靠性验证后的治理交接阶段。[架构目录](../architecture/README.md) · [技术基线 C-01](../architecture/standards/technology-baseline.md)

| 项目 | 最近一次核实的记录 |
| --- | --- |
| 仓库与开发目标 | `weeleng/car_weight` · `master-jdk17` |
| 已核实基线 | `e51025c9082cfaa0cea57a9f731875342fad4a9b`，2026-12-03 Asia/Shanghai，经实际远端和 PR #25 复核。PR #25 于 2026-12-02 合并。恢复时重新查询远端 HEAD。[G03-00 核查](tasks/ENG-002G-03/governance-closure-verification.md) · [2026-12-02 PR #24 历史核查](tasks/ENG-GOV-001A/post-merge-verification.md) |
| 最近合并 | ENG-GOV-001A，PR #25 已合并；CI #11 默认 Reactor 跳测构建成功。[核查](tasks/ENG-002G-03/governance-closure-verification.md) |
| 当前任务 | ENG-GOV-001 与 ENG-GOV-001A 经 [APR-GOV-001](approvals/APR-GOV-001.md) 批准 CLOSED；历史证据保留 EVIDENCE_PARTIAL。本关闭记录待 ENG-002G-03 PR 合并进入正式目标树。 |
| 下一阶段 | ENG-002G-03 为 REVIEW_PENDING，DEC-001～004 待负责人逐项决定。[Draft PR #26](https://github.com/weeleng/car_weight/pull/26) · [检查点](tasks/ENG-002G-03/CHECKPOINT.md) |
| 已确认约束与审批 | C-01～06 提供工程约束。正式批准来源按架构及决策索引核验。[架构](../architecture/README.md) · [ACR 状态](../architecture/acr/README.md) |
| 待批决策 | ADR 草案、待补批准原文及开放 DEC。[ADR 索引](../architecture/adr/README.md) · [开放决策](../architecture/reviews/open-decision-register.md) |
| 生产阻断 | BLOCK-001～007 按正式门槛分别核查适用与关闭条件。[生产门槛](../architecture/reviews/production-gate-approval-matrix.md) |
| 历史资料与证据 | 两类真实会话报告已归档；独立验证指令原始导出、历史审核原文、技术批准和 G-02 原始 XML/日志待补。[证据](tasks/ENG-GOV-001A/evidence/README.md) |

任务定位从[任务台账](TASK_REGISTER.md)开始。任务分支上的记录提供未合并工作实时状态。Codex 从[工程工作流](codex-workflow.md)进入；ChatGPT 从架构与本页恢复项目上下文，再定位具体任务。所有批准与关闭需对应来源。
