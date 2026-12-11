# EVIDENCE

## CP-000

固定基线、三项批准与效力确认已核对。待实际远端回读，下一步 CP-01。

[授权](TASK.md) · [基线](evidence/baseline-verification.json)

## CP-01

输入所有权及限额定向测试已执行，下一步 CP-02。父检查点 c45c5b85b83000665fc7ac4b6abab7d9d1fedc8c；本提交以实际远端为准。

## CP-02

来源绑定 SPI 与认证授权合成装配完成定向验证，下一步 CP-03。父检查点 2a1792d9f8c9c2a625a4962c84d23c90b8242573；本提交以实际远端为准。

## CP-03

完整隔离编排、严格JSON、关系及跨端已实际定向测试，下一步 CP-04。父检查点 83b5ca9001f5f4b0c30b175caf3e498953c56ebd；本提交以实际远端为准。

## CP-04

JDK17/21、既有回归、Reactor打包与构件检查已存证，下一步 CP-FINAL。父检查点 7a12eddf9fb20a86de2ebbff3a54f8a5763a4a9d；本提交以实际远端为准。

原始测试、完整日志、实际 JAR、命令与本地被测树清单位于独立目录 /workspace/work/eng-002g-11-evidence.7H5yyG。GitHub 保留三个派生 XML，原始 XML 摘要见 evidence/raw-junit-manifest.tsv。独立主控能否读取工作区原始文件仍待验证。

jdk17-ingress-test: {'sanitation-auth-core': 12, 'sanitation-common': 54, 'sanitation-http-codec': 17, 'sanitation-ingress-core': 17}
jdk21-ingress-test: {'sanitation-auth-core': 12, 'sanitation-common': 54, 'sanitation-http-codec': 17, 'sanitation-ingress-core': 17}
jdk17-regression: {'sanitation-auth-core': 12, 'sanitation-common': 54, 'sanitation-http-codec': 17}

默认 Reactor JDK21 跳测打包退出0。真实端侧、生产接入、权威事务和真实双会话保持 NOT_RUN。

## CP-FINAL

REVIEW_PENDING，证据及白名单已核查，下一步仅主控独立审核。父检查点 3ce820332a586940ac16a3af65fea615eb74a703；本提交以实际远端为准。

## R1-CP-00

覆盖批准已解除特定来源阻断。固定锚点已复核，CHANNEL_VERIFIED。当前为 REVIEW_PENDING，PR #41 保持 Draft。R1 测试 NOT_RUN。

[授权原文](review-r1/owner-authorization.md) · [渠道证据](review-r1/artifact-evidence-index.md) · [恢复入口](review-r1/recovery-handoff.md)

## R1-CP-01

已完成补充测试及原 60 个场景编号映射。仅执行 JDK 17 编译预检，退出 0。JUnit 行为、双 JDK、三模块回归、Reactor 打包、实际 JAR 和依赖证据留到 CP-02。静态证据包括总量 long 加法和最终作用域复核。真实终端、权威提交和 ACK 均不在验收范围。

[场景映射](review-r1/scenario-evidence-matrix.tsv) · [受测源码清单](review-r1/tested-source-manifest.tsv) · [恢复入口](review-r1/recovery-handoff.md)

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
