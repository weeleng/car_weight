# ENG-002G-08A 验收矩阵

| 编号 | 实际结果 | 执行与证据 |
|---|---|---|
| GOV08A-AC-01 | PASS | 原生 Git ls-remote、fetch、固定父基线 [核查](post-merge-verification.md) |
| GOV08A-AC-02 | PASS | 附件授权原文逐字比对 [TASK](TASK.md) · [审批](../../approvals/APR-GOV-007.md) |
| GOV08A-AC-03 | PASS | PR API 与 git show 验证合并及双父 [核查](post-merge-verification.md) |
| GOV08A-AC-04 | PASS | Git Tree 核对和 git diff --exit-code [核查](post-merge-verification.md) |
| GOV08A-AC-05 | PASS | git diff --name-only 逐项统计 [60路径](evidence/pr34-paths.txt) |
| GOV08A-AC-06 | PASS | Actions jobs、artifacts、实际 job 日志 [核查](post-merge-verification.md) |
| GOV08A-AC-07 | PASS | sha256sum -c 与六份 XML 解析 [核查](recovery-evidence-verification.md) |
| GOV08A-AC-08 | PASS | 07、08 原快照只读并验证路径保留 [核查](recovery-evidence-verification.md) |
| GOV08A-AC-09 | PASS | 上轮范围与本次记录来源对照 [缺口](recovery-gap-register.md) |
| GOV08A-AC-10 | PASS | 审核摘要与本次独立证据分别引用 [主控复审](controller-review.md) |
| GOV08A-AC-11 | PASS | 审批原文及治理分支台账登记 [台账](../../TASK_REGISTER.md) |
| GOV08A-AC-12 | PASS | 台账 AUTHORIZED 限审批准备 [台账](../../TASK_REGISTER.md) |
| GOV08A-AC-13 | PASS | 正式登记和历史证据零差异 [交接](chatgpt-recovery-handoff.md) |
| GOV08A-AC-14 | PASS | 双角色提示词和路径静态核对 [入口](chatgpt-recovery-handoff.md)，真实双会话验收 NOT_RUN |
| GOV08A-AC-15 | PASS | git diff 范围白名单及空白检查 [交付](DELIVERY.md) |
| GOV08A-AC-16 | NOT_RUN（提交前快照） | 完成推送后核实远端 HEAD、固定内容和 Draft PR |
