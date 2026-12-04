# ENG-002G-03A：合并后核查、正式关闭与专项技术审批交接

## 1. 项目负责人正式批准原文

我正式批准 ENG-002G-03 工程任务关闭（CLOSED）。

批准基线：50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7。

接受 PR #26 合并及 CI #12 构建成功的核查结果，接受30项工程交付验收及125次候选宿主验证记录。

历史 EVIDENCE_PARTIAL、既有 BLOCKED 和 NOT_RUN 保持原状态。

DEC-001～004 继续 PENDING，不批准 ADR、ACR、协议冻结、生产实施或解除 BLOCK-001～007。

请生成最小治理关闭与合并后核查持久化的 Codex 执行指令，并准备下一阶段 DEC-001 专项技术审批。

批准日期：2026-12-04（Asia/Shanghai）。

## 2. 任务定义

- 任务编号：ENG-002G-03A
- 任务名称：合并后核查、正式关闭与专项技术审批交接
- 仓库：weeleng/car_weight
- 正式目标分支：master-jdk17
- 批准及起始基线：50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7
- 建议独立任务分支：engineering/eng-002g-03a-closure
- 前置任务：ENG-002G-03
- 前置 PR：https://github.com/weeleng/car_weight/pull/26
- 下一阶段建议编号：ENG-002G-04
- 下一阶段名称：DEC-001 专项技术审批与契约定版准备

ENG-002G-04 本次仅登记 PLANNED 占位，不构成其执行授权。

本任务属于最小工程治理收尾任务，不是新的协议设计、技术验证或业务实施任务。

## 3. 启动前恢复与基线核查

按照仓库现行规范执行：

- AGENTS.md
- docs/engineering/codex-workflow.md
- docs/engineering/session-recovery.md
- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md

读取 ENG-002G-03 的 TASK、PROGRESS、CHECKPOINT、EVIDENCE、DELIVERY 五份任务记录及相关审批材料。

实际检查：

1. 仓库地址、当前分支、本地 HEAD、工作区、暂存区及未跟踪文件。
2. master-jdk17 实际远端 HEAD。
3. ENG-002G-03 原任务分支和 PR #26 的最终状态。
4. 新任务分支是否已经存在，是否存在同任务 PR。
5. 现有任务编号、审批编号是否冲突。

如正式目标 HEAD 与批准基线不一致，或存在未预期提交、用户改动、任务编号冲突，暂停并报告，不得自行覆盖或扩大授权。

使用独立检出或安全工作区创建新任务分支，不修改原任务分支。

## 4. G03A-00：初始化与授权归档

建立：

docs/engineering/tasks/ENG-002G-03A/

按照现行工程治理规范创建：

- TASK.md
- PROGRESS.md
- CHECKPOINT.md
- EVIDENCE.md
- DELIVERY.md

TASK.md 必须完整保存本次执行授权和项目负责人正式批准原文。

建议使用 APR-GOV-002 作为 ENG-002G-03 正式关闭批准编号。

如编号已被占用，不得覆盖，应暂停并报告。

创建：

docs/engineering/approvals/APR-GOV-002.md

其中保存：

- 批准来源与日期。
- 项目负责人正式批准原文。
- 批准基线。
- 批准范围。
- 明确排除的技术批准及生产权限。
- PR #26、CI #12 和本次核查记录的引用。

APR-GOV-002 仅为工程治理关闭批准，不属于 ADR、ACR 或 DEC 技术批准。

完成 CP-000，提交、推送并实际回读远端 SHA。

## 5. G03A-01：PR #26 合并后独立核查

实际查询 GitHub，不得仅复制已有报告。

预期核查对象：

| 项目 | 预期值 |
|---|---|
| PR | #26 |
| PR 状态 | MERGED / CLOSED |
| 原目标 SHA | e51025c9082cfaa0cea57a9f731875342fad4a9b |
| 最终 PR HEAD | a316149500dcc17764a763a5af9a1c89763f7a4e |
| Merge Commit | 50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7 |
| 合并时间 | 2026-12-04T06:00:37Z |
| 原任务提交 | 13 |
| 原变更路径 | 87 |

验证：

1. Merge Commit 有两个父节点，顺序与上述原目标 SHA、最终 PR HEAD 一致。
2. 正式目标分支包含完整合并提交。
3. 比较合并树与最终任务分支树。
4. 核对87个原变更路径及关键文件。
5. 确认 CP-FINAL、最小文档修订、负责人验收批准原文均进入正式目标树。
6. 确认30项验收矩阵保持原判定范围。
7. 确认原始证据、SHA-256 清单和历史证据状态未被改变。
8. 确认正式 ADR、ACR、DEC 和 BLOCK 登记未因 PR #26 合并发生越权修改。

持久化实际查询命令、退出码、结果及必要的原始证据。

## 6. G03A-02：CI #12 核查

核查对象：

- CI Run Number：12
- Run ID：47278025226
- Build Job ID：144856448739
- 对应提交：50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7
- 地址：https://github.com/weeleng/car_weight/actions/runs/47278025226

实际读取：

1. Workflow Run 元数据。
2. Job 元数据及各步骤状态。
3. 对应提交中的 Workflow 定义。
4. 可访问的实际构建日志。
5. Artifact 列表及保留状态。

必须明确区分：

- Maven 构建成功。
- 是否实际执行单元测试。
- 是否存在跳测参数。
- 默认 Reactor 与独立验证工程的覆盖范围。
- 是否生成可恢复的测试报告或 Artifact。

如日志无法获取，明确登记证据限制，不得推测测试覆盖范围。

不得将 CI SUCCESS 等同于全量测试、实机测试或生产准入通过。

本任务不重新运行 V1～V5，不重新运行历史108项测试。

## 7. G03A-03：正式关闭 ENG-002G-03

根据 APR-GOV-002，在授权范围内更新：

### PROJECT_STATUS.md

- 已核实正式基线更新为 50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7。
- 最近合并更新为 ENG-002G-03 / PR #26。
- 记录 CI #12 的实际结果及验证范围。
- ENG-002G-03 标记为经负责人批准 CLOSED。
- 保留 ENG-GOV-001 和 ENG-GOV-001A 的 CLOSED 状态。
- 移除已经失效的“治理关闭记录待 PR #26 合并”等当前状态描述。
- 当前治理任务指向 ENG-002G-03A。
- 下一技术阶段指向 ENG-002G-04 / DEC-001。
- 区分已进入正式目标树的记录与本任务尚待合并的关闭记录。

### TASK_REGISTER.md

- ENG-002G-03：由 REVIEW_PENDING 更新为 CLOSED。
- 记录 PR #26、最终任务 HEAD、Merge Commit、CI #12 和 APR-GOV-002。
- 保留历史证据等级及全部技术阻断。
- 更新 ENG-GOV-001、ENG-GOV-001A 中已经失效的待合并描述，不改变原关闭批准。
- 新增 ENG-002G-03A 任务记录。
- 新增 ENG-002G-04 的 PLANNED 占位，注明待负责人独立授权。

### ENG-002G-03 原任务记录

允许对以下文件进行必要的追加式更新：

- PROGRESS.md
- CHECKPOINT.md
- EVIDENCE.md
- DELIVERY.md

追加正式合并、CI 核查、负责人关闭批准及恢复入口。

保留原 TASK.md、历史检查点、原始证据和最终验收矩阵。

明确区分历史时点与当前状态，不得删除历史记录或改写原测试结论。

## 8. G03A-04：DEC-001 专项技术审批交接

本阶段仅准备恢复入口和审查材料索引，不开展新技术设计，不产生新的技术批准。

创建：

docs/engineering/tasks/ENG-002G-03A/DEC-001-review-handoff.md

内容包括：

1. DEC-001 正式登记位置及当前 PENDING 状态。
2. DEC-001-approval-brief.md 固定版本引用。
3. DEC-001-candidate-contract.md 固定版本引用。
4. G-01 原始设计、G-02 验证及17项追踪矩阵。
5. V1、V5 验证报告及原始证据入口。
6. 四端候选契约矩阵。
7. C-01～06 适用约束。
8. DEC-002～004、DEC-005、DEC-007、DEC-017 的相关依赖边界。
9. 尚待负责人决定的协议参数及硬件条件。
10. 真实 RS485、BLE/SPP、STM32、ISO15693、云接口和四端 ABI 的验证缺口。
11. 下一阶段 ChatGPT 主控恢复及逐项技术讨论入口。

以原仓库材料为依据，不自行补造硬件参数或正式技术结论。

不创建正式 DEC-001 批准文件。

不将 DEC-001 标记为 APPROVED。

不创建 ENG-002G-04 的正式执行授权。

## 9. 变更范围

仅允许：

- docs/engineering/tasks/ENG-002G-03A/ 下的任务记录、核查报告及必要证据。
- docs/engineering/approvals/APR-GOV-002.md。
- docs/engineering/PROJECT_STATUS.md。
- docs/engineering/TASK_REGISTER.md。
- ENG-002G-03 的 PROGRESS、CHECKPOINT、EVIDENCE、DELIVERY 四份记录。

除此之外的文件不得修改。

## 10. 强制禁止事项

- 不得直接向 master-jdk17 提交或推送。
- 不得自动合并任何 PR。
- 不得修改正式 ADR、ACR、DEC 或 BLOCK 登记。
- 不得修改 VWCP 正式协议或生产代码。
- 不得修改原始测试证据、验收矩阵或历史授权。
- 不得解除 BLOCK-001～007。
- 不得将历史 EVIDENCE_PARTIAL 改为完整证据。
- 不得将既有 BLOCKED、NOT_RUN 改为 PASS。
- 不得将125次候选宿主执行描述为125个独立测试用例或真实四端验证。
- 不得执行 ENG-002G-04。
- 不得将 ENG-002G-03A 自行标记为 CLOSED。

## 11. 最小验收矩阵

| 编号 | 验收内容 |
|---|---|
| AC-G03A-01 | 起始基线及完整授权核实 |
| AC-G03A-02 | APR-GOV-002 原文及批准范围持久化 |
| AC-G03A-03 | PR #26 合并状态及双父提交核实 |
| AC-G03A-04 | 合并树、变更范围及关键文件核实 |
| AC-G03A-05 | CI #12 实际状态及覆盖范围核实 |
| AC-G03A-06 | 原30项验收及历史证据状态保留 |
| AC-G03A-07 | ENG-002G-03 正式关闭记录 |
| AC-G03A-08 | 项目状态、任务台账及恢复入口一致 |
| AC-G03A-09 | DEC-001～004 及正式 ADR/ACR 状态不变 |
| AC-G03A-10 | BLOCK-001～007 及实机缺口不变 |
| AC-G03A-11 | DEC-001 审批交接材料及下一任务占位 |
| AC-G03A-12 | 变更范围、链接、证据及敏感信息检查 |
| AC-G03A-13 | 检查点、远端持久化及最终报告 |
| AC-G03A-14 | Draft PR 与人工评审交接 |

逐项记录 PASS、FAIL、BLOCKED、NOT_RUN 或 N/A，并提供证据。

不得为获得全部 PASS 而隐瞒日志缺失或未执行事项。

## 12. 检查点与交付

采用两个检查点即可：

- CP-000：初始化、授权归档、起始基线核实。
- CP-FINAL：合并后核查、CI 核查、关闭记录、DEC-001 交接及最终验收。

每个检查点实际提交、推送并回读远端。

CP-FINAL 完成后创建 Draft PR：

目标：master-jdk17

标题：

ENG-002G-03A: 合并后核查、正式关闭与专项技术审批交接

如 Draft PR 创建失败，报告真实错误及可用比较页面，不得伪造 PR 或验收结论。

最终状态为 REVIEW_PENDING；如存在阻断，按实际情况记录 PAUSED 或 BLOCKED。

## 13. 最终报告

输出：

A. 总体结论与任务状态。

B. APR-GOV-002 批准归档。

C. PR #26 合并后核查。

D. CI #12 实际验证范围。

E. ENG-002G-03 正式关闭记录。

F. 项目状态与任务台账变更。

G. DEC-001 审批交接入口。

H. 14项验收矩阵。

I. 保留的技术阻断与证据缺口。

J. 文件变更清单。

K. 检查点、提交及实际远端 SHA。

L. Draft PR 链接及人工待办。

完成后暂停，等待 ChatGPT 主控独立审核及项目负责人批准合并。

本次授权不包含任何技术决策批准或正式实施授权。