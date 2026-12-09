# ENG-002G-08A：工程关闭、合并后核查与恢复交接持久化

## 0. 任务性质

本任务为 ENG-002G-08 的最小工程治理关闭与恢复交接持久化任务。

不是正式软件开发任务，不重新实施 ENG-002G-08，不实施 ENG-002G-09，不扩大任何已批准技术范围。

本任务完成后提交 Draft PR，等待 ChatGPT 工程主控独立审核及项目负责人另行批准合并。

## 1. 仓库、基线与任务分支

- 仓库：weeleng/car_weight
- 正式目标分支：master-jdk17
- 预期正式基线：e1c696327e2f2bd98b98a2c55e5714bd90bc42e3
- 本次任务编号：ENG-002G-08A
- 父任务：ENG-002G-08
- 建议任务分支：engineering/eng-002g-08a-closure
- 任务目录：docs/engineering/tasks/ENG-002G-08A/
- 后续任务：ENG-002G-09
- 最终交付状态：REVIEW_PENDING

执行前必须检查任务编号、分支、审批记录编号是否存在冲突。

如存在冲突、基线漂移、授权不一致或无法恢复的证据缺失，立即停止受影响操作并报告，不得自动变更任务编号、分支或基线。

## 2. 项目负责人正式授权原文

以下内容为项目负责人在 ChatGPT 工程主控会话中明确签署的正式授权，必须完整保留，不得改写为扩大授权的摘要。

---

作为垃圾车载称重系统项目负责人，依据正式基线 `e1c696327e2f2bd98b98a2c55e5714bd90bc42e3`，以及 PR #34 合并、Codex 只读恢复补查和 ChatGPT 主控独立复审结果：

1. 批准 ENG-002G-08 工程任务以 `CLOSED` 状态关闭，接受其限定 L1/L2 JSON 编解码工程成果，接受38项归档证据 SHA-256 核对及60次 JDK17 测试的已归档记录。接受 CI #20 JDK21 跳测构建结果，但不将其视为 JDK17 测试重跑或 L3～L7 验收。
2. ENG-002G-08 专属历史交接材料在可访问仓库中未定位，按证据缺口如实记录。允许以 CP-FINAL、原始授权、固定 Git 对象及本次独立复审形成新的恢复交接记录，不伪造历史原件，不覆盖历史 NOT_RUN。
3. 批准启动 ENG-002G-09 的 ID-01～10 限定技术设计审批准备，明确此项仅授权准备审批材料，不构成设计批准或正式软件实施授权。
4. 允许准备一次最小工程治理持久化，在独立任务分支中补记 PR #34 事实、ENG-002G-08 关闭审批依据、恢复核查结果及 ENG-002G-09 审批准备状态，提交 Draft PR 待独立审核。不得直接修改 master-jdk17。
5. DEC-001～018 保持原正式审批状态，ENG-002G-05 的48项指定事项全部保持 PENDING；HTTP-06、IDEM-D01～14、FINAL-R01～08及其他未批准条目不自动批准；BLOCK-001～007、L3～L7、历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN 全部保持。不批准正式协议冻结、身份发行、认证授权、真实幂等事务、设备释放或生产部署。

本批准仅在负责人明确签署后生效，不得由 Codex 或 ChatGPT 自动扩大。

---

本授权已由项目负责人明确签署。仅上述范围生效。

## 3. CP-000：任务初始化及基线复核

### 3.1 工程规则恢复

实际读取并遵循：

- AGENTS.md
- docs/architecture/README.md
- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md
- docs/engineering/session-recovery.md
- docs/engineering/codex-workflow.md
- docs/engineering/tasks/ENG-002G-08/ 下的五份任务文件
- 原 JSON-01～09 限定授权
- 正式生产门槛审批矩阵
- ENG-002G-05 的48项待决事项及八项差异登记
- ENG-002G-06A 的 HTTP 限定批准记录
- 已有治理审批记录及编号规则

### 3.2 实际远端核查

执行 git ls-remote、fetch、祖先关系及工作区检查。

预期：

- master-jdk17：e1c696327e2f2bd98b98a2c55e5714bd90bc42e3
- ENG-002G-08 原任务 HEAD：2c5f1f8e3e71d1f955ca34e4d3be2d0869cb4423
- PR #34：CLOSED / MERGED

检查本地用户改动及未跟踪文件，不得覆盖。

从已核实正式基线创建独立任务分支。

### 3.3 持久化初始化

建立符合既有规范的五份任务文件：

- TASK.md
- PROGRESS.md
- CHECKPOINT.md
- EVIDENCE.md
- DELIVERY.md

TASK.md 必须完整记录负责人授权原文、任务边界、禁止事项、验收条件及停止条件。

形成 CP-000 提交，推送并实际回读远端 SHA 后继续。

## 4. CP-01：关闭证据及恢复交接持久化

### 4.1 PR #34 合并后核查

建立 post-merge-verification.md。

实际核对并记录以下锚点：

Merge Commit：
e1c696327e2f2bd98b98a2c55e5714bd90bc42e3

第一父：
0491d4dd1cf0aea9fb6c9d1a3e658b2b432e9c14

第二父：
2c5f1f8e3e71d1f955ca34e4d3be2d0869cb4423

Merge Tree：
063a227c609a5e0c4a451e364b01f93a3fbdd725

任务 HEAD Tree：
063a227c609a5e0c4a451e364b01f93a3fbdd725

Base Tree：
1cf888cef8fb4aba6aaa1afacf407eeb68955bc5

记录：

- PR #34 实际合并状态；
- 双父及顺序；
- 五个任务检查点提交；
- Base 至 Merge 共60条变更路径；
- ENG-002G-08 专属工程文档49条；
- 工程状态与台账2条；
- sanitation-http-codec 模块8条；
- Reactor 登记1条；
- 任务 HEAD 与 Merge 无文件内容差异；
- CI #20，Run ID 48220886501；
- 实际 JDK21；
- Maven 跳测打包；
- CI 9个步骤成功；
- Artifact 数量0。

不得将 CI #20 描述为 JDK17 测试重新执行。

### 4.2 已归档证据核查

建立 recovery-evidence-verification.md。

将此前 Codex 只读补查报告与本次实际回读结果明确分开。

记录：

- SHA256SUMS 共38项；
- 38项匹配、0项不匹配、0项缺失；
- 六份 JUnit XML；
- sanitation-common 46次；
- sanitation-http-codec 14次；
- 合计60次；
- failures、errors、skipped 均为0；
- JSON-AC-01～15 原记录 PASS；
- JSON-AC-16 原快照 NOT_RUN；
- JSON-AC-16 后续远端交付事实已核查；
- DEV-11B LIMITED_REVALIDATION_PASS，仅适用于 ENG-002G-08 L1/L2；
- ENG-002G-07 原 DEV-11B NOT_RUN；
- L3～L7 NOT_RUN。

允许最小化重新执行摘要校验及 XML 解析以确认归档证据。

禁止为本治理任务重新执行 Maven/JUnit 并将其混入历史测试统计。

如无法取得上一轮只读补查的完整原始输出，应如实登记来源及缺口，不得生成虚构日志。

### 4.3 交接文件缺口处理

建立 recovery-gap-register.md。

记录此前只读补查的实际覆盖范围：

- 两个固定 Git Tree；
- 42个远端分支；
- 34个 PR head；
- 75个标签；
- 可访问 Git 历史。

上述覆盖数量为此前报告记录，不得直接描述为本次重新搜索结果。

ENG-002G-08 专属以下材料未定位：

- chatgpt-recovery-handoff.md
- CP-FINAL-A-controller-review.md
- CP-FINAL-A-context-continuity.md

同名历史材料属于 ENG-002G-05 和 ENG-GOV-001A，不得复制后冒充 ENG-002G-08 原始文件。

明确区分：

- ENG-002G-05 FINAL-REVIEW-R01；
- ENG-002G-05 FINAL-R01～08；
- ENG-002G-08 新恢复交接记录。

FINAL-REVIEW-R01 文档修复已获历史批准关闭，但真实独立双会话恢复验收 NOT_RUN 必须保留。

### 4.4 主控独立复审结论

建立 controller-review.md。

持久化以下 ChatGPT 主控复审事实：

1. 独立 GitHub 回读确认正式基线与 PR #34 合并事实。
2. 独立 Git 对象接口核对双父及 Tree SHA。
3. 独立回读60条变更路径及范围统计。
4. 独立读取 CI #20 实际日志及跳测事实。
5. 接受 Codex 原生 Git 及38项摘要核查报告。
6. 接受六份 JUnit XML 解析与60次历史测试记录。
7. ChatGPT 未重新执行 JUnit，未独立逐字节重算全部38项摘要。
8. 接受 ENG-002G-08 限定 L1/L2 工程成果进入负责人关闭审批。
9. 负责人已明确批准 CLOSED。
10. 原始交接文件缺口保留，不伪造历史材料。
11. ENG-002G-09 仅批准审批准备，不批准设计或正式实施。

如需逐字保存主控完整审核原文而当前 Codex 会话无法访问，应请求负责人提供原件；不得将本节摘要冒充完整原文。

### 4.5 负责人关闭审批记录

遵循仓库现有审批编号规则，在 docs/engineering/approvals/ 下建立本次审批记录。

审批编号须通过实际检查确定，不预设 APR-GOV 编号。

审批记录包含：

- 负责人原文；
- 批准来源；
- 实际记录日期；
- 批准基线；
- ENG-002G-08 CLOSED；
- 限定工程成果及证据接受范围；
- 历史缺口处理；
- ENG-002G-09 审批准备授权；
- 明确排除范围；
- 关联证据及固定 SHA。

不得修改历史审批原文。

### 4.6 新会话恢复材料

在 ENG-002G-08A 目录建立：

- chatgpt-recovery-handoff.md
- chatgpt-new-session-prompt.md
- codex-new-session-prompt.md

这些是本次新建材料，明确标注创建阶段和来源，不是找回的历史原件。

内容必须支持后续新会话仅依靠仓库固定证据恢复：

- 仓库、正式分支及基线；
- 原任务分支及检查点；
- PR #34 合并对象；
- ENG-002G-08 关闭批准；
- ENG-002G-08A 当前状态；
- ENG-002G-09 下一阶段审批边界；
- 48项 PENDING；
- 18项正式 DEC；
- 8项 OPEN 差异；
- 7项生产 BLOCK；
- 外部依赖；
- 历史 NOT_RUN；
- 证据缺口；
- 实际恢复顺序；
- 基线漂移及权限冲突停止条件。

不得因模板建立而宣布真实双会话恢复验收通过。

完成 CP-01 提交、推送及远端回读。

## 5. CP-FINAL：工程台账更新与交付

### 5.1 PROJECT_STATUS.md

最小化更新：

- 最近核实正式基线；
- PR #34 已合并；
- CI #20 实际执行范围；
- ENG-002G-08 已获负责人关闭批准；
- ENG-002G-08A 治理持久化待审核；
- ENG-002G-09 已批准技术审批准备；
- 正式软件实施未授权；
- 当前下一行动及阻断。

不得将当前任务尚未合并的提交描述为正式目标 HEAD。

### 5.2 TASK_REGISTER.md

最小化更新：

ENG-002G-08：

- 状态 CLOSED；
- PR #34 MERGED；
- 原始任务 HEAD；
- 正式 Merge SHA；
- 关闭审批记录；
- 合并后核查证据；
- 限定 L1/L2；
- 保留历史缺口。

ENG-002G-08A：

- 登记本次治理任务；
- 父任务 ENG-002G-08；
- 最终状态 REVIEW_PENDING；
- 当前检查点；
- 证据及授权链接。

ENG-002G-09：

- 登记为已批准限定技术审批准备；
- ID-01～10 待审批；
- 正式实施未授权；
- 依赖本次治理交付及后续负责人决定。

必须使用仓库既有合法状态及字段表达，不自行增加全局任务状态枚举。

不得将 ENG-002G-09 标记为正式实施 IN_PROGRESS。

如既有状态体系不能准确表达审批准备，使用合法状态加备注，或者仅在下一行动中登记，并报告原因。

### 5.3 验收矩阵

建立 acceptance-matrix.md，至少覆盖：

| 编号 | 验收要求 |
|---|---|
| GOV08A-AC-01 | 正式远端基线匹配 |
| GOV08A-AC-02 | 负责人原始授权完整持久化 |
| GOV08A-AC-03 | PR #34 合并及双父核查 |
| GOV08A-AC-04 | Merge Tree 与任务 HEAD Tree 一致 |
| GOV08A-AC-05 | 60条历史变更路径及范围核查 |
| GOV08A-AC-06 | CI #20 实际范围及跳测记录准确 |
| GOV08A-AC-07 | 38项摘要及60次历史测试证据来源准确 |
| GOV08A-AC-08 | JSON-AC-16 和 DEV-11B 历史状态未覆盖 |
| GOV08A-AC-09 | 原始交接缺口如实登记 |
| GOV08A-AC-10 | 主控复审与 Codex 证据明确区分 |
| GOV08A-AC-11 | ENG-002G-08 CLOSED 按授权登记 |
| GOV08A-AC-12 | ENG-002G-09 仅登记审批准备 |
| GOV08A-AC-13 | 正式决策、生产门槛及历史状态保持 |
| GOV08A-AC-14 | 新恢复材料及双会话提示词完整 |
| GOV08A-AC-15 | 无正式代码及生产配置变更 |
| GOV08A-AC-16 | 最终远端交付、固定 SHA 与 Draft PR 核查 |

每项记录实际证据、执行方式及结果。

提交后才能完成的验收项，应使用提交前真实状态与提交后独立交付证据分层记录。

禁止预先将未执行项目登记为 PASS。

## 6. 文件修改范围

允许新增或修改：

- docs/engineering/tasks/ENG-002G-08A/**
- docs/engineering/approvals/ 下本次新增审批记录
- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md

原则上不修改 ENG-002G-08 历史证据文件。

如确需在原任务目录补充索引，应先报告必要性，不得覆盖原始检查点、验收矩阵、日志及 SHA256SUMS。

禁止修改：

- Java 源码及测试代码；
- 根 POM、模块 POM、BOM；
- Jackson 配置；
- 数据库迁移；
- Spring 配置；
- 正式 Controller；
- 认证、事务、消息及生产配置；
- 正式 ADR、ACR、DEC 正文；
- 生产门槛矩阵；
- 历史任务证据及审批原文。

## 7. 必须保持的状态

- DEC-001～018：保持正式原状态。
- DEC-001～004、AUTH-D01～12、IDEM-D01～14、TX-D01～18：48项 PENDING。
- HTTP-06：待联合审批。
- FINAL-R01～08：OPEN / PENDING。
- BLOCK-001～007：保持。
- L3～L7：NOT_RUN。
- 历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN：保持。
- 真实独立双会话恢复验收：NOT_RUN。
- ENG-002G-09 ID-01～10：待审批。
- ENG-002G-09 正式代码实施：未授权。

不得自动关闭 ENG-002G-05A、ENG-002G-06 或其他历史任务。

不得批准正式协议、身份发行、认证授权、真实幂等事务、权威回执、设备释放或生产部署。

## 8. 最终交付

完成 CP-FINAL 后：

1. 核查全部文件变更范围。
2. 执行 git diff --check。
3. 检查新增文档链接及证据引用。
4. 检查历史证据未被修改。
5. 确认所有正式审批及生产门槛保持。
6. 提交 CP-FINAL。
7. 推送任务分支。
8. 实际回读远端 HEAD。
9. 再次核查正式目标 HEAD。
10. 创建指向 master-jdk17 的 Draft PR。
11. 实际读取 PR 状态、Base、Head、Draft、Merge 和 Auto-merge 状态。
12. 如 PR 创建权限不足，报告实际错误并提供比较页面，不得伪造 PR。

禁止将 Draft PR 转为 Ready，禁止自动合并。

## 9. 最终报告格式

输出：

- 任务编号及实际状态；
- 负责人授权持久化路径；
- 实际审批记录编号；
- 正式 Base SHA；
- 任务分支；
- CP-000、CP-01、CP-FINAL 完整 SHA；
- 最终远端 HEAD；
- 提交数量；
- 完整变更路径及范围统计；
- 验收矩阵实际结果；
- 新恢复交接材料链接；
- 历史证据缺口；
- 未执行项目；
- 正式审批及生产门槛状态；
- Draft PR 编号及链接；
- GitHub 远端回读结果；
- 工作区状态；
- 下一行动。

最终状态为 REVIEW_PENDING。

完成后立即停止，等待 ChatGPT 工程主控独立审核。

不得自行关闭 ENG-002G-08A，不得合并本次 PR，不得开始 ENG-002G-09 正式软件实施。