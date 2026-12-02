# 项目状态与恢复入口

车载称重系统服务环卫清运作业、设备计量与运营对账。后端为模块化单体，IoT Gateway 独立部署。当前处于工程底座、协议候选与可靠性验证后的治理交接阶段。[架构目录](../architecture/README.md) · [技术基线 C-01](../architecture/standards/technology-baseline.md)

| 项目 | 最近一次核实的记录 |
| --- | --- |
| 仓库与开发目标 | `weeleng/car_weight` · `master-jdk17` |
| 已核实基线 | `920295206cd143cf56f55d1241119410ec606271`，2026-12-02 Asia/Shanghai，经 Git fetch、ls-remote 和 PR #23 合并记录核实。恢复时重新查询远端 HEAD |
| 最近合并 | ENG-002G-02，VWCP 与设备可靠性独立候选验证。[PR #23](https://github.com/weeleng/car_weight/pull/23) · [验证报告](ENG-002G-vwcp-validation-report.md) |
| 当前任务 | ENG-GOV-001 独立分支，分支执行状态见[检查点](tasks/ENG-GOV-001/CHECKPOINT.md) |
| 下一阶段 | ENG-002G-03 为 PLANNED。需治理人工合并、合并后复核、独立会话验证或负责人接受风险，以及历史证据和授权门槛 |
| 已确认约束与审批 | C-01～06 提供工程约束。正式批准来源按架构及决策索引核验。[架构](../architecture/README.md) · [ACR 状态](../architecture/acr/README.md) |
| 待批决策 | ADR 草案、待补批准原文及开放 DEC。[ADR 索引](../architecture/adr/README.md) · [开放决策](../architecture/reviews/open-decision-register.md) |
| 生产阻断 | BLOCK-001～007 按正式门槛分别核查适用与关闭条件。[生产门槛](../architecture/reviews/production-gate-approval-matrix.md) |
| 历史资料与证据 | 原文、批准来源与部分原始日志待补。历史任务见[台账](TASK_REGISTER.md)，验证入口见[验证矩阵](validation-matrix.md)与[治理证据](tasks/ENG-GOV-001/EVIDENCE.md) |

任务定位从[任务台账](TASK_REGISTER.md)开始。任务分支上的记录提供未合并工作实时状态。Codex 从[工程工作流](codex-workflow.md)进入；ChatGPT 从架构与本页恢复项目上下文，再定位具体任务。所有批准与关闭需对应来源。
