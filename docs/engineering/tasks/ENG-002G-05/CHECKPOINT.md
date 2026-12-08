# ENG-002G-05 / CP-000

2026-12-08 Asia/Shanghai。实际起始目标 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`，分支 `engineering/eng-002g-05-http-ingest`。旧 worktree 干净，独立检出。台账、远端任务 refs 与同任务 PR 开工无冲突。

[授权](TASK.md) · [交付](DELIVERY.md) · [证据](EVIDENCE.md) · [现状](system-inventory.md) · [约束](constraint-matrix.md) · [依赖与计划](dependencies-and-plan.md)。提交时 PUSH_PENDING，实际 GitHub 远端 ref 与固定内容回读确定持久化。任务 **PAUSED**，等待主控独立审核和负责人单独授权 CP-01。

## CP-01

**PAUSED**。正式目标 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`，开工及父提交 `d5934f1ac6a1d042f58bcb6229e29b97631d3475`。恢复从任务分支 `engineering/eng-002g-05-http-ingest` 的 CP-01 提交开始，先核对实际远端、祖先及工作区。

[最终交付](DELIVERY.md#cp-01-最终交付) · [授权](TASK.md) · [正式约束](constraint-matrix.md) · [待审批](CP-01-review-issues.md) · [证据](EVIDENCE.md#cp-01)。CP-02 仅在独立审核和负责人明确批准后启动，候选主题为 HTTPS、终端身份、认证归属、租户、撤销与审计。正式阻断和历史证据状态继续有效。

## CP-02

**PAUSED**。正式目标 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`，CP-01 起点 `d3a76a36c2d2e495758db6380a45ad6c51cfe604`。恢复时读取 `engineering/eng-002g-05-http-ingest` 实际远端 HEAD，验祖先和证据。CP-03 候选研究主题是源身份、请求关联、跨终端幂等、历史重放和并发冲突，需独立批准。

[交付](DELIVERY.md#cp-02-最终交付) · [证据](EVIDENCE.md#cp-02) · [决策](CP-02-review-issues.md)

## CP-03

**PAUSED**。正式目标 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`，起点和预期父节点 `1cd84cc1257e029c0fbbafd60af284f5a70c4a34`。恢复时查询任务分支 `engineering/eng-002g-05-http-ingest` 实际远端 HEAD，回读 [交付](DELIVERY.md#cp-03-最终交付)、[证据](EVIDENCE.md#cp-03) 和 [待审批](CP-03-review-issues.md)。CP-04 等待独立审核和单独授权。

## CP-04

**PAUSED**。目标 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`，起始及父节点 `210a36c5e53f702703a681fa7f16127df1765f1e`。恢复查询任务分支 `engineering/eng-002g-05-http-ingest` 实际远端 HEAD 并核对父链及证据。[最终交付](DELIVERY.md#cp-04-最终交付) · [验证](CP-04-validation-report.md) · [后续输入](CP-04-next-checkpoint-input.md)。CP-05 未启动。

## CP-05

**PAUSED**。目标 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`；起始及父节点 `840538d583fd507de74d801610f9fe674191cc7f`。恢复时查询现有任务分支 HEAD，核对祖先链和清单。隔离交付保留完整组合链及真实 Spring 等缺口。等待主控审核和负责人单独授权 CP-FINAL。[交付](DELIVERY.md#cp-05-最终交付) · [补证](CP-05-supplementary-evidence.md)

## CP-FINAL

CP-05 受限工程交付由负责人接受，CP-FINAL 内容已归档。内容提交时 PAUSED，实际远端与 Draft 核实后追加交接。[最终交付](DELIVERY.md#cp-final-最终交付) · [证据](CP-FINAL-evidence-audit.md)

### CP-FINAL 远端交接

**REVIEW_PENDING**。36 项工程验收 PASS。[实际回读与 Draft PR](CP-FINAL-remote-delivery.md) · [独立恢复](chatgpt-recovery-handoff.md)。

## CP-FINAL-A

**REVIEW_PENDING**。FINAL-REVIEW-R01 已补充双会话模板及任务级预警，等待主控复核。起点和父提交为 `e017b546f852d096a7ad3cb9bbab2e74921a9d1e`，当前恢复取实际 PR #29 HEAD。[补充验收](CP-FINAL-A-acceptance.md) · [主控审核](CP-FINAL-A-controller-review.md) · [独立入口](chatgpt-recovery-handoff.md) · [证据](evidence/cp-final-a/execution.md)

## ENG-002G-05A 关闭追加记录

负责人批准 CLOSED 与 FINAL-REVIEW-R01 文档关闭。真实双会话恢复 NOT_RUN。关闭记录待治理 PR 合入。[关闭](closure-review.md) · [批准](../../approvals/APR-GOV-005.md) · [交接](../ENG-002G-05A/CHECKPOINT.md)
