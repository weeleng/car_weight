# ENG-GOV-001 检查点

| 字段 | 值 |
| --- | --- |
| Task ID / Status | ENG-GOV-001 / IN_PROGRESS |
| Repository | weeleng/car_weight |
| Target Branch / Task Branch | master-jdk17 / engineering/eng-gov-001-persistence |
| Base SHA | `920295206cd143cf56f55d1241119410ec606271` |
| Last Verified SHA / Previous Checkpoint SHA | `3716d8a90da38a23c7951c2bf1ade71c775df938`，前一任务提交已与远端核对 |
| Checkpoint ID / Updated At | CP-H-DEMO-A / 2026-12-02 10:53:21 CST |
| Authorization Reference | [完整原始指令](TASK.md) |
| Completed / Incomplete Subtasks | 查阅[子任务台账及检查点历史](PROGRESS.md)。本次完成 保存演练初始可恢复检查点 |
| Working Tree State / Staged Changes | 本次保存 DEMO-A 完成，DEMO-B 待接续，DEMO-C 审批阻断。Git 当前检查点提交的差异是本批文件清单 |
| Untracked Files / User-Owned Changes | 原有 `docs/engineering/repository-baseline.md` 保留并排除。先核对实际工作区 |
| Validation State / Evidence References | 查阅[实际验证及待验证](EVIDENCE.md) |
| Environment Requirements | Git、Python 3、GitHub HTTPS、隔离 Markdown 工作区 |
| Open Decisions / Blockers | 按[开放决策](../../../architecture/reviews/open-decision-register.md)和[生产门槛](../../../architecture/reviews/production-gate-approval-matrix.md)处理，技术审批独立于治理进度 |
| Next Action | 从实际远端新检出验证 H-01/H-03/H-04/H-07 |
| Required Revalidation | 重新核查 Git 远程、基线关系、工作区、授权及证据可访问性 |
| Remote Persistence State | PUSH_PENDING at commit。以 `git ls-remote origin refs/heads/engineering/eng-gov-001-persistence`、含本检查点的远端提交和远端可读文件验证，随后可记 REMOTE_CONFIRMED |
