# GOV-CLOSE-011 限定关闭及合并后治理持久化

## GC-00

正式仓库 weeleng/car_weight，目标 master-jdk17，治理分支 governance/gov-close-011。仅为 ENG-002G-11 合并后历史补录，归档于原任务 closure 目录。父级任务经负责人批准 CLOSED。本治理任务处于实施阶段。无生产或技术决定授权。

缺少 AUTH-01-B 导致的原 BLOCKED_AUTH_SOURCE 由完整可见的 AUTH-04 新授权解除。AUTH-01-A、AUTH-02、AUTH-03 已实际读取。AUTH-01 仍 PARTIAL，AUTH-01-B 为 SOURCE_NOT_FULLY_RECOVERED。原文逐字节一致性 NOT_VERIFIED，原会话和消息元数据 UNKNOWN。下一检查点归档 [批准来源与全文](owner-approvals.md) 和 [合并后证据](post-merge-verification.md)。

git status --short --branch、git fetch origin master-jdk17、git ls-remote origin refs/heads/master-jdk17 refs/heads/governance/gov-close-011、git show、git ls-tree 及 gh api 查询成功。编号在固定树无匹配（git grep 退出 1），本地和远端均无候选分支，GitHub 同 head PR 数为 0。创建前工作区、暂存区及未跟踪文件检查清洁。原 8 条路径存在，以下 4 条归档路径在 Base 不存在。GitHub Merge 双父及 Tree、CI Run 48720182972 和 Job 149764405702 已回读，completed / success，九个可见步骤均 success。

Base 为 9cce7f4b5cde32425614faa7908ffc964a8a2fc6，Tree 为 309ebc9a16439ad6d6766718e4dfc0593a6338cb。Merge 第一父 fcafe5c318fad4b8142e2f815ea7514a06072b2a，第二父 9f338e0c4300cdc485e8ed37f862f3735d3ea05b。

### 精确白名单及 GC-00 基线对象

```text
100644 blob 4cbc784e77f3925e76cc2d50681ac86c15e32eec	docs/engineering/PROJECT_STATUS.md
100644 blob 1568c36d71050dfb1326b7c9cadb40aed443a361	docs/engineering/TASK_REGISTER.md
100644 blob c96046a899e06e56a07ea2bebaadbdad19d36de8	docs/engineering/tasks/ENG-002G-11/CHECKPOINT.md
100644 blob 3b0a6858e260ccbedf70297cf396bcaaed600873	docs/engineering/tasks/ENG-002G-11/DELIVERY.md
100644 blob 687dc0524e235c4db5d6210c66ac3e58177295a4	docs/engineering/tasks/ENG-002G-11/EVIDENCE.md
100644 blob edc299c2c82f148e2191c5772b1f5d9e433dc197	docs/engineering/tasks/ENG-002G-11/PROGRESS.md
100644 blob 3896a039057a624e98a2815f75982a3b9d64c829	docs/engineering/tasks/ENG-002G-11/chatgpt-recovery-handoff.md
100644 blob 4bf54fb9fbfa7b2ed84e76d6439f82cdd067ef7c	docs/engineering/tasks/ENG-002G-11/review-r1/recovery-handoff.md
--- 以下为允许新增路径 ---
docs/engineering/tasks/ENG-002G-11/closure/owner-approvals.md
docs/engineering/tasks/ENG-002G-11/closure/post-merge-verification.md
docs/engineering/tasks/ENG-002G-11/closure/governance-closeout.md
docs/engineering/tasks/ENG-002G-11/closure/SHA256SUMS
```

五个检查点依次为 GC-00、GC-01、GC-02、GC-03、GC-FINAL。按 GOV-REC-01 从正式目标、治理分支及检查点 Git 对象恢复。发现授权、基线、范围或证据冲突时暂停。ChatGPT 工程主控负责独立审核，Codex 执行已授权治理步骤，项目负责人保留审批权。最终交付 Draft PR 后暂停。

## GC-01

归档 AUTH-01-A、02、03、04、05 正文及两类来源缺口。新增 PMR 与历史 POST-AC 汇总分列。

## GC-02

追加父任务关闭、PR #41 与 CI 事实，更新两个汇总索引及六份既有任务文件的恢复记录。原始快照保留。

## GC-03

git ls-tree -rz 对比固定 Base、各检查点及待提交索引的白名单外完整路径、mode、type、Blob；六份历史任务文档检查原字节前缀，TASK_REGISTER 检查其他任务行逐行一致。git diff --name-status 检查各阶段增改范围。原固定 R1 最终提交 9f338e0c4300cdc485e8ed37f862f3735d3ea05b 使用 git archive 独立提取，sha256sum -c SHA256SUMS 复算 14/14。原 R1 摘要清单继续适用于固定旧版本，本次新版 recovery-handoff 纳入 closure/SHA256SUMS。

静态恢复读取固定 Base、实际治理分支、当前 Git 检查点、批准正文、合并后证据和本文件的角色及停止条件。真实新 ChatGPT 会话恢复 NOT_RUN。未重新运行软件测试或全量私有证据复算。

## GC-FINAL

交付状态 REVIEW_PENDING。远端 Commit、Tree、最终 PR 与 GC-AC-13 由提交后 GitHub 回读确认。主控独立审核待执行，负责人保留验收与合并权。此治理同步按现有授权停止，后续无需递归治理。

### 检查点父链

以下为已完成的前四个检查点，字段为 Commit、Parent、Tree。最终对象与草稿 PR 见提交后交付报告。
```text
60e2813c22609854f93bfde6c42c4b8b1105298d 9cce7f4b5cde32425614faa7908ffc964a8a2fc6 1d71a08445b65f522461f13e7c4661837a797f27 docs(GOV-CLOSE-011): GC-00 verify authority and merge baseline
f678c9e629c02463f5df37f861bfa65a540aa927 60e2813c22609854f93bfde6c42c4b8b1105298d 7deb5868b15f52953e17c9be464154c6e48678e8 docs(GOV-CLOSE-011): GC-01 archive approvals and post-merge facts
e2e718f53b89cacfd902a8091314ecb7b48b8bf2 f678c9e629c02463f5df37f861bfa65a540aa927 560a30e039dbc3912aee20e96de0df9bb8bd0105 docs(GOV-CLOSE-011): GC-02 append closure and recovery indexes
2fd40681e0fad7e6ca330ba01d17608a802dd347 e2e718f53b89cacfd902a8091314ecb7b48b8bf2 fc6ded49f05bd8b3478e991e445d0295d64a0a17 docs(GOV-CLOSE-011): GC-03 verify scope history and evidence digests
```

### GC-AC-01～14

执行主体为 Codex。固定正式基线 9cce7f4b5cde32425614faa7908ffc964a8a2fc6。候选治理范围用本提交的 Git 对象复核。命令及限制见 GC-00、GC-03 与 [PMR](post-merge-verification.md)。

| 编号 | 判定 | 实际证据和限制 |
|---|---|---|
| GC-AC-01 | PASS | git ls-remote、git show 与 PR #41 API 对照正式目标及 Merge。 |
| GC-AC-02 | PASS_WITH_LIMITATIONS | 完整可见 AUTH-02 经主控转交，批准范围和固定对象匹配。源消息元数据 UNKNOWN，字节级 NOT_VERIFIED。 |
| GC-AC-03 | PASS_WITH_LIMITATIONS | AUTH-01-A、02、03、04、05 范围核对一致；历史 AUTH-01-B 和 POST-AC 仍 PARTIAL，当前独立实施及归档授权有效。 |
| GC-AC-04 | PASS | git diff --name-status 逐检查点及累计校验，12 条批准路径。 |
| GC-AC-05 | PASS | git ls-tree -rz 对比全树保护对象；六份追加记录原字节前缀不变。 |
| GC-AC-06 | PASS | TASK_REGISTER 父任务 CLOSED，其他原任务行一致。 |
| GC-AC-07 | PASS | PROJECT_STATUS 指向 PR #41 和固定 Merge。 |
| GC-AC-08 | PASS | Run/Job API 与固定 workflow 对照，JDK 21 跳测构建。 |
| GC-AC-09 | PASS_WITH_LIMITATIONS | 原始测试、OBS/RR 和来源清单保持，历史逐项材料仍缺，参见 PMR。 |
| GC-AC-10 | PASS | Git 全树白名单外对象相同，生产门槛及正式决定保护。 |
| GC-AC-11 | PASS | sha256sum -c closure/SHA256SUMS，11 条。原 R1 固定记录另复算 14 条。 |
| GC-AC-12 | PASS_WITH_LIMITATIONS | 静态入口恢复核查通过；真实新 ChatGPT 会话 NOT_RUN。 |
| GC-AC-13 | PENDING（提交前快照） | 仅在最终远端回读及 Draft 创建后，由实际 GitHub 对象记录。 |
| GC-AC-14 | PASS（提交前范围） | 当前治理工作仅本地提交，最终草稿仍须回读 Open / Draft / Unmerged。 |
