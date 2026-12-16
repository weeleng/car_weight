# 项目状态与恢复入口

车载称重系统服务环卫清运作业、设备计量与运营对账。后端为模块化单体，IoT Gateway 独立部署。当前处于工程底座、协议候选与可靠性验证后的治理交接阶段。[架构目录](../architecture/README.md) · [技术基线 C-01](../architecture/standards/technology-baseline.md)

| 项目 | 最近一次核实的记录 |
| --- | --- |
| 仓库与开发目标 | `weeleng/car_weight` · `master-jdk17` |
| 已核实基线 | `9cce7f4b5cde32425614faa7908ffc964a8a2fc6`，PR #41 MERGED。 |
| 最近合并 | [PR #41 MERGED](https://github.com/weeleng/car_weight/pull/41)，合并提交 `9cce7f4b5cde32425614faa7908ffc964a8a2fc6`。 |
| 当前任务 | ENG-GOV-001、ENG-GOV-001A、ENG-002G-03、ENG-002G-03A 已 CLOSED；ENG-002G-04 经 [APR-GOV-004](approvals/APR-GOV-004.md) 批准 CANCELLED（SCOPE_SUPERSEDED），归档已进入目标树。ENG-002G-05 经 APR-GOV-005 批准 CLOSED，关闭记录已进入正式目标；ENG-002G-05A 保持 REVIEW_PENDING，ENG-002G-06 保持 REVIEW_PENDING，ENG-002G-06A 为 REVIEW_PENDING；ENG-002G-07 为 REVIEW_PENDING。[检查点](tasks/ENG-002G-07/CHECKPOINT.md)；ENG-002G-08 已获 [APR-GOV-007](approvals/APR-GOV-007.md) 批准 CLOSED；关闭记录已归档；ENG-002G-08A 经 APR-GOV-008 批准 CLOSED。 |
| 下一阶段 | ENG-002G-10、10A CLOSED，GOV-SYNC-001 合并及文件完整性已核实，历史原文无条件通过结论已撤回。[来源纠正](tasks/ENG-002G-11/review-r1/authorization-provenance-correction.md)；ENG-002G-11 及 R1 限定成果经负责人批准 CLOSED。[关闭批准](tasks/ENG-002G-11/closure/owner-approvals.md) · GOV-CLOSE-011 REVIEW_PENDING。[治理记录](tasks/ENG-002G-11/closure/governance-closeout.md) |
| 已确认约束与审批 | C-01～06 提供工程约束。正式批准来源按架构及决策索引核验。[架构](../architecture/README.md) · [ACR 状态](../architecture/acr/README.md) |
| 待批决策 | ADR 草案、待补批准原文及开放 DEC。[ADR 索引](../architecture/adr/README.md) · [开放决策](../architecture/reviews/open-decision-register.md) |
| 生产阻断 | BLOCK-001～007 按正式门槛分别核查适用与关闭条件。[生产门槛](../architecture/reviews/production-gate-approval-matrix.md) |
| 历史资料与证据 | 两类真实会话报告已归档；独立验证指令原始导出、历史审核原文、技术批准和 G-02 原始 XML/日志待补。[证据](tasks/ENG-GOV-001A/evidence/README.md) |

任务定位从[任务台账](TASK_REGISTER.md)开始。任务分支上的记录提供未合并工作实时状态。Codex 从[工程工作流](codex-workflow.md)进入；ChatGPT 从架构与本页恢复项目上下文，再定位具体任务。所有批准与关闭需对应来源。

## ENG-002G-12

单库真实终端认证与原始事件可靠持久化进入 REVIEW_PENDING 交付阶段。固定受测提交为 `90be2ec3e3bd472ba432f469fc4c383850cbabbd`。[检查点](tasks/ENG-002G-12/CHECKPOINT.md) · [验收](tasks/ENG-002G-12/ACCEPTANCE.md) · [证据](tasks/ENG-002G-12/EVIDENCE.md)。历史成果与 BLOCK-001～007 保持原状态，正式设备协议时间解析仍待证。

## ENG-002G-13

单库称重后端已通过带限制验收，由 PR #44 合并。前端完成 CP-05A～E，FRONTEND 为 REVIEW_PENDING，[Draft PR #45](https://github.com/weeleng/car_weight/pull/45) 已创建。任务为 IN_PROGRESS，最终独立审核及负责人验收待完成。[检查点](tasks/ENG-002G-13/CHECKPOINT.md) · [交付](tasks/ENG-002G-13/DELIVERY.md) · [恢复](tasks/ENG-002G-13/chatgpt-recovery-handoff.md)
