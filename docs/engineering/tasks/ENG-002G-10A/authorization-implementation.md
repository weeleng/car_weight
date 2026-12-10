持续执行 GOV-REC-01。

# 1. 任务定义

## 1.1 任务名称

ENG-002G-10A：工程关闭与合并后核查持久化。

## 1.2 任务性质

独立工程治理任务，不属于软件功能开发。

本任务用于将 ENG-002G-10 已获批准的限定验收、PR 合并、合并后独立核查及正式关闭结果持久化到 GitHub。

## 1.3 任务目标

完成以下八项治理成果：

1. 负责人批准原文及来源归档。
2. PR #38 合并后核查持久化。
3. CI 最终结果及实际覆盖范围归档。
4. 补充验证证据处理决定归档。
5. AUTH-B12 提交后核查追加记录。
6. ENG-002G-10 CLOSED 状态登记。
7. 全局工程台账更新及历史保护。
8. 可从 GitHub 固定 SHA 恢复的新会话交接。

# 2. 授权来源与原文保护

必须区分并归档以下三项负责人批准：

- ENG-002G-10 限定工程验收及 PR #38 合并批准。
- ENG-002G-10 正式关闭审批。
- ENG-002G-10A 限定实施批准。

负责人要求跳过 eng-002g-10-rv-evidence.tar.gz 独立验证的决定，已纳入正式限定验收批准，须完整保留。

负责人批准原文应以实际取得的原始内容归档。

本实施指令不能替代负责人批准原文。

如果 Codex 当前会话未获得上述批准原文，应在 CP-000 暂停并明确请求缺失原文，不得根据摘要自行重构并标记为 ORIGINAL。

不得伪造批准时间、签署人、会话编号或原始来源。

对于实际无法取得的精确批准时间，应标记为 UNKNOWN；归档时间应单独记录。

ChatGPT 主控核查结论也应区分：

- 主控实际提供的原文；
- Codex 独立重新核查的事实；
- 根据已有材料整理的摘要。

不得将 Codex 自行核查的结果冒充 ChatGPT 独立核查原件。

# 3. 文件变更白名单

本任务仅允许修改或新增以下路径。

## 3.1 允许修改

- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md

仅修改与 ENG-002G-10 关闭、ENG-002G-10A 交付及当前恢复入口直接相关的内容。

## 3.2 允许新增

- docs/engineering/approvals/APR-GOV-011.md
- docs/engineering/tasks/ENG-002G-10/closure-review.md
- docs/engineering/tasks/ENG-002G-10/post-merge-verification.md
- docs/engineering/tasks/ENG-002G-10A/**

## 3.3 禁止修改

- 所有生产源码。
- 所有测试源码。
- 所有 Maven POM 和 BOM。
- CI 工作流。
- 数据库脚本及迁移文件。
- 正式架构及协议契约。
- 历史审批原件。
- 历史任务原始测试证据。
- ENG-002G-10 原始 acceptance-matrix.md。
- ENG-002G-10 原始 SHA256SUMS。
- ENG-002G-10 原始 CHECKPOINT、EVIDENCE、DELIVERY 和测试日志。
- 与本任务无关的历史任务及其状态。

禁止通过重命名、删除、移动文件等方式规避白名单。

发现确有必要修改白名单之外的文件时，立即暂停并提交主控审核，不得自行扩大范围。

# 4. 固定事实与证据口径

## 4.1 PR #38 合并事实

- PR：38
- State：CLOSED / MERGED
- Merge SHA：473dce02342b2304f702852e3acefac96d516fa4
- First Parent：88b7a0bd07338531b029be3aad65d414d7c799cc
- Second Parent：cf122218458a612e2b265c10c16001041b49f0dd
- Merge Tree：56a7c9a8d0624ec193962bf0c90ce8892b07ee71
- Task Commits：9
- Changed Paths：115
- Added Paths：111
- Modified Paths：4
- Software Changed Paths：30
- Out-of-scope Paths：0

原任务分支保留。

原 Base 至 Merge Commit 为10个新增提交，其中9个为任务提交，1个为 Merge Commit。

原 CP-FINAL 至 Merge Commit 的文件差异为0。

合并时间：2026-12-10 10:21:32 Asia/Shanghai。

以上是主控前序核查结果，实施时必须实际回读 GitHub，不得直接将预期值写为本轮实际结果。

## 4.2 CI 最终结果

- Workflow：Java CI with Maven
- Run ID：48455817084
- Job ID：148843491871
- Head SHA：473dce02342b2304f702852e3acefac96d516fa4
- Status：completed
- Conclusion：success
- JDK：Eclipse Temurin 21.0.13.1
- Maven：3.9.12
- Steps：9 SUCCESS
- Artifact：0

实际 Maven 命令：

```bash
mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true
```

CI 仅证明 JDK21 Reactor 跳测打包成功。

不得将其登记为实际执行 JUnit、JDK17 测试、生产认证、生产装配或端到端验证成功。

Codex 合并交接时的 IN_PROGRESS 与主控后续核查的 SUCCESS 分别保留，明确记录时间顺序。

## 4.3 原归档测试

原归档测试执行：

- JDK17 认证组件：12次。
- JDK21 认证组件：12次。
- JDK17 sanitation-common：54次。
- JDK17 sanitation-http-codec：17次。
- 合计：95次。

原 SHA256SUMS 共67项，ChatGPT 工程主控前序已实际独立复算67项，全部匹配。

该摘要校验属于归档文件完整性核查，不等于主控重新执行95次测试。

## 4.4 补充验证

Codex 报告在固定 CP-FINAL 上补充执行95次测试，全部通过。

该补充执行与原95次执行分别登记，不得混为一次测试记录。

补充证据：

- SHA256SUMS：72项。
- JUnit XML：19份。
- 历史被测 Tree：3个。
- 补充测试：95次。
- 生产 class：26个，报告均为 major 61。
- 补充归档：eng-002g-10-rv-evidence.tar.gz。
- 归档报告 SHA-256：acbc0042e99621ec309cf9ce4fc9e2bbc9d1386efe64e77e2afa3f8226ae2ef1。
- 清单报告 SHA-256：f25a3f73be31d36464a5fa8532379b3efb5c8c9deb09452a61e9e6432c69cab5。

负责人已明确批准跳过补充证据包的主控独立读取及复算。

因此补充证据统一保留 Codex REPORTED 属性。

不得将其提升为 ChatGPT INDEPENDENTLY_VERIFIED。

不得要求再次执行已获豁免的补充证据包验证。

## 4.5 历史 Tree 缺口

三个历史被测 Tree：

- JDK17：5611e403e5e74554f83c3d48ecc9ac15bf6bea38
- JDK21：8d0c656b51634bd36b36d2a3bb26f9fb1fac4cf6
- Regression：02eadb0172c7d752facc4e96282d90fd1d33c707

主控前序 GitHub API 查询均返回 HTTP 404。

Codex 后续报告三个对象均从本地 Git 对象库恢复，且与固定 CP-FINAL 的非文档文件一致。

历史 GitHub API 404 记录必须保留。

本地恢复结论按 Codex REPORTED 归档，不得写为主控独立核实。

## 4.6 AUTH-B12

原 acceptance-matrix.md 中 AUTH-B12 为：

NOT_RUN（提交前快照）。

必须保持原文件及原状态。

在新增 post-merge-verification.md 中单独追加：

- 提交后 CP-FINAL 实际回读；
- Draft PR #38 实际回读；
- Merge Commit 实际回读；
- 合并后主控核查结果。

追加记录不得追溯修改历史快照。

# 5. CP-000：开工核查与授权归档

## 5.1 实时核查

实际查询：

- master-jdk17 HEAD 及 Tree。
- PR #38。
- 原任务分支。
- 候选任务分支。
- APR-GOV-011 是否存在。
- ENG-002G-10A 任务目录是否存在。
- 开放 PR 和其他相关分支是否存在任务或审批编号冲突。
- 当前工作区及暂存区状态。

主控本轮已实际确认：

- 正式目标 SHA 与批准一致。
- 正式目标 Tree 与批准一致。
- PR #38 已合并。
- 候选任务分支查询返回404。
- 正式目标中 APR-GOV-011.md 查询返回404。
- 正式目标中 ENG-002G-10A 目录查询返回404。

上述结果不替代 Codex 开工实时核查。

## 5.2 创建任务分支

在基线及授权核查通过后，从固定 Base 创建：

engineering/eng-002g-10a-closure

禁止从其他本地分支或未核实的 HEAD 创建。

不得覆盖现有远端分支。

## 5.3 初始文件

至少创建：

- TASK.md
- authorization-owner.md
- authorization-implementation.md
- CHECKPOINT.md
- PROGRESS.md
- EVIDENCE.md
- acceptance-matrix.md
- evidence/preflight.txt
- evidence/authorization-source.txt

在授权原文归档中清楚区分三项负责人批准。

## 5.4 检查点交付

提交并推送 CP-000。

实际回读远端提交 SHA，确认与本地一致。

记录下一检查点 CP-01。

# 6. CP-01：合并后核查持久化

实际从 GitHub 回读：

1. PR #38 原始元数据。
2. Merge Commit 及双父。
3. Merge Tree。
4. 原任务9个提交。
5. PR 115条变更路径。
6. 原 Base 至 Merge Commit 比较结果。
7. 原 CP-FINAL 至 Merge Commit 比较结果。
8. CI Run 及 Job 元数据。
9. CI 实际日志、Maven 命令、工具链、步骤和 Artifact。

至少生成：

- evidence/pr-38.json
- evidence/merge-commit.json
- evidence/merge-tree.txt
- evidence/task-commits.txt
- evidence/changed-paths.txt
- evidence/tree-equivalence.txt
- evidence/ci-run.json
- evidence/ci-jobs.json
- evidence/ci-log-excerpt.txt
- evidence/ci-artifacts.json

原始响应与提取摘要应明确区分。

在 ENG-002G-10 下新增 post-merge-verification.md。

包含 ChatGPT 前序独立核查结论及 Codex 本轮重新核查结果，并标明各自来源。

完成 CP-01 提交、推送和远端回读。

# 7. CP-02：工程关闭及证据边界

## 7.1 关闭审批记录

新增：

docs/engineering/approvals/APR-GOV-011.md

内容至少包含：

- ENG-002G-10 限定工程验收及合并批准。
- ENG-002G-10 正式关闭批准。
- ENG-002G-10A 限定实施批准。
- 负责人原文引用。
- 固定正式基线。
- 授权范围及禁止事项。
- 原始证据与补充证据处理决定。

## 7.2 父任务关闭记录

新增：

docs/engineering/tasks/ENG-002G-10/closure-review.md

明确：

- ENG-002G-10：CLOSED。
- PR #38：MERGED。
- 合并后独立核查：PASS，限定范围。
- CI：SUCCESS，仅跳测构建。
- 生产实施：未批准。
- 补充证据：REPORTED。
- 历史缺口：继续保留。

## 7.3 证据等级保护

生成：

- evidence/evidence-classification.md
- evidence/supplemental-verification-disposition.md
- evidence/auth-b12-append-only-review.md

不得覆盖历史证据。

完成 CP-02 提交、推送和远端回读。

# 8. CP-03：全局台账与历史保护

## 8.1 更新 PROJECT_STATUS.md

准确反映：

- ENG-002G-10 已获负责人 CLOSED 批准。
- PR #38 已合并。
- ENG-002G-10A 为当前治理任务。
- 本次关闭持久化待独立审核及合并。
- 下一阶段软件开发尚未授权。

不得将尚未合并的 ENG-002G-10A 记录为已进入正式目标树。

## 8.2 更新 TASK_REGISTER.md

仅更新 ENG-002G-10 对应条目，并新增 ENG-002G-10A 条目。

ENG-002G-10 条目应包含：

- CLOSED。
- 原任务 Head。
- PR #38 MERGED。
- Merge SHA。
- APR-GOV-011。
- 合并后核查链接。
- 限定工程关闭说明。
- 后续治理任务 ENG-002G-10A。

ENG-002G-10A 条目应准确反映实际阶段，不得提前登记 CLOSED。

## 8.3 历史保护

对固定 Base 与当前任务树进行差异核查。

确认：

- 白名单外路径数为0。
- 非文档变更数为0。
- 原始 AUTH-B12 文件 Blob SHA 不变。
- 原67项 SHA256SUMS 清单及其文件内容不变。
- 正式技术决定文件 Blob SHA 不变。
- 生产门槛文件 Blob SHA 不变。
- 历史任务状态未被顺带修改。
- ENG-002G-09A 历史授权原件缺口保留。

对于正式技术决定、开放差异和生产阻断的数量，应以固定基线实际读取为准，不得只复制历史统计。

生成：

- evidence/history-protection.txt
- evidence/protected-blob-comparison.txt
- evidence/whitelist-check.txt
- evidence/non-document-diff.txt

完成 CP-03 提交、推送及远端回读。

# 9. CP-FINAL：最终验收与恢复交接

## 9.1 最终交付文件

至少包含：

- TASK.md
- CHECKPOINT.md
- PROGRESS.md
- EVIDENCE.md
- DELIVERY.md
- authorization-owner.md
- authorization-implementation.md
- acceptance-matrix.md
- recovery-instruction.md
- chatgpt-recovery-handoff.md
- evidence/
- SHA256SUMS

所有重要实施指令及恢复交接文件必须在开头包含第0节新会话恢复提示词，并明确三方职责边界。

## 9.2 SHA-256 证据清单

对归档证据及固定审批原文生成 SHA256SUMS。

执行：

```bash
sha256sum -c SHA256SUMS
```

保存实际退出码、文件数量和校验结果。

清单不得包含自身。

对于持续变化的检查点文件、提交后回读结果等，应明确摘要覆盖边界，避免自引用或在提交后产生无法验证的循环依赖。

## 9.3 最终文件范围核查

确认：

- 所有新增及修改路径均属于批准白名单。
- 非文档变更为0。
- 无未授权删除或重命名。
- 无历史原件覆盖。
- 无正式技术决定变更。
- 工作区及暂存区符合提交要求。

本任务不要求重新执行95次 JUnit 测试。

未执行的软件测试应如实记录为不适用或未执行，不得登记为本任务测试通过。

## 9.4 最终提交及 Draft PR

完成 CP-FINAL 提交并推送。

实际查询远端任务分支 HEAD。

创建 Draft PR：

- Base：master-jdk17
- Head：engineering/eng-002g-10a-closure
- Draft：true

PR 标题建议：

ENG-002G-10A: persist closure and post-merge verification

PR 描述必须明确：

- 本任务仅治理文档。
- ENG-002G-10 已获负责人关闭批准。
- 本任务自身尚未获得验收、合并及关闭批准。
- 不涉及软件开发或正式技术决定。
- 原95次测试与补充95次测试分别保留。
- 补充证据保持 REPORTED。
- 原 AUTH-B12 NOT_RUN 快照保持不变。

创建后实际回读：

- PR 编号。
- PR URL。
- Draft 状态。
- Base SHA。
- Head SHA。
- 提交数量。
- 变更路径数量。
- Ahead / Behind。
- 远端分支 HEAD。
- 实际 Git Tree。

禁止在提交前预填尚未产生的最终 SHA 或 PR 编号。

# 10. GOV-AC-01～16 验收矩阵

逐项记录实际证据、执行命令、结果及证据位置。

| 编号 | 验收条件 |
|---|---|
| GOV-AC-01 | 固定起始基线、目标及任务分支核查一致 |
| GOV-AC-02 | 三项负责人批准原文及来源完整归档 |
| GOV-AC-03 | PR #38 CLOSED / MERGED 独立回读 |
| GOV-AC-04 | Merge SHA、双父及 Tree 一致 |
| GOV-AC-05 | 9个任务提交及115条变更路径一致 |
| GOV-AC-06 | CI Run、Job、工具链及实际 Maven 命令核查 |
| GOV-AC-07 | CI 跳测及零 Artifact 边界正确 |
| GOV-AC-08 | 原95次与补充95次测试分别保留 |
| GOV-AC-09 | 补充证据 REPORTED 及负责人豁免正确 |
| GOV-AC-10 | 原 AUTH-B12 快照保持，后续核查追加 |
| GOV-AC-11 | ENG-002G-10 CLOSED 登记正确 |
| GOV-AC-12 | 历史任务及证据等级保持 |
| GOV-AC-13 | 正式技术决定及生产阻断保护 |
| GOV-AC-14 | 白名单、证据摘要及非文档零变更 |
| GOV-AC-15 | GOV-REC-01 恢复交接完整 |
| GOV-AC-16 | CP-FINAL、远端分支及 Draft PR 实际回读 |

GOV-AC-16 在最终提交前不得登记 PASS。

允许在提交前矩阵中记录 NOT_RUN（等待提交后回读），并在 Draft PR 创建后的实际回读报告、PR 交接说明或其他已授权交付记录中追加结果。

不得为写入自身最终提交 SHA 而无限追加提交。

若任何验收项无法完成，应记录实际 FAIL、BLOCKED、NOT_RUN 或 EVIDENCE_PARTIAL，不得强行生成16 PASS。

Codex 验收属于实施代理自检，不能替代 ChatGPT 主控独立验收。

# 11. GOV-REC-01 持久化要求

每个检查点完成后必须：

1. 保存本阶段授权、实际执行及证据。
2. 更新 CHECKPOINT、PROGRESS、EVIDENCE。
3. 提交并推送。
4. 实际回读远端 SHA。
5. 记录上一检查点及下一检查点。
6. 确认未发生基线漂移及授权冲突。
7. 保证新会话能够从 GitHub 固定提交恢复。

恢复提示词必须包含：

- ChatGPT、Codex、项目负责人职责边界。
- Repository、Target、Task Branch。
- 固定 Base SHA。
- 最新实际检查点 SHA。
- 当前任务状态。
- 实际 PR 编号及 URL（如已创建）。
- 授权文件入口。
- 证据文件入口。
- 当前未完成事项。
- 下一步操作。
- 禁止事项及停止条件。

未实际执行真实独立双会话恢复时，不得宣称该验证已通过。

# 12. 最终交付报告格式

最终输出必须包含：

## 0. 新会话恢复提示词

明确三方职责及固定恢复锚点。

## 1. 实际执行摘要

说明任务完成情况及当前状态。

## 2. GitHub 实际远端结果

列出 Base、Head、Tree、PR、提交数、变更路径数及分支关系。

## 3. 检查点结果

列出 CP-000、CP-01、CP-02、CP-03、CP-FINAL 的实际远端 SHA。

## 4. GOV-AC-01～16 验收结果

逐项列出结果及证据入口。

## 5. 文件白名单及历史保护

列出实际路径数量、非文档变更及保护核查结果。

## 6. 证据完整性

列出 SHA256SUMS 实际校验数量、退出码和证据边界。

## 7. 恢复交接入口

提供固定 SHA 的 GitHub 文件链接，不得仅提供本地工作区路径。

## 8. 未完成事项与停止状态

如实说明全部缺口、限制及后续待批准事项。

# 13. 停止条件

发生以下任一情况，立即暂停：

- 正式目标基线漂移。
- 任务分支冲突。
- 审批编号冲突。
- 负责人原文缺失或授权冲突。
- 白名单外文件变更。
- 历史证据被覆盖。
- 正式技术决定被修改。
- 生产阻断状态被修改。
- GitHub 证据与批准内容不一致。
- 无法完成必要的远端回读。

正常完成 CP-FINAL、推送、Draft PR 创建及实际回读后，也必须停止。

最终任务状态：

ENG-002G-10A = REVIEW_PENDING。

不得：

- 将 Draft PR 转为 Ready for Review。
- 启用自动合并。
- 合并 PR。
- 直接修改 master-jdk17。
- 将 ENG-002G-10A 登记 CLOSED。
- 启动下一阶段软件开发。
- 批准正式技术决定。
- 解除生产阻断。

等待 ChatGPT 工程主控独立审核及项目负责人后续批准。

持续执行 GOV-REC-01。