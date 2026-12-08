# ENG-002G-05A
# ENG-002G-05 最小治理关闭、合并后核查持久化及 DEC-001 审批交接

## 0. 负责人正式授权

项目负责人已明确批准：

作为项目负责人，我正式批准 ENG-002G-05 工程任务关闭（CLOSED），批准基线 0a951a00a2541432fba01a3edeb1d4cdfb5ef252，接受 PR #29 合并及合并后独立核查结果，接受 CP-00、CP-01～05、CP-FINAL、CP-FINAL-A 的受限工程验收及114条 SHA-256 归档复算证据。批准 FINAL-REVIEW-R01 文档修复关闭。接受合并前后 CI NOT_RUN 和真实双会话恢复 NOT_RUN 的限制，历史证据等级及未运行项保持不变。8项契约差异继续开放，48项指定技术决策继续 PENDING，BLOCK-001～007 保持。不批准 ADR、ACR、DEC、正式协议冻结或生产实施。请生成最小治理关闭持久化 Codex 指令，并准备 DEC-001 专项技术审批。

本次授权范围：

1. 持久化上述负责人关闭批准。
2. 持久化 PR #29 合并后独立核查证据。
3. 更新 ENG-002G-05 正式工程台账为 CLOSED。
4. 登记 FINAL-REVIEW-R01 文档修复关闭。
5. 保留全部历史证据等级、未验证事项和生产阻断。
6. 整理 DEC-001 专项审批的已有输入、依赖、证据缺口及后续任务建议。
7. 创建独立治理任务分支及 Draft PR，等待主控审核。

本次不授权：

- DEC-001 或其他 DEC 正式批准。
- ADR 或 ACR 正式批准。
- 正式协议冻结。
- 正式业务代码开发。
- 固件开发。
- 正式数据库迁移。
- 生产配置修改。
- 解除任何 BLOCK。
- 自动合并本次治理 PR。
- 自动启动后续技术实施任务。

---

## 1. 任务及仓库基线

仓库：

weeleng/car_weight

正式目标分支：

master-jdk17

批准基线及预期远端 HEAD：

0a951a00a2541432fba01a3edeb1d4cdfb5ef252

建议任务编号：

ENG-002G-05A

建议任务名称：

ENG-002G-05 最小治理关闭与 DEC-001 专项审批交接

建议任务分支：

engineering/eng-002g-05a-closure

建议审批编号：

APR-GOV-005

上述任务及审批编号必须先核查实际台账和目录。

如已存在相同编号、同名任务或未完成治理分支，停止创建并报告，不得重复创建或覆盖。

已关闭的父任务：

ENG-002G-05

原任务分支：

engineering/eng-002g-05-http-ingest

原任务最终 HEAD：

96f1723cf783ed2c6f98938bfab0259acc093b47

原 PR：

https://github.com/weeleng/car_weight/pull/29

合并前正式目标：

93e9b988a9c566c9ac76aa07a8e73cd9b19e1283

实际 Merge Commit：

0a951a00a2541432fba01a3edeb1d4cdfb5ef252

Merge Tree：

a5921ad6bafe317ada2671d32c038291a7cd7583

预期 Merge Commit 父节点：

第一父节点：

93e9b988a9c566c9ac76aa07a8e73cd9b19e1283

第二父节点：

96f1723cf783ed2c6f98938bfab0259acc093b47

开工前必须实际核查：

- 本地工作目录及 Git remote。
- 工作区、暂存区及未知文件。
- 正式目标远端 HEAD。
- 原任务分支远端 HEAD。
- PR #29 实际状态。
- Merge Commit 实际对象。
- 工程台账和审批编号。
- 新任务分支是否已经存在。

基线漂移或工作区存在未知修改时，立即暂停。

禁止 reset、force push、擅自清理文件或直接向正式目标分支提交。

---

## 2. 必须阅读的治理文件

读取实际仓库中的：

- AGENTS.md 及适用的子目录 AGENTS.md。
- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md
- docs/engineering/codex-workflow.md
- docs/engineering/session-recovery.md
- docs/engineering/tasks/README.md
- docs/engineering/validation-matrix.md
- docs/architecture/README.md
- docs/architecture/standards/technology-baseline.md
- docs/architecture/reviews/open-decision-register.md
- docs/architecture/reviews/production-gate-approval-matrix.md

阅读既有治理关闭任务：

- ENG-GOV-001A。
- ENG-002G-03A。
- ENG-002G-04 的取消及交接记录。
- APR-GOV-001～004 或实际存在的相关审批文件。

优先复用现有审批记录、任务关闭和交接格式。

不得修改正式项目治理规范。

---

## 3. CP-000：授权归档与开工检查点

按仓库既有持久化规则建立新任务。

建议目录：

docs/engineering/tasks/ENG-002G-05A/

保存：

- TASK.md
- CHECKPOINT.md
- PROGRESS.md
- EVIDENCE.md
- DELIVERY.md

TASK.md 必须保存完整负责人授权及本次执行指令。

建立 CP-000，记录：

- 正式目标实际 SHA。
- 原任务及 PR 状态。
- 新任务编号。
- 审批编号核查。
- 工作区状态。
- 本次允许及禁止的操作。
- 当前正式技术状态。

按现有规则提交、推送并远端回读初始检查点。

不得跳过正式任务持久化要求。

---

## 4. CP-FINAL：PR #29 合并后核查

本任务只设置 CP-000 和 CP-FINAL 两个主要检查点。

不再拆分大量治理子阶段。

### 4.1 合并状态核查

必须实际查询：

- PR #29 是否 CLOSED / MERGED。
- Merge SHA。
- 合并时间。
- 合并前 Base 和 Head。
- Merge Commit 两个父节点。
- Merge Commit 是否位于当前正式目标历史中。
- 正式目标实际 HEAD。
- 原任务最终 Git Tree。
- Merge Commit Git Tree。

预期：

- PR #29 已合并。
- Merge SHA 为 0a951a00a2541432fba01a3edeb1d4cdfb5ef252。
- 两个父节点与授权一致。
- Merge Tree 与原任务最终 Tree 一致。
- 原任务9个提交，另有1个 Merge Commit。
- 208条归档变更路径全部属于 docs/engineering/。

必须记录实际结果，而非直接复制预期值。

### 4.2 合并后 CI 核查

主控此前实际查询：

- 合并前任务 HEAD：无 Actions run。
- 合并后 Merge SHA：无 Actions run。
- CI 状态：NOT_RUN。

本次必须重新查询最新实际情况。

如仍无 CI：

- 记录 NOT_RUN。
- 保存实际查询时间、被查询 SHA 和原始返回。
- 记录负责人已接受该限制。

如出现新的 CI：

- 记录实际 Run ID。
- 核查被测 SHA。
- 核查工作流名称、状态及结论。
- 区分实际测试、构建、跳测和未执行项。
- 不得覆盖此前历史 NOT_RUN 记录。

如出现失败或其他新的实质性异常，应暂停相关关闭持久化并提交主控复核。

本次不主动触发 CI，不重跑大型技术实验。

### 4.3 历史证据保护

复算原任务的114条 SHA-256 清单：

- CP-01～05：94条。
- CP-FINAL：10条。
- CP-FINAL-A：10条。

核查原任务最终提交与 Merge Commit 中的对应 Git 对象。

如 Git Tree 已完全一致，可使用完整 Tree 一致性作为合并内容保护证据，同时保存清单复算结果。

不得修改历史原始日志、证据清单或验收矩阵。

---

## 5. 负责人关闭批准持久化

在核实审批编号后，按既有格式新增审批记录。

建议：

docs/engineering/approvals/APR-GOV-005.md

必须完整记录：

- 负责人批准原文。
- 批准日期。
- ENG-002G-05。
- 批准基线。
- PR #29。
- Merge SHA。
- 关闭批准状态。
- 受限工程接受范围。
- 剩余证据限制。
- 正式技术审批排除项。
- 生产阻断保护。
- 后续治理持久化任务。

必须区分：

A. 负责人正式批准。

B. 主控 ChatGPT 已执行的 GitHub 独立核查。

C. Codex 已执行的测试、哈希及 Git Blob 核查。

D. 尚未执行的验证。

不得将主控查看执行日志描述为主控重新运行了全部测试。

不得将本次治理批准登记为 DEC、ADR、ACR 或生产准入批准。

---

## 6. ENG-002G-05 关闭记录

建议新增：

docs/engineering/tasks/ENG-002G-05/closure-review.md

记录：

- CP-00：6 PASS。
- CP-01～05：133 PASS、27 NOT_RUN。
- CP-FINAL：36 PASS。
- CP-FINAL-A：16 PASS。
- 历史114条 SHA-256 归档复算。
- 208条归档变更路径。
- PR #29 合并及双父节点核查。
- Merge Tree 一致性。
- 合并前后 CI 实际情况。
- 真实双会话恢复 NOT_RUN。
- 8项开放契约差异。
- 48项指定技术决策 PENDING。
- BLOCK-001～007。
- 负责人关闭批准及适用范围。

CP-FINAL-A 第15、16项的提交前快照与提交后 PR 证据应继续区分。

不得改写原历史验收矩阵。

仅通过追加关闭记录说明最终验收状态。

更新原任务必要的检查点、交付、进度和证据索引。

历史内容必须保留。

---

## 7. FINAL-REVIEW-R01 关闭持久化

记录：

- 原始审核发现。
- CP-FINAL-A 修复成果。
- 主控独立文档复核。
- 负责人正式关闭批准。
- 文档修复状态 CLOSED。
- 真实新 ChatGPT/Codex 会话恢复验收 NOT_RUN。

必须明确：

R01 关闭仅针对文档、双会话模板及任务级上下文治理缺口。

不代表真实跨会话恢复已经实测通过。

不将该任务级流程自动升级为全项目正式治理规则。

---

## 8. 工程台账更新

按既有规则更新：

- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md

ENG-002G-05：

- 状态 CLOSED。
- 原任务分支保持。
- 原交付 SHA 保持。
- PR #29 已合并。
- Merge SHA 已登记。
- 审批记录已关联。
- 剩余证据缺口保留。
- 后续任务指向本治理关闭任务。

ENG-002G-05A：

- 记录实际任务分支。
- 记录起始 SHA。
- 记录检查点。
- 记录审批来源。
- 记录交付证据。
- 最终状态 REVIEW_PENDING。

不得自动关闭 ENG-002G-05A。

不得提前登记尚未批准的 DEC-001 正式实施任务为 AUTHORIZED。

---

## 9. DEC-001 专项技术审批交接准备

本节只整理已有技术材料和审批输入。

不开展新的协议实现或大型验证。

### 9.1 正式决策来源

必须以实际正式登记表为准。

DEC-001 正式名称：

协议详细设计。

优先级：

P0-DESIGN。

主要来源：

ADR-013、C-02、C-03、C-04。

正式登记要求覆盖：

- AA55 帧头。
- CRC16 变体及覆盖范围。
- 长度定义。
- 消息类型。
- 字节布局。
- 认证字段。
- 版本协商。
- 分包。
- 兼容性。
- 独立终端到云契约。
- 跨端黄金向量。
- 非法帧验证。
- 升级兼容验证。

### 9.2 既有材料盘点

实际读取：

- ENG-002G-02 的候选协议验证报告。
- ENG-002G-03 的 DEC-001 候选契约及 CP-06、CP-07 相关材料。
- ENG-002G-04 的取消记录及范围替代说明。
- ENG-002G-05 的 CP-01 软件接入候选契约。
- ENG-002G-05 的 CP-FINAL-decision-review-package.md。
- ENG-002G-05 的 CP-FINAL-contract-discrepancies.md。
- ENG-002G-05 的 CP-FINAL-external-device-handoff.md。
- ENG-002G-05 的 CP-FINAL-next-stage-plan.md。
- 仓库中实际存在的硬件协议归档及供应商接口材料。

以实际目录为准，不得假设文件存在。

记录每份材料的：

- 文件路径。
- 固定 SHA。
- 来源阶段。
- 已验证内容。
- 未验证内容。
- 正式批准状态。
- 与 DEC-001 的关系。

### 9.3 明确两个独立协议边界

边界 A：

称重控制板与 Android/PDA 终端之间的设备通信协议。

边界 B：

Android/PDA 与平台之间的 HTTP 数据接入契约。

不得将两者混为同一个协议。

不得将候选 HTTP 契约直接解释为正式 VWCP 字节布局。

必须核查独立硬件项目的当前职责和交付边界。

平台侧应优先消费具有稳定身份、可验证原件及明确版本的数据。

如硬件协议尚未正式交付，应登记依赖及接口验收条件，而不是擅自替外部硬件项目冻结协议。

### 9.4 依赖决策核查

根据正式登记表核查：

- DEC-002：设备认证、事件身份和历史接收。
- DEC-003：L2 ACK 编码与安全。
- DEC-004：离线容量、回收和满载。
- DEC-006：逻辑库部署、迁移与可靠消息。
- DEC-007：RFID 窗口及历史有效关系。
- DEC-017：终端至平台接入契约相关正式定义。

DEC-017 的准确名称和范围必须以仓库正式原文为准。

特别注意：

不得将 DEC-004 错误定义为 T1/T2 或 Outbox 事务审批。

事务与可靠消息相关正式决策应以 DEC-006 和 TX-D 系列的实际登记为准。

### 9.5 审批准备输出

建议新增：

docs/engineering/tasks/ENG-002G-05A/DEC-001-approval-handoff.md

包含：

1. DEC-001 正式决策原文及来源。
2. 已有候选方案。
3. 已有验证证据。
4. 尚缺证据。
5. 硬件与软件责任边界。
6. 可独立批准的事项。
7. 依赖 DEC-002/003 等事项的内容。
8. 必须等待外部硬件交付的内容。
9. 是否触发 ACR。
10. 建议下一阶段任务范围。
11. 负责人待决定事项。
12. 正式实施前验收条件。

不得预先给 DEC-001 标记 APPROVED。

不得复活已经 CANCELLED 的 ENG-002G-04。

建议下一阶段使用新的唯一任务编号，由负责人另行批准。

---

## 10. 最小验收矩阵

建议建立12项独立工程验收：

| 编号 | 验收事项 |
|---|---|
| AC-G05A-01 | 开工基线、任务编号和授权核查 |
| AC-G05A-02 | PR #29 合并状态、Merge SHA 和双父节点 |
| AC-G05A-03 | Git Tree 与208条变更范围核查 |
| AC-G05A-04 | 合并前后 CI 实际状态及限制登记 |
| AC-G05A-05 | 历史114条 SHA-256 复算及证据保护 |
| AC-G05A-06 | 负责人关闭审批持久化 |
| AC-G05A-07 | ENG-002G-05 关闭记录与台账更新 |
| AC-G05A-08 | FINAL-REVIEW-R01 关闭及真实恢复 NOT_RUN 保留 |
| AC-G05A-09 | 正式技术状态、契约差异和 BLOCK 保护 |
| AC-G05A-10 | DEC-001 审批材料、边界及依赖交接 |
| AC-G05A-11 | 文档链接、变更范围、凭据及 Git 检查 |
| AC-G05A-12 | 提交、推送、固定 SHA 回读及 Draft PR 交付 |

每项必须包含：

- 验收方法。
- 实际结果。
- 原始证据路径。
- PASS / FAIL / BLOCKED / NOT_RUN。
- 剩余限制。

AC-G05A-04 的 PASS 仅表示 CI 状态得到准确核查和登记，不代表 CI 本身 PASS。

AC-G05A-10 的 PASS 仅表示审批材料交接完成，不代表 DEC-001 正式批准。

不得预设12项全部通过。

---

## 11. 原始证据

建议保存至：

docs/engineering/tasks/ENG-002G-05A/evidence/

包括：

- git-baseline.txt
- pr29-post-merge-verification.txt
- merge-tree-verification.txt
- ci-verification.txt
- historical-sha256-verification.txt
- formal-state-protection.txt
- decision-source-inventory.txt
- link-check.txt
- scope-check.txt
- execution.md
- SHA256SUMS

记录实际命令、执行时间、退出码和结果。

避免归档凭据或访问令牌。

不得伪造执行日志。

---

## 12. 变更范围及禁止事项

本次允许修改范围原则上仅限：

docs/engineering/

包括：

- 新治理任务目录。
- 审批记录。
- 原任务追加关闭记录。
- 工程台账。
- DEC-001 审批交接材料。

禁止修改：

- 正式架构决策文件。
- ADR 正文。
- ACR 正文。
- 正式 DEC 状态。
- 硬件项目正式协议。
- 正式生产代码。
- 正式数据库迁移。
- 生产配置。
- CI 工作流。
- 原始历史验证证据。

必须执行：

git diff --check

git diff --cached --check

git status --short

并核查实际变更范围及常见凭据模式。

---

## 13. 提交及 Draft PR

按既有规则完成 CP-000 和 CP-FINAL 持久化。

原则上保持最小提交数量。

建议最终提交信息：

docs(engineering): persist ENG-002G-05 closure and DEC-001 review handoff

仅推送本次独立任务分支。

创建 Draft PR，目标：

master-jdk17

PR 正文必须说明：

- 负责人关闭批准。
- PR #29 合并后核查。
- ENG-002G-05 CLOSED。
- R01 文档修复关闭。
- CI 及真实恢复 NOT_RUN 限制。
- 正式技术状态保持。
- DEC-001 审批交接范围。
- 本次实际验收结果。
- 待主控独立审核事项。

实际推送后回读固定 SHA 文件。

核查 Draft PR 的 Base、Head、状态及实际变更范围。

不得自动合并。

如提交后验收结果无法写入同一提交，采用既有远端交接机制记录，保留提交前快照及实际提交后证据。

---

## 14. 最终交付报告

输出：

A. 负责人授权及实际审批编号。

B. 正式目标基线及任务分支。

C. PR #29 合并后独立核查。

D. CI 最新实际状态。

E. 历史114条 SHA-256 复算结果。

F. ENG-002G-05 CLOSED 持久化结果。

G. FINAL-REVIEW-R01 关闭结果。

H. 历史证据及正式技术状态保护。

I. DEC-001 审批材料清单。

J. DEC-001 可批准事项、依赖事项及外部证据缺口。

K. 建议下一阶段技术审批任务。

L. 12项工程验收矩阵。

M. 实际提交数量、变更路径及远端 SHA。

N. Draft PR 实际地址及状态。

O. 未完成事项及限制。

P. 当前会话上下文风险评估。

Q. 下一步需要负责人决定的事项。

提供固定 SHA 的 GitHub 文档链接。

保留双会话恢复模板入口，但不强制负责人切换当前会话。

---

## 15. 最终停止条件

ENG-002G-05A 交付后立即暂停。

预期状态：

- ENG-002G-05：CLOSED，关闭记录待本次治理 PR 合并进入正式目标。
- FINAL-REVIEW-R01：文档修复 CLOSED。
- ENG-002G-05A：REVIEW_PENDING。
- 新治理 PR：OPEN / Draft。
- DEC-001～004：PENDING。
- AUTH-D01～12：PENDING。
- IDEM-D01～14：PENDING。
- TX-D01～18：PENDING。
- 其他正式 DEC：保持原状态。
- BLOCK-001～007：保持原状态。
- 8项跨阶段契约差异：保持开放。
- 历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN：保持。
- 真实双会话恢复：NOT_RUN。
- 正式协议冻结：未批准。
- 生产实施：未启动。
- 下一技术审批任务：等待授权。

禁止自动合并、自动关闭本治理任务或自动进入技术实施。

指令结束。