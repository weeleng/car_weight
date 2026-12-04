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

---

补充授权归档于 2026-12-04（Asia/Shanghai），来源为项目负责人当前会话。原授权保留；后续研发范围及检查点安排以此补充为准。

# ENG-002G-04：项目研发边界补充约束

项目负责人明确确认：本项目不涉及硬件研发及嵌入式固件开发，仅负责软件系统研发，以及硬件与软件系统之间的通信协议和接入规范定义。



本约束适用于 ENG-002G-04 及后续 DEC-001～004 专项工作。

## 1. 项目负责范围

- SaaS 后端及 Web 管理平台。
- Android 车载应用及 PDA 应用。
- IoT Gateway 接入服务。
- VWCP 通信协议及业务数据契约。
- RS485、BLE、SPP 接入规范。
- 设备身份、认证、事件、回执及可靠传输规范。
- 软件侧协议编解码器、模拟器及符合性验证工具。
- 硬件供应商接入能力要求及验收规范。

## 2. 项目排除范围

- MCU、ADC、NOR Flash、蓝牙模块等硬件选型。
- PCB、电路及机械结构设计。
- STM32 或其他 MCU 生产固件开发。
- 硬件底层驱动及内部存储算法开发。
- 硬件内部 RAM 分配、Flash 扇区布局及磨损均衡实现。

不得将具体硬件型号或内部实现方案设定为软件系统的强制依赖。

## 3. 硬件接入要求

对于设备身份、原始事件生成、事件封印、离线保存、防回滚、可靠补传及权威回执处理，本项目只定义外部可观察行为、接口契约、安全约束和验收标准。



硬件供应商自行选择满足规范的内部实现。



已有宿主验证及硬件参考模型继续保留，不改变历史证据等级，不将其解释为硬件研发授权。

## 4. ENG-002G-04 计划修订

CP-06 调整为“硬件接入能力要求及协议符合性验收规范”。



不再将 MCU RAM 分配、NOR 物理存储布局及具体芯片选型作为本项目研发任务。



CP-01～05 聚焦通信接口及软件侧契约。

## 5. 执行要求

将本补充约束完整归档至 ENG-002G-04 TASK.md，并同步任务计划、工作台账及相关恢复入口。



如 CP-000 已提交，则通过追加式提交持久化本约束，不改写历史提交。



核对现行 C-01～06、ADR、ACR、DEC 及 BLOCK 登记。如发现正式约束与本次边界存在冲突，仅报告并提交主控审议，不得擅自修改正式登记。



DEC-001～004 保持 PENDING，原有 BLOCKED、NOT_RUN、EVIDENCE_PARTIAL 保持原状态。



本补充约束不构成正式协议冻结、生产实施或解除阻断授权。



完成后暂停，等待 CP-01 专项技术决定。


---

# ENG-002G-04 / CP-01 正式执行指令

## 1. 项目负责人批准原文

我批准接受 ENG-002G-04 CP-000 工程交付验收及研发边界补充记录。

我有限接受 DEC-001 的基础帧结构候选方向：AA55 前导、72字节固定帧头、34字节固定帧尾、小端字段、总长106+PayloadLength、4096字节候选上限及Major/Minor版本机制。

授权 Codex 依据 CP-01 指令开展候选契约完善和软件侧独立符合性验证。

本次不批准 DEC-001 正式定版，不批准 CRC/HMAC 最终参数、跨链路正式配置、生产实施或硬件研发。DEC-001～004继续PENDING，全部BLOCK、NOT_RUN、EVIDENCE_PARTIAL保持原状。

CP-01完成后须暂停并提交主控独立审核，不自动进入CP-02。

批准日期：2026-12-04（Asia/Shanghai）。

## 2. 执行基线

- 仓库：weeleng/car_weight
- 正式目标分支：master-jdk17
- 正式目标预期 SHA：5196f594336c70b00c62c6ea40574593acf07f48
- 任务：ENG-002G-04
- 任务分支：engineering/eng-002g-04-dec-001
- 原 CP-000：00d5c22a737be851d90e3064977c90d35ba0ba1a
- 本次执行起始 HEAD：c87ae316771e8627e356034faa29c7ea61a86acb
- 当前授权检查点：CP-01

实际核对远端分支、提交关系、工作区、暂存区及未跟踪文件。

如 SHA 不一致、存在未预期修改或授权冲突，暂停并报告，不得擅自 rebase、覆盖或合并。

## 3. 会话恢复

按照仓库 AGENTS.md、工程工作流及 session-recovery.md 恢复任务。

重点读取：

- ENG-002G-04 的 TASK、PROGRESS、CHECKPOINT、EVIDENCE、DELIVERY。
- decision-working-register.md。
- source-index.md。
- ENG-002G-03 的 DEC-001-candidate-contract.md。
- DEC-001-approval-brief.md。
- approval-traceability-matrix.md。
- cross-end-contract-matrix.md。
- G-01 原始协议设计。
- G-02 验证报告。
- V1 验证报告及原始证据。
- C-01～06 及正式 DEC、ADR、ACR、BLOCK 登记。

将本次批准原文追加归档至 TASK.md，并更新议题台账。

批准状态须明确区分候选方向有限接受与正式技术批准。

## 4. 强制研发边界

本项目仅负责软件系统研发、硬件接入通信协议、软件侧模拟器及协议符合性验证。

不得开展：

- MCU、ADC、NOR Flash、蓝牙模块选型。
- PCB、电路及机械结构设计。
- STM32 或其他 MCU 固件研发。
- 底层硬件驱动开发。
- 硬件内部存储布局、磨损均衡或 RAM 分配设计。

硬件供应商负责内部实现及设备符合性证明。

历史 C 语言宿主验证程序可以作为独立协议参考实现，不属于生产固件。

DEC-004 涉及硬件内部设计的候选分析由供应商负责落实。本项目定义外部可观察行为及验收要求，不改变正式登记或原有阻断。

## 5. CP-01 候选技术基线

采用以下有限接受的候选方向：

| 项目 | 候选值 |
|---|---|
| Magic | AA 55 |
| HeaderLength | 72 B |
| TrailerLength | 34 B |
| 多字节整数 | Little Endian |
| 总帧长 | 106 + PayloadLength |
| 最小结构帧长 | 106 B |
| 最大候选帧长 | 4096 B |
| PayloadLength | 0～3990 B |
| 版本机制 | Major/Minor |
| 初始候选版本 | 1.0 |

最小结构帧长不代表所有消息均允许空载荷。

4096 B 为候选协议总帧长上限，不代表所有通信链路必须支持该长度。

本检查点不批准最终 CRC/HMAC 算法、密钥机制、链路参数或生产协议冻结。

## 6. 工作内容

### 6.1 基础帧结构

基于已有候选契约，逐字段复核：

- 字节偏移。
- 字段长度。
- 数据类型。
- 字节序。
- 取值范围。
- 保留值。
- 必填条件。
- 字段间一致性。
- 版本兼容要求。

核对固定头、载荷、CRC 字段及认证字段的连续性，确保无重叠、无遗漏。

不得无依据新增或删除字段。

### 6.2 字段语义矩阵

区分以下消息类别：

- 未认证引导消息。
- 已认证会话控制消息。
- 原始业务事件。
- 历史事件补传。
- 普通遥测。
- 传输确认。
- 权威业务回执。
- 配置及错误消息。

重点核对 BoardID、Epoch、EventSeq、TransportSeq、会话标识及 KeyVersion 的适用条件。

不得将所有消息统一解释为持久业务事件。

消息编号、最终权限及认证规则留待 CP-02。

### 6.3 长度与解析边界

明确：

- TotalLength 与 PayloadLength 的交叉校验。
- 最小、最大及越界长度。
- 无符号整数处理。
- 整数溢出防护。
- 半包、粘包及噪声处理。
- 内嵌 AA55 的处理。
- 非法长度及损坏帧后的有界重同步。
- 未知版本及未定义字段的隔离。

本阶段仅定义解析原则，不冻结 RS485 或 BLE 超时、缓冲及重试参数。

### 6.4 版本兼容

建立 Major/Minor 候选兼容矩阵，覆盖：

- 同版本通信。
- 不同 Minor 版本。
- 未知 Major 版本。
- 未定义 Flags。
- 未知消息类型。
- 未知必需字段。
- 能力不匹配。
- 协商失败及禁止静默降级。

不得假定不同 Minor 版本天然兼容。

未经验证的能力信息不得直接开放业务或降低安全要求。

### 6.5 原始事件与传输包装

明确区分：

- VWCP 传输帧。
- 稳定业务事件身份。
- 原始事件字节。
- 原始事件封印。
- 会话认证字段。
- 权威业务回执。

跨会话、重传及 Android/PDA 切换不得改变原始事件身份、原始字节及封印。

不将4096 B传输帧上限直接等同于设备单条原始事件存储能力。

涉及 DEC-002～004 的最终语义仅登记依赖，不得越权批准。

### 6.6 软件侧独立验证

优先复用已有 V1 验证工程、Java/C/Python 向量和测试证据。

根据本检查点新增或澄清的断言执行必要的定向测试，包括：

- 106 B 结构边界。
- 4096 B 最大帧。
- 105 B、4097 B 非法边界。
- TotalLength 与 PayloadLength 不一致。
- 截断帧。
- 逐字节输入。
- 半包与粘包。
- 内嵌前导。
- 错误版本。
- 保留字段。
- 非法事件身份。
- 损坏帧后的解析恢复。
- 原件与传输会话分离。

涉及 CRC/HMAC 的测试沿用现有实验参数，仅用于候选帧验证，不代表算法最终批准。

如发现候选契约与已有实现存在冲突，记录真实差异及影响，不得通过放宽断言制造 PASS。

## 7. 建议交付文件

在 docs/engineering/tasks/ENG-002G-04/ 下建立：

- CP-01-frame-layout.md
- CP-01-field-constraints-matrix.md
- CP-01-version-compatibility-matrix.md
- CP-01-validation-report.md
- CP-01-review-issues.md
- evidence/cp-01/

文件名称可按仓库现行规范合理调整。

测试证据包括实际命令、工具链、测试源码版本、退出码、JUnit XML、日志、向量及 SHA-256 清单。

保留全部历史证据，不覆盖 V1～V5。

## 8. CP-01 验收标准

| 编号 | 验收内容 |
|---|---|
| AC-G04-01-01 | 起始基线、恢复及负责人授权归档 |
| AC-G04-01-02 | 研发边界及修改范围符合授权 |
| AC-G04-01-03 | 完整帧布局、偏移及长度一致性 |
| AC-G04-01-04 | 字段语义及适用条件矩阵 |
| AC-G04-01-05 | 长度边界及异常帧解析规则 |
| AC-G04-01-06 | Major/Minor 兼容及禁止降级规则 |
| AC-G04-01-07 | 原始事件与传输会话分离 |
| AC-G04-01-08 | 跨语言候选向量一致性 |
| AC-G04-01-09 | 必要的定向正反例验证 |
| AC-G04-01-10 | 跨 DEC 依赖及待决议题完整登记 |
| AC-G04-01-11 | 证据持久化、哈希、链接及敏感信息检查 |
| AC-G04-01-12 | 检查点提交、远端回读及人工审核交接 |

逐项给出 PASS、FAIL、BLOCKED、NOT_RUN 或 N/A，并提供证据。

不得将候选宿主验证解释为真实设备或生产系统验收。

## 9. 修改范围

允许：

- ENG-002G-04 任务目录。
- 必要的项目状态与任务台账更新。
- 已有独立验证工程中与 CP-01 直接相关的测试及参考实现。

验证工程修改须单独列出路径、必要性及影响。

禁止修改：

- 正式 ADR、ACR、DEC、BLOCK 登记。
- 历史任务原始证据。
- 生产 Java、Gateway、Android、PDA 代码。
- 生产数据库迁移及部署配置。
- 硬件及生产固件。

如涉及 C-01～06 正式约束变更，暂停并提交主控审议。

## 10. 提交及暂停

完成后更新：

- TASK.md
- PROGRESS.md
- CHECKPOINT.md
- EVIDENCE.md
- DELIVERY.md
- decision-working-register.md

执行范围检查、git diff --check、链接及锚点检查、敏感信息检查、证据哈希检查。

提交 CP-01 并推送独立任务分支。

实际查询远端 HEAD，按固定 SHA 回读关键文件。

ENG-002G-04 保持 IN_PROGRESS，CP-01 进入 PAUSED，等待主控独立审核。

不得创建最终 Draft PR，不得自动开始 CP-02，不得合并。

## 11. 最终交付报告

按以下顺序输出：

A. 总体执行结论。

B. 批准归档及实际起始 SHA。

C. 研发边界检查。

D. 基础帧结构及字段矩阵。

E. 长度与解析规则。

F. 版本兼容矩阵。

G. 原始事件与传输包装边界。

H. 定向验证结果及证据。

I. 12 项验收矩阵。

J. 待决议题、跨 DEC 依赖及供应商符合性要求。

K. 全部修改路径。

L. 实际提交 SHA、远端 HEAD 及恢复入口。

M. CP-02 待主控讨论事项。

## 12. 最终状态约束

DEC-001～004 继续 PENDING。

正式 ADR、ACR、BLOCK-001～007 保持原状态。

既有 BLOCKED、NOT_RUN 和历史 EVIDENCE_PARTIAL 保持原状态。

本检查点不构成正式协议冻结、生产实施、硬件研发或解除阻断授权。