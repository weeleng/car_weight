## 0. 新会话恢复提示词

按 [主控恢复入口](chatgpt-recovery-handoff.md) 实查远端后核对固定证据。ChatGPT 独立审核，Codex 实施存证，负责人决定批准与合并。

## 限定交付

REVIEW_PENDING。新模块仅隔离评估，软件设施及正式约束保持。[验收矩阵](acceptance-matrix.md) · [汇总与原始索引](EVIDENCE.md)

## R1-CP-00

覆盖批准已解除特定来源阻断。固定锚点已复核，CHANNEL_VERIFIED。当前为 REVIEW_PENDING，PR #41 保持 Draft。R1 测试 NOT_RUN。

[授权原文](review-r1/owner-authorization.md) · [渠道证据](review-r1/artifact-evidence-index.md) · [恢复入口](review-r1/recovery-handoff.md)

## R1-CP-02

已从固定 CP-01 `0403ba87015c2204640285bdedab2f515dc19931` / Tree `f5def599be9102c553a5e5fe04eb0f14f7499e5e` 完成正式验证。三批测试共 293 次，67 份 XML，无失败、错误或跳过。T02 首次因不完整 Java 环境在编译阶段退出，原始日志保留，完整 JDK 重试成功。B01 跳测打包成功。正式证据已交付私有仓库固定提交 `18c74d9934e32e58d80b35dc82283473eb4ced90`。

[执行摘要](review-r1/execution-summary.md) · [场景矩阵](review-r1/scenario-evidence-matrix.tsv) · [证据索引](review-r1/artifact-evidence-index.md) · [恢复入口](review-r1/recovery-handoff.md)

保持 REVIEW_PENDING，PR #41 保持 Draft。等待主控独立核查后恢复 CP-FINAL。

## R1-CP-FINAL

限定治理归档为 REVIEW_PENDING，等待主控第二轮独立审核。父提交 792850534fc8a061b9ce668272d929f39549824d。最终提交从 PR #41 和远端任务分支实际读取。固定受测 CP-01 为 0403ba87015c2204640285bdedab2f515dc19931。私有证据固定提交 18c74d9934e32e58d80b35dc82283473eb4ced90。

293 次执行、67 份 XML、121 条内部摘要。保留 T02 首次失败及历史 REPORTED、NOT_RUN、授权来源限制。本阶段不重跑 Maven、不重打包。PR 保持 Open / Draft / Unmerged。

[独立审核](review-r1/independent-review.md) · [复核建议](review-r1/acceptance-revalidation.md) · [恢复入口](review-r1/recovery-handoff.md)

## GOV-CLOSE-011 关闭后交接

第二轮独立审核完成并由负责人接受限定验收。PR #41 经批准以 Merge Commit 合并，正式基线为 9cce7f4b5cde32425614faa7908ffc964a8a2fc6。负责人随后接受 POST_MERGE_VERIFIED_WITH_LIMITATIONS 并批准 ENG-002G-11 及 R1 限定成果 CLOSED。此前 REVIEW_PENDING、Draft、NOT_RUN 与证据限制作为历史快照保留。

CI Run 48720182972、Job 149764405702 为 JDK 21 / Maven 3.9.12 跳测构建成功。CI JUnit 与 JDK 17 为 NOT_RUN。本轮为治理文档归档，未重跑软件测试。

当前治理工作沿 governance/gov-close-011 从实际 Git 检查点恢复。ChatGPT 负责独立审核和审批准备，Codex 落实已批准的治理范围，项目负责人保留批准权。基线、授权或证据冲突时暂停。交付 Draft 后等待审核。生产准入、技术冻结及 BLOCK-001～007 继续受原约束。

[治理进展](closure/governance-closeout.md) · [批准](closure/owner-approvals.md) · [合并后证据](closure/post-merge-verification.md)
