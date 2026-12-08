# ENG-002G-06 DELIVERY

## CP-000

目标 `90e4848e6a7c306d1edf04a98cfdec14a7c57355`。任务及审批编号未占用，开工工作区干净。PR #30 已合并，同树，2 个任务提交与 25 条工程路径。ENG-002G-05 CLOSED、05A REVIEW_PENDING。范围仅为审批准备，正式技术状态与阻断维持。[授权](TASK.md) · [基线](evidence/baseline.txt) · [合并后 CI](evidence/ci.txt)

## CP-FINAL

[负责人审批包](CP-FINAL-owner-decision-package.md) · [实施方案](CP-FINAL-implementation-dependency-plan.md)

| 验收 | 事项 | 提交前状态 | 方法及限制 |
|---|---|---|---|
| AC-G06-01 | 负责人授权、编号、基线和工作区核查 | PASS | 固定树/评审文档核对；仅材料范围。[证据](evidence/baseline.txt) |
| AC-G06-02 | PR #30 合并及最新 CI 事实登记 | PASS | 固定树/评审文档核对；仅材料范围。[证据](evidence/ci.txt) |
| AC-G06-03 | 正式 DEC、ADR、ACR 和约束来源核查 | PASS | 固定树/评审文档核对；仅材料范围。[证据](CP-01-decision-source-matrix.md) |
| AC-G06-04 | 历史候选及证据等级追溯 | PASS | 固定树/评审文档核对；仅材料范围。[证据](CP-01-evidence-applicability.md) |
| AC-G06-05 | 硬件与平台协议边界 | PASS | 固定树/评审文档核对；仅材料范围。[证据](CP-01-formal-boundary-review.md) |
| AC-G06-06 | HTTP 路径、版本及接口操作推荐 | PASS | 固定树/评审文档核对；仅材料范围。[证据](CP-02-http-decision-review.md) |
| AC-G06-07 | 请求字段、原件及编码推荐 | PASS | 固定树/评审文档核对；仅材料范围。[证据](contracts/field-dictionary.md) |
| AC-G06-08 | 身份、幂等及认证依赖 | PASS | 固定树/评审文档核对；仅材料范围。[证据](CP-02-decision-dependency-matrix.md) |
| AC-G06-09 | 响应状态及错误映射 | PASS | 固定树/评审文档核对；仅材料范围。[证据](contracts/response-status-matrix.md) |
| AC-G06-10 | 提交未知、权威回执及释放边界 | PASS | 固定树/评审文档核对；仅材料范围。[证据](CP-02-http-decision-review.md#http-10-回执与释放) |
| AC-G06-11 | 兼容及升级规则 | PASS | 固定树/评审文档核对；仅材料范围。[证据](contracts/compatibility-matrix.md) |
| AC-G06-12 | 八项历史契约差异处置建议 | PASS | 固定树/评审文档核对；仅材料范围。[证据](CP-03-contract-discrepancy-resolution.md) |
| AC-G06-13 | 统一候选契约静态一致性 | PASS | 离线执行静态验证；正式接口未运行。[证据](CP-03-contract-consistency-report.md) |
| AC-G06-14 | 负责人逐项审批包及实施依赖 | PASS | 固定树/评审文档核对；仅材料范围。[证据](CP-FINAL-owner-decision-package.md) |
| AC-G06-15 | 正式技术状态、历史证据及 BLOCK 保护 | PASS | 固定树/评审文档核对；仅材料范围。[证据](CP-FINAL-open-issues.md) |
| AC-G06-16 | 提交、推送、固定 SHA 回读及 Draft PR | NOT_RUN | 提交前快照；实际固定回读及 Draft 状态见 PR 正文和交付报告。[证据](CHECKPOINT.md#cp-final) |
