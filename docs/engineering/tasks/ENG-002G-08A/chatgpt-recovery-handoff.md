# ENG-002G-08A 恢复交接

CP-01 新建。以原 TASK、CP-FINAL、原生 Git 对象及本次独立复审摘要为来源。[历史缺口](recovery-gap-register.md)

1. 重新查询 weeleng/car_weight 的 master-jdk17、engineering/eng-002g-08-json-codec 和 engineering/eng-002g-08a-closure，以及对应 PR；先读 AGENTS、工程状态、任务台账、session-recovery、codex-workflow，再读本任务的 [检查点](CHECKPOINT.md) 和 [授权](TASK.md)。固定正式基线 e1c696327e2f2bd98b98a2c55e5714bd90bc42e3。08 CP-FINAL 为 2c5f1f8e3e71d1f955ca34e4d3be2d0869cb4423，CP-000～FINAL 及 PR #34 对象见 [合并核查](post-merge-verification.md)。
2. 08 已获 [APR-GOV-007](../../approvals/APR-GOV-007.md) 关闭批准，08A 交付待审核；以实际 PR 判定正式台账是否已合入。对照 [38项摘要和60次历史测试](recovery-evidence-verification.md)。CI #20 是跳测打包。真实双会话恢复和 L3～L7 仍 NOT_RUN，历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN 保留。
3. 09 仅可准备 ID-01～10 技术审批，十项待审批，正式实施需另行授权。保持 [48项 PENDING](../ENG-002G-05/CP-FINAL-decision-review-package.md)、[18项正式 DEC](../../../architecture/reviews/open-decision-register.md)、[八条 OPEN 差异](../ENG-002G-05/CP-FINAL-contract-discrepancies.md)、[七项生产门槛](../../../architecture/reviews/production-gate-approval-matrix.md)，HTTP-06 仍待联合审批。
4. [外部依赖](../ENG-002G-05/CP-FINAL-external-device-handoff.md) 包括供应商可信身份映射、连续性与原件、真实 T1 后签发及设备持久收讫/释放证据。出现基线漂移、权限冲突、证据缺失或授权矛盾时暂停受影响操作并报告，保留用户改动。

[主控模板](chatgpt-new-session-prompt.md) · [执行端模板](codex-new-session-prompt.md)
