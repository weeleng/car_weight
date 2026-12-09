# DELIVERY

## CP-000

授权和停止条件见 [TASK](TASK.md)。正式基线 e1c696327e2f2bd98b98a2c55e5714bd90bc42e3，原任务 HEAD 2c5f1f8e3e71d1f955ca34e4d3be2d0869cb4423。已核查工作区、远端和任务登记。下一阶段 CP-01。

## CP-01

[审批](../../approvals/APR-GOV-007.md) · [合并对象](post-merge-verification.md) · [证据复核](recovery-evidence-verification.md) · [交接入口](chatgpt-recovery-handoff.md)。父检查点 e28e132196ae6f57e16a38f6d9db1a77e4d12cfd。下一阶段 CP-FINAL。

## CP-FINAL

REVIEW_PENDING。CP-01 已推送回读，SHA a73f146860f30e0e2e33952f8ea7f8b425446716。等待主控独立审核；09仅授权审批准备。提交后查任务远端和 Draft PR。

[验收矩阵](acceptance-matrix.md) · [恢复入口](chatgpt-recovery-handoff.md) · [关闭审批](../../approvals/APR-GOV-007.md)

变更限08A任务目录、APR-GOV-007、PROJECT_STATUS 与 TASK_REGISTER。归档测试重跑、真实双会话恢复和 L3～L7 均 NOT_RUN。
