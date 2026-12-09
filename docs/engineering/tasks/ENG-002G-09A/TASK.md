# ENG-002G-09A 正式治理实施任务

## 0. 新会话恢复与执行入口

你是垃圾车载称重系统项目的工程实施代理 Codex。

本次任务仅为 ENG-002G-09 工程关闭与合并后核查持久化，不是软件功能开发任务。

仓库：weeleng/car_weight
正式目标：master-jdk17
批准基线：7cd70dea523303f18acd8b0a19619c7e77974821
任务编号：ENG-002G-09A
任务分支：engineering/eng-002g-09a-closure
任务目录：docs/engineering/tasks/ENG-002G-09A/
审批编号：APR-GOV-009

负责人已经正式批准本任务实施。

必须同时收到以下三份实际签署授权原文：

A：PR #36 合并授权。
B：ENG-002G-09 CLOSED 批准。
C：ENG-002G-09A 正式实施授权。

三份授权必须完整保存，不得用ChatGPT生成的未签署草稿、摘要或重新构造的文本代替。

如果任何一份原文缺失，暂停在CP-000之前，不创建分支、不提交、不推送，报告具体缺失项。

如果当前已经存在任务分支或检查点，先执行恢复核查，不得重复初始化或覆盖已有工程成果。

## 1. 强制读取仓库治理规范

实施前读取：

- AGENTS.md
- docs/engineering/session-recovery.md
- docs/engineering/codex-workflow.md
- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md
- docs/engineering/approvals/APR-GOV-008.md
- docs/engineering/tasks/ENG-002G-09/TASK.md
- docs/engineering/tasks/ENG-002G-09/PROGRESS.md
- docs/engineering/tasks/ENG-002G-09/CHECKPOINT.md
- docs/engineering/tasks/ENG-002G-09/EVIDENCE.md
- docs/engineering/tasks/ENG-002G-09/DELIVERY.md
- docs/engineering/tasks/ENG-002G-09/acceptance-matrix.md
- docs/engineering/tasks/ENG-002G-09/chatgpt-new-session-prompt.md
- docs/engineering/tasks/ENG-002G-09/chatgpt-recovery-handoff.md
- docs/engineering/tasks/ENG-002G-09/authorization-A.md
- docs/engineering/tasks/ENG-002G-09/authorization-B.md
- docs/engineering/tasks/ENG-002G-09/authorization-C.md
- docs/engineering/tasks/ENG-002G-09/SHA256SUMS
- docs/architecture/reviews/architecture-constraint-traceability.md
- docs/architecture/reviews/production-gate-approval-matrix.md

根据仓库实际目录定位其他正式决定台账及历史证据清单，不得凭空假设文件存在。

如仓库规范与本授权存在实质冲突，暂停受影响工作并报告。

## 2. 实时远端核查

必须实际执行并保存结果：

git status --porcelain
git remote -v
git ls-remote origin refs/heads/master-jdk17
git ls-remote origin refs/heads/engineering/eng-002g-09a-closure

核查：

1. 正式远端HEAD必须为7cd70dea523303f18acd8b0a19619c7e77974821。
2. ENG-002G-09A编号未被其他任务占用。
3. APR-GOV-009编号未被占用。
4. 候选分支不存在，或者属于本任务可验证的已有恢复分支。
5. 工作区和暂存区干净。
6. 三份负责人实际授权完整且与任务范围一致。

不得自行修改批准基线，不得自动rebase，不得强制推送。

如发现历史授权来源与归档声明不一致，必须保存发现的证据，报告主控，不得修改历史审批原件或将未经核实的授权升级为真实签署记录。

## 3. 文件白名单

仅允许：

A. 新增：

docs/engineering/approvals/APR-GOV-009.md

B. 新增：

docs/engineering/tasks/ENG-002G-09A/**

C. 局部修改：

docs/engineering/PROJECT_STATUS.md
docs/engineering/TASK_REGISTER.md

除此之外，所有文件禁止修改。

特别禁止：

- 生产源码、测试源码。
- POM、BOM、依赖配置。
- AGENTS.md。
- codex-workflow.md。
- session-recovery.md。
- 历史审批原件。
- ENG-002G-09及其他历史任务归档证据。
- 正式ADR、ACR、DEC、BLOCK及生产门槛定义。
- CI工作流。
- 数据库迁移、设备协议、应用配置。

不得新增运行依赖，不得启动软件开发任务。

## 4. 建议交付文件

在ENG-002G-09A任务目录建立：

TASK.md
PROGRESS.md
CHECKPOINT.md
EVIDENCE.md
DELIVERY.md
authorization-merge.md
authorization-closure.md
authorization-implementation.md
post-merge-verification.md
acceptance-matrix.md
chatgpt-new-session-prompt.md
chatgpt-recovery-handoff.md
codex-new-session-prompt.md
SHA256SUMS

按实际需要新增evidence/目录保存原始命令、GitHub API响应、CI日志、路径清单、Git对象核查和证据校验记录。

授权原文文件只保存实际收到的负责人签署文本。授权来源说明及校验信息可放在独立证据文件中。

不得将执行指令或未签署审批草稿混入授权原文。

## 5. CP-000：基线、授权及任务初始化

完成第1～3节所有核查后，才允许从批准基线创建任务分支。

保存三份授权原文。

建立任务五件套、验收矩阵、恢复提示词及交接材料。

记录：

- 批准基线。
- 实际远端HEAD。
- 任务编号及审批编号。
- 授权来源。
- 允许修改范围。
- 禁止修改范围。
- 历史状态保护要求。
- GOV09A-AC-01～16初始状态。

CP-000不得修改生产或测试源码。

根据仓库规范更新任务进度及检查点。

完成后：

1. git diff --check。
2. 检查全部变更路径。
3. 创建CP-000提交。
4. 推送至批准任务分支。
5. 实际回读远端SHA。
6. 核对本地HEAD、远端HEAD及提交父链。

远端回读不一致时停止，不进入CP-01。

## 6. CP-01：治理关闭与合并后证据持久化

### 6.1 PR #36 独立核查

实际查询GitHub PR、提交、Git Tree及比较结果。

预期：

PR #36：MERGED
Merge SHA：
7cd70dea523303f18acd8b0a19619c7e77974821

第一父：
cf720f442177f31d80a74473ea61a5bdec283b52

第二父：
4fb0377818c0f4a988c59b22a673420581480d8f

Merge Tree及CP-FINAL Tree：
1bca4137d363ba04b45257ff1329b153c4693e1b

原任务提交链：

CP-000：
21d1e59c638ba2c67b21c497896670559ffac019

CP-01：
547cc514ec34ef083ce50eefb8069b12c74f19bb

CP-02：
e15b2ce7d8ed7160324c976ec945937e2c597113

CP-03：
400f28febee6b7c4fd046d2fb8d3c9829615951d

CP-FINAL：
4fb0377818c0f4a988c59b22a673420581480d8f

核查原5个任务提交，合并后新增6个提交（含Merge Commit），85条变更路径：

- 工程文档及证据75条。
- 生产源码5条。
- 新增测试源码5条。

核对原PR路径清单与Base至Merge的Git变更路径一致。

不得仅引用ChatGPT报告作为本次实际核查证据。

### 6.2 CI #22 实际核查

实际读取GitHub Actions：

Run ID：48243096829
Job ID：148094768957

预期：

- event：push。
- head_sha：7cd70dea523303f18acd8b0a19619c7e77974821。
- run_attempt：1。
- status：completed。
- conclusion：success。
- 9个Job步骤全部成功。
- JDK：Eclipse Temurin 21.0.13.1。
- Maven：3.9.12。
- Artifact数量：0。

实际构建命令：

mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true

实际日志应包含BUILD SUCCESS。

保存Run、Job、步骤状态、Artifact查询结果及实际构建日志。

不得保存访问令牌、认证头、临时凭证或其他敏感信息。如日志需脱敏，必须明确记录脱敏范围及原因，不得声称脱敏副本是未经修改的原始日志。

明确本次CI为JDK21跳测构建，不是JDK17回归测试重跑。

### 6.3 历史测试及证据限制

保留ENG-002G-09归档事实：

Microsoft JDK17.0.21.1
Maven3.9.12
历史6套60次测试。
新增5套11次测试。
合计71次。
0失败、0错误、0跳过。

ID-AC-01～19限定验收已获负责人接受。

保留ID-AC-19提交前NOT_RUN快照，另行记录提交后远端验收事实。

ChatGPT主控未独立重跑JDK17测试。

57项新增证据及308项历史证据的完整SHA-256校验为原Codex执行记录，主控未完成全部独立重算。

本任务可通过Git Blob、Git Tree及必要的哈希校验验证历史证据未改变，但不得将历史证据完整性检查表述为历史测试重新执行。

真实独立双会话恢复仍为NOT_RUN。

### 6.4 新增APR-GOV-009

按仓库现有审批格式登记：

- PR #36负责人合并授权。
- ENG-002G-09负责人CLOSED批准。
- ENG-002G-09A负责人正式实施授权。
- 三份实际签署原文路径。
- 各授权的适用范围和限制。
- PR #36合并事实。
- CI #22结果及证据限制。
- 正式基线更新。
- 当前任务及后续任务授权边界。

不得将本次批准扩大为正式DEC批准。

不得擅自补写历史审批原文或倒签审批日期。

### 6.5 更新PROJECT_STATUS.md

仅局部更新：

已核实正式基线：
7cd70dea523303f18acd8b0a19619c7e77974821

ENG-002G-09：
CLOSED，依据APR-GOV-009。

PR #36：
MERGED，记录实际Merge SHA。

CI #22：
SUCCESS，明确JDK21跳测构建。

当前治理任务：
ENG-002G-09A。

ENG-002G-10：
未授权启动。

保留其他任务状态及历史证据限制。

注意区分：本次治理分支中的更新尚待Draft PR审核及合并，不能声称已经进入正式目标树。

### 6.6 更新TASK_REGISTER.md

ENG-002G-09记录：

- 状态CLOSED。
- 原任务基线不改写。
- 原任务分支不改写。
- 原CP-FINAL不改写。
- PR #36 MERGED。
- 实际Merge SHA。
- APR-GOV-009关闭依据。
- 合并后核查报告路径。
- 下一治理任务ENG-002G-09A。

新增ENG-002G-09A任务记录。

按实际检查点状态更新，不得提前标记CLOSED。

其他历史任务记录保持原样。

### 6.7 GOV-REC-01恢复材料

在本任务目录维护：

chatgpt-new-session-prompt.md
chatgpt-recovery-handoff.md
codex-new-session-prompt.md

包含：

- 正式基线。
- 任务分支。
- 已完成检查点。
- 实际远端SHA。
- 三份授权来源及路径。
- 当前任务状态。
- 原任务CLOSED与治理持久化状态的区别。
- CI及证据限制。
- 下一项授权内操作。
- 未批准事项。
- 停止条件。

不得修改session-recovery.md。

不得将恢复文件存在解释为真实独立双会话恢复验收PASS。

### 6.8 CP-01提交及远端回读

完成上述工作后执行文件白名单、差异、历史状态及证据检查。

创建CP-01提交、推送、实际回读远端。

确认父提交为已核实CP-000。

发生异常立即暂停。

## 7. GOV09A-AC-01～16验收矩阵

GOV09A-AC-01：
正式基线、任务编号、审批编号、任务分支及远端状态正确。

GOV09A-AC-02：
PR #36负责人原始合并授权完整归档。

GOV09A-AC-03：
ENG-002G-09 CLOSED负责人原始批准完整归档。

GOV09A-AC-04：
APR-GOV-009及本次实施授权完整、权限边界准确。

GOV09A-AC-05：
实际Merge SHA、双父及Git Tree一致。

GOV09A-AC-06：
原5个任务提交及85条变更路径一致。

GOV09A-AC-07：
CI #22实际Run、Job、最终状态及9个步骤核查一致。

GOV09A-AC-08：
实际JDK、Maven版本、构建命令、跳测事实及0 Artifact正确。

GOV09A-AC-09：
71次归档测试、19项限定验收、ID-AC-19历史快照及证据限制保持。

GOV09A-AC-10：
PROJECT_STATUS.md正确记录正式基线及任务状态。

GOV09A-AC-11：
TASK_REGISTER.md正确记录09 CLOSED、PR #36 MERGED及09A治理任务。

GOV09A-AC-12：
DEC、BLOCK、生产门槛及其他历史任务状态未被越权修改。

GOV09A-AC-13：
GOV-REC-01恢复提示词及交接材料完整、可定位、与实际状态一致。

GOV09A-AC-14：
全部变更符合文件白名单，生产源码、测试源码、POM/BOM及运行依赖零变化。

GOV09A-AC-15：
本次新增证据完整性校验通过，历史审批及归档证据未修改。

GOV09A-AC-16：
CP-000、CP-01、CP-FINAL实际提交、推送及远端回读完成；Draft PR实际创建并核查。

每项验收记录：

- 验收编号。
- 验收方法。
- 实际命令或查询。
- 实际结果。
- 对应证据路径。
- 对应提交或被核查Git对象。
- PASS、FAIL、BLOCKED或NOT_RUN。
- 证据限制。

不得提前填写PASS。

## 8. CP-FINAL：最终治理验收

执行：

git diff --check
git status --porcelain
git diff --name-status 7cd70dea523303f18acd8b0a19619c7e77974821...HEAD
git diff --stat 7cd70dea523303f18acd8b0a19619c7e77974821...HEAD
git log --oneline 7cd70dea523303f18acd8b0a19619c7e77974821..HEAD

逐项检查：

1. 全部变更路径符合白名单。
2. 所有新增文件均有必要性。
3. 三份负责人授权原文完整。
4. APR-GOV-009编号正确。
5. 历史审批原件及历史归档证据Git Blob保持一致。
6. 生产源码、测试源码、POM/BOM及CI配置零修改。
7. 正式DEC、BLOCK及生产门槛文件零修改。
8. PROJECT_STATUS.md和TASK_REGISTER.md无越权状态变更。
9. 任务文件及恢复文件之间无矛盾。
10. 所有内部引用及证据路径有效。
11. 新增证据SHA-256清单完整且实际校验通过。
12. GOV09A-AC-01～15实际完成。

SHA256SUMS不得包含自身，避免自引用。

不得要求在提交内部记录该提交自身最终SHA。使用已存在的前置SHA、Git Blob、明确的提交前快照或外部远端回读记录。

本任务不要求执行JDK17回归测试，不得将未运行测试标记为PASS。

GOV09A-AC-16在提交前必须保持NOT_RUN或待远端验证。

完成CP-FINAL提交并推送，实际回读远端HEAD及父链。

## 9. 创建Draft PR

只有CP-FINAL远端回读通过后，才允许创建Draft PR。

Base：master-jdk17
Head：engineering/eng-002g-09a-closure

建议标题：

ENG-002G-09A: persist ENG-002G-09 closure and post-merge verification

PR描述明确：

- 纯治理任务。
- 负责人关闭批准已归档。
- PR #36合并及CI #22核查已归档。
- 生产源码及测试源码零修改。
- 正式DEC及生产门槛未修改。
- 未重新执行JDK17测试。
- 既有证据限制全部保留。

实际回读：

- PR编号。
- PR URL。
- Base SHA。
- Head SHA。
- Draft状态。
- Open状态。
- Merged=false。
- 自动合并未启用。
- 提交数量。
- 变更路径数量。
- 实际文件清单。
- 远端分支HEAD。

完成上述核查后，才允许在提交后交付报告中记录GOV09A-AC-16实际结果。

保留固定文件中的提交前NOT_RUN快照，不得为了写入自身最终SHA反复制造无意义提交。

如果Draft PR创建权限不足，保存分支及证据，报告实际错误，不得声称PR已经创建。

## 10. 全局状态保护

必须保持：

- DEC-001～018原状态。
- DEC-001～004：4项PENDING。
- AUTH-D01～12：12项PENDING。
- IDEM-D01～14：14项PENDING。
- TX-D01～18：18项PENDING。
- 合计48项PENDING。
- HTTP-06待联合审批。
- FINAL-R01～08原OPEN/PENDING状态。
- BLOCK-001～007继续有效。
- L3～L7原NOT_RUN状态。
- 历史EVIDENCE_PARTIAL、BLOCKED、NOT_RUN。
- 真实独立双会话恢复NOT_RUN。
- 真实终端联调未验收。
- 正式数据库幂等未验收。
- T1/T2权威事务未验收。
- 权威回执与设备释放未验收。

不批准正式ADR/ACR冻结、正式协议冻结、设备身份发行、认证授权、生产实施或生产准入。

不得自动启动ENG-002G-10。

## 11. 停止条件

出现以下任一情况立即停止受影响工作：

- 正式基线漂移。
- 授权原文缺失或来源不明。
- 授权冲突。
- 任务编号或审批编号冲突。
- 分支冲突。
- 文件范围扩大。
- 历史证据或审批原件发生变化。
- PR #36 Git对象不一致。
- CI #22实际证据与预期不一致。
- 证据缺失或哈希不一致。
- 远端回读失败。
- 其他影响工程可信性的异常。

保存可恢复证据，报告具体异常、受影响检查点及下一步需要的负责人决定。

不得擅自修复历史记录、扩大授权或降低验收标准。

## 12. 最终交付报告

报告开头必须为：

## 0. 新会话恢复提示词

提供完整可复制恢复提示词。

随后报告：

1. ENG-002G-09A实际任务状态。
2. 三份授权原文及APR-GOV-009路径。
3. 正式基线及实际远端HEAD。
4. CP-000、CP-01、CP-FINAL实际SHA。
5. 提交数量及变更路径数量。
6. 完整变更路径分类。
7. GOV09A-AC-01～16实际验收结果。
8. PR #36合并后核查结论。
9. CI #22实际证据及限制。
10. 历史测试、历史证据及正式状态保护结果。
11. PROJECT_STATUS.md和TASK_REGISTER.md更新情况。
12. GOV-REC-01恢复材料。
13. 新增证据哈希校验结果。
14. Draft PR编号、URL、Base、Head及实际状态。
15. 工作区及暂存区状态。
16. 所有未完成事项、证据限制和异常。

使用固定提交SHA的GitHub文件链接，不仅使用可变分支链接。

最终状态为REVIEW_PENDING，等待ChatGPT工程主控独立审核。

禁止Ready for Review。
禁止自动合并。
禁止PR合并。
禁止自行批准ENG-002G-09A CLOSED。
禁止启动ENG-002G-10。

完成交付后立即暂停。
## 本次收到的负责人签署原文

[A 合并](authorization-merge.md) · [B 关闭](authorization-closure.md) · [C 治理实施](authorization-implementation.md)
