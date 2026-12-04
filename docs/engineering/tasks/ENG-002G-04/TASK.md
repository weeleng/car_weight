# ENG-002G-04 / CP-000：专项任务初始化及前置治理关闭

## 1. 项目负责人正式批准原文

我正式批准 ENG-002G-03A 工程任务关闭（CLOSED），接受 PR #27 合并及 CI #13 构建成功的独立核查结果。

批准基线：5196f594336c70b00c62c6ea40574593acf07f48。

我同时批准启动 ENG-002G-04：DEC-001 专项技术审批与契约定版准备。

不再创建独立治理收尾任务，将 ENG-002G-03A 关闭批准、合并后核查及必要的状态修订纳入 ENG-002G-04 CP-000。

DEC-001～004 继续 PENDING，正式 ADR、ACR、BLOCK-001～007、既有 BLOCKED、NOT_RUN 和历史 EVIDENCE_PARTIAL 保持原状态。

本次仅批准专项技术讨论、候选契约完善、必要的定向验证及工程治理记录，不批准正式协议冻结、生产代码实施或解除阻断。

请生成 ENG-002G-04 的 Codex 初始化执行指令，并开始 DEC-001 基础帧结构专项技术讨论。

批准日期：2026-12-04（Asia/Shanghai）。

## 2. 任务基本信息

- 仓库：weeleng/car_weight
- 正式目标分支：master-jdk17
- 起始批准基线：5196f594336c70b00c62c6ea40574593acf07f48
- 任务编号：ENG-002G-04
- 任务名称：DEC-001 专项技术审批与契约定版准备
- 建议任务分支：engineering/eng-002g-04-dec-001
- 前置任务：ENG-002G-03A
- 当前执行检查点：CP-000
- 正式决策状态：DEC-001 PENDING

本轮仅执行 CP-000，不得提前执行后续检查点。

## 3. 会话恢复及启动检查

读取仓库现行 AGENTS.md、工程工作流、会话恢复规范、项目状态、任务台账、架构约束和正式技术登记。

重点读取：

- docs/engineering/tasks/ENG-002G-03A/TASK.md
- docs/engineering/tasks/ENG-002G-03A/DELIVERY.md
- docs/engineering/tasks/ENG-002G-03A/CHECKPOINT.md
- docs/engineering/tasks/ENG-002G-03A/DEC-001-review-handoff.md
- docs/engineering/tasks/ENG-002G-03/DEC-001-approval-brief.md
- docs/engineering/tasks/ENG-002G-03/DEC-001-candidate-contract.md
- docs/engineering/tasks/ENG-002G-03/cross-end-contract-matrix.md
- docs/engineering/tasks/ENG-002G-03/approval-traceability-matrix.md
- docs/architecture/reviews/open-decision-register.md
- docs/architecture/reviews/production-gate-approval-matrix.md

实际核对本地工作区、暂存区、未跟踪文件、远端仓库、正式目标 SHA、任务分支是否存在及同任务 PR。

若正式目标 SHA 与批准基线不一致，或发现未预期用户改动、任务冲突、审批编号冲突，暂停并报告。

不得覆盖原工作区改动，不得修改已完成任务的远端分支。

## 4. 归档 ENG-002G-03A 正式关闭批准

建议使用 APR-GOV-003，须先检查编号是否占用。

创建：

docs/engineering/approvals/APR-GOV-003.md

完整保存：

- 本次负责人批准原文。
- 批准日期及来源。
- 批准基线。
- ENG-002G-03A CLOSED 授权。
- ENG-002G-04 启动授权。
- 明确排除的技术批准、正式冻结、生产实施及解除阻断权限。

本批准属于工程治理批准，不属于 DEC-001 技术批准。

## 5. PR #27 合并后独立核查

实际读取 GitHub 元数据并核对：

- PR：#27
- 状态：MERGED / CLOSED
- 原目标 SHA：50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7
- 最终任务 HEAD：d7882b2fde4838da3e17eb948cc132ef10b9eceb
- Merge Commit：5196f594336c70b00c62c6ea40574593acf07f48
- 合并时间：2026-12-04T07:31:24Z
- 原任务提交：3
- 原变更路径：23
- 预期合并树及任务树：19953edc693df50d635b5e124717a19c5e4bb866

核对双父提交、合并树一致性、APR-GOV-002、14 项治理验收、原技术登记及原证据不变。

保存实际查询命令、结果、退出码及必要的证据。

## 6. CI #13 核查

- Run Number：13
- Run ID：47289890429
- 对应提交：5196f594336c70b00c62c6ea40574593acf07f48
- 地址：https://github.com/weeleng/car_weight/actions/runs/47289890429

主控已核实：

- Workflow completed / success。
- Build Job success。
- 9 个步骤全部成功。
- JDK 21、Maven 3.9.12。
- Artifact 数量为 0。

执行方继续核对实际 Workflow 定义、Job 元数据及可获取的构建日志。

明确记录 Maven 实际命令、是否跳测、默认 Reactor 范围及证据保留情况。

不得直接沿用 CI #12 的跳测提示数量作为 CI #13 的结果。

日志无法获取时记录真实证据限制。

本轮不重新运行历史108项测试、V1～V5、实机测试或生产集成测试。

## 7. 更新项目状态及前置任务记录

更新 PROJECT_STATUS.md 和 TASK_REGISTER.md：

- ENG-002G-03：保持 CLOSED，移除已经失效的关闭记录待合并描述。
- ENG-002G-03A：由 REVIEW_PENDING 更新为 CLOSED。
- 关联 APR-GOV-003、PR #27、合并 SHA 及 CI #13。
- ENG-002G-04：由 PLANNED 更新为 IN_PROGRESS。
- 当前检查点：CP-000。
- 下一步：等待主控 DEC-001 基础帧结构专项决定。
- 区分已进入正式目标树的记录与当前任务分支尚待合并的新增关闭记录。

对 ENG-002G-03A 的 PROGRESS、CHECKPOINT、EVIDENCE、DELIVERY 追加必要的关闭补记。

不得修改原 TASK 授权、原验收结果及原始证据。

不创建 ENG-002G-03B。

## 8. 建立 ENG-002G-04 任务目录

创建：

docs/engineering/tasks/ENG-002G-04/

包含：

- TASK.md
- PROGRESS.md
- CHECKPOINT.md
- EVIDENCE.md
- DELIVERY.md
- post-merge-verification.md
- decision-working-register.md
- source-index.md

必要原始证据保存于 evidence/，建立 SHA-256 索引。

TASK.md 保存完整授权、任务范围、禁止事项、阶段计划、审批机制及恢复方式。

source-index.md 记录 DEC-001 原始材料、候选契约、17项追踪、V1/V5、四端矩阵、C-01～06 及相关 DEC 的固定版本引用。

decision-working-register.md 建立候选议题工作台账，初始均为 PENDING，不得预填负责人选择或虚构批准。

## 9. 专项任务总体计划

- CP-000：初始化及前置治理关闭。
- CP-01：基础帧结构、字段、端序、版本及长度。
- CP-02：完整性、认证、消息类型与权限。
- CP-03：RS485 通信契约。
- CP-04：BLE/SPP 通信契约。
- CP-05：跨端兼容及云接入边界。
- CP-06：资源预算及跨决策约束。
- CP-FINAL：专项审批汇总及人工交接。

以上为任务计划，不代表后续检查点已经获得具体执行授权。

每个技术检查点须取得主控明确的技术决定及执行指令后方可开始。

如发现涉及正式架构约束变化、其他 DEC 或 ACR 的事项，暂停并提交问题，不得自行解决跨决策冲突。

## 10. CP-000 允许修改范围

仅允许：

- docs/engineering/tasks/ENG-002G-04/ 下的任务记录和核查证据。
- docs/engineering/approvals/APR-GOV-003.md。
- docs/engineering/PROJECT_STATUS.md。
- docs/engineering/TASK_REGISTER.md。
- ENG-002G-03A 的 PROGRESS、CHECKPOINT、EVIDENCE、DELIVERY。

本检查点不允许修改候选协议文件或验证工程源码。

## 11. 强制禁止事项

- 不得直接向 master-jdk17 提交或推送。
- 不得自动合并或开启自动合并。
- 不得批准 DEC-001～004。
- 不得修改正式 ADR、ACR、DEC、BLOCK 登记。
- 不得冻结 VWCP 协议。
- 不得修改生产 Java、Gateway、STM32、Android、PDA 代码。
- 不得解除任何 BLOCK。
- 不得改变历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN。
- 不得重新解释125次候选宿主执行为125项独立用例或真实四端验证。
- 不得提前执行 CP-01。

## 12. CP-000 验收标准

| 编号 | 验收内容 |
|---|---|
| AC-G04-000-01 | 完整授权及起始基线核实 |
| AC-G04-000-02 | APR-GOV-003 批准原文归档 |
| AC-G04-000-03 | PR #27 双父提交、合并树及23路径核实 |
| AC-G04-000-04 | CI #13 状态、实际覆盖范围及证据限制 |
| AC-G04-000-05 | ENG-002G-03A CLOSED 记录 |
| AC-G04-000-06 | ENG-002G-04 初始化及恢复入口 |
| AC-G04-000-07 | DEC-001 材料索引与候选议题台账 |
| AC-G04-000-08 | 正式技术登记及历史证据状态不变 |
| AC-G04-000-09 | 变更范围、链接、敏感信息及 Git 检查 |
| AC-G04-000-10 | CP-000 提交、推送及远端回读 |

逐项提供判定和证据。不能验证的事项如实登记。

## 13. 提交及暂停

完成 CP-000 后：

1. 执行 git diff --check、暂存检查、路径白名单检查、Markdown 链接检查及敏感信息检查。
2. 提交 CP-000。
3. 推送任务分支。
4. 实际回读远端 SHA 及关键文件。
5. 输出完整 CP-000 交付报告。
6. 检查点进入 PAUSED，等待主控独立审核和 CP-01 执行授权。

本轮不创建最终 Draft PR。

最终报告必须包含实际起始 SHA、远端 HEAD、文件清单、10项验收、CI 核查范围、正式技术状态、证据限制及下一步恢复入口。

不得自行开始基础帧结构修改。