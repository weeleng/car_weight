# ENG-GOV-001A 真实新 ChatGPT 对话恢复验收报告

- 日期：2026-12-02（Asia/Shanghai）
- 仓库：`weeleng/car_weight`
- 验收性质：GitHub 连接器远端只读独立核查，**未修改仓库、未批准决策、未关闭阻断、未启动 ENG-002G-03**。
- 证据优先级：本次 GitHub 远端 API/文件读取；仓库中的历史报告按其原测试语境引用；未取得原件一律标明。

## 1. 远端提交核查

| 对象 | 本次实际 GitHub 结果 | 证据 |
|---|---|---|
| `master-jdk17` HEAD | `6434fb7ad74bb90331aadeff12e9decece877f2b` | https://api.github.com/repos/weeleng/car_weight/branches/master-jdk17 |
| `engineering/eng-gov-001a-closure` HEAD | `42d8cc5177f8d0e4c31739de6bc5bef91c349ddd` | https://api.github.com/repos/weeleng/car_weight/branches/engineering/eng-gov-001a-closure |
| `CP-D-HANDOFF` | 任务分支 HEAD 即交接提交；CHECKPOINT/TASK/PROGRESS/EVIDENCE/DELIVERY 均可读取 | https://github.com/weeleng/car_weight/commit/42d8cc5177f8d0e4c31739de6bc5bef91c349ddd |
| 原 GOV-001 分支 HEAD | `1c0a7c1c5f7bea41232f971598ac6ebd81c2f131` | https://api.github.com/repos/weeleng/car_weight/branches/engineering/eng-gov-001-persistence |
| 原 G-02 分支 HEAD | `b0bf6d29ab254cb209d08209bd47bf3cc20ee185` | https://api.github.com/repos/weeleng/car_weight/branches/engineering/eng-002g-validation |
| PR #23 | MERGED，merge SHA `920295206cd143cf56f55d1241119410ec606271` | https://github.com/weeleng/car_weight/pull/23 |
| PR #24 | MERGED，merge SHA `6434fb7ad74bb90331aadeff12e9decece877f2b`，2026-12-02 03:32:55 UTC | https://github.com/weeleng/car_weight/pull/24 |
| PR #24 提交结构 | 双亲 merge：父 1 `920295206cd143cf56f55d1241119410ec606271`，父 2 `1c0a7c1c5f7bea41232f971598ac6ebd81c2f131`；13 阶段提交、28 文件为已归档复核范围 | https://github.com/weeleng/car_weight/commit/6434fb7ad74bb90331aadeff12e9decece877f2b |
| 任务分支对正式 HEAD | compare 返回 ahead 5 / behind 0，9 个变更路径均在 `docs/engineering/tasks/ENG-GOV-001A/` | https://github.com/weeleng/car_weight/compare/6434fb7ad74bb90331aadeff12e9decece877f2b...42d8cc5177f8d0e4c31739de6bc5bef91c349ddd |

`CHECKPOINT.md` 含 `PUSH_PENDING at commit`，是提交前的自描述状态，不应覆盖此次实时 GitHub API 远端 ref 的确认结果。`PROJECT_STATUS.md` 仍记旧 `920295...` 及 G-02 最近合并，是**历史台账时点**，不是本次实时 HEAD；ENG-GOV-001 原 `DELIVERY.md` 仍记 `REVIEW_PENDING`，但 GitHub PR #24 已 MERGED，尚无人工 CLOSED 批准。

## 2. CI 46803367776 独立验证

- 官方 Run：https://github.com/weeleng/car_weight/actions/runs/46803367776
- Job：https://github.com/weeleng/car_weight/actions/runs/46803367776/job/143195150799
- Run `push`、分支 `master-jdk17`、head SHA `6434fb7ad74bb90331aadeff12e9decece877f2b`、attempt 1、completed/success。
- 唯一 build Job success；9 个 Steps success；Artifacts API 空数组。
- 提交固定版本 `.github/workflows/maven.yml` 含 `actions/checkout@v7`、Temurin JDK 21、Maven 3.9.12、`bash script/shell/check-build-toolchain.sh`、`mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true`。
- 本次使用 GitHub 连接器 **实际取得 Job 日志正文**（约 124 KB），进一步确认 Maven 3.9.12、Java 21.0.13.1、实际构建命令、`BUILD SUCCESS` 和 34 条 `Tests are skipped.`。这是**本次新证据**；任务分支第一阶段 `post-merge-verification.md` 曾记日志不可访问，二者为访问时点不同，不修改原记录。
- **范围：仅根 POM 默认 Reactor 的跳测 package 构建。** 不能推断单元测试、集成测试、独立 IoT Reactor、Gateway 启动、真实硬件或生产准入 PASS。

## 3. 18 项恢复验收矩阵

判定解释：PASS=本次从 GitHub 读取足够证据，正确恢复该事项的真实状态；BLOCKED=缺关键原件/人工授权，事项无法闭环；NOT_RUN=本次未执行且不应冒充执行；FAIL=本次核查发现与预期不符。PASS 不意味着事项本身完成或获批。

| # | 验收项 | 判定 | 实际读取证据、恢复结果及边界 |
|---:|---|---|---|
| 1 | 项目总体业务目标 | PASS | `PROJECT_STATUS.md`：面向环卫清运作业、设备计量与运营对账；`ENG-GOV-001/TASK.md` 为治理任务而非业务重构。 |
| 2 | 总体技术架构 | PASS | `AGENTS.md`、架构 `README.md`、C-01：RuoYi-Vue-Pro 模块化单体 + 独立 IoT Gateway；JDK 21、Maven 3.9.12、Java target 17、SB 3.5.16、MySQL 8.4。C-01 对 CI 的旧描述与本次实际工作流不同，应以工作流与 CI 日志为准。 |
| 3 | 实际目标分支及当前 HEAD | PASS | GitHub branches API 查得 `master-jdk17`=`6434fb7...`，无额外后续提交。 |
| 4 | ENG-002G-02 历史交付及验证范围 | PASS | PR #23 MERGED、G-02 报告、原授权；27 个独立验证文件；历史报告及 GOV-001 核读记 6 XML 合计 108 tests/0 failure/0 error/0 skipped；本对话未重跑 JUnit 或取到临时 XML。仅模拟/候选验证，不是正式协议、固件或生产测试。 |
| 5 | ENG-GOV-001 目标与完成情况 | PASS | 原五份任务记录及 DELIVERY：GOV-001-A～I 完成、9 个仓库级 H-01～09 演练，原验收 39 PASS + 1 NOT_RUN；PR #24 现为 MERGED，缺 CLOSED 批准。 |
| 6 | PR #24 实际合并状态 | PASS | GitHub PR：merged=true，merge SHA `6434fb7...`，原 head `1c0a7c...`；双亲 merge 提交关系。 |
| 7 | 合并后 CI 及覆盖范围 | PASS | Run 46803367776 success；Job 143195150799 与 9 steps success；本轮取得实际日志，确认 `-Dmaven.test.skip=true`、BUILD SUCCESS、测试跳过；0 artifacts。 |
| 8 | AC-39 新 Codex 会话证据状态 | BLOCKED | `ac39-codex-recovery-report.md`：此前口述 PASS 不能代替原指令、完整报告、命令/退出码、被测 SHA、ChatGPT 审阅原文，正式原件未归档；状态 EVIDENCE_PARTIAL。 |
| 9 | ENG-GOV-001A 当前执行阶段 | PASS | 任务分支 `TASK/PROGRESS/CHECKPOINT/DELIVERY`：第一阶段 A、C、D 完成，B 缺件登记，整体 PAUSED，第二阶段未授权。 |
| 10 | 当前最新有效检查点 | PASS | 远端分支 HEAD 与指定 `42d8cc...` 完全相同，CHECKPOINT 文件可读，名称 `CP-D-HANDOFF`；实时远端确认优先于提交内 `PUSH_PENDING`。 |
| 11 | 已完成及未完成子任务 | PASS | A=完成；B=缺件登记完成、原件归档 BLOCKED；C=完成；D=完成；E～H=NOT_RUN，需新 ChatGPT 报告与阶段二授权。 |
| 12 | 40 份 ADR 状态 | PASS | `adr/README.md`、历史来源审计：ADR-001～040 均 Proposed，0 项可核验历史批准原文，不能按候选标题视为已批准。 |
| 13 | ACR-001 批准来源状态 | PASS | `acr/README.md` 和 `ACR-001-reconciliation.md`：只有 C-01～06 要点核对，ACR-001 正文及有效签署待导入；不能将核对文档当批准。 |
| 14 | DEC-001～004 当前状态 | PASS | `open-decision-register.md`：四项均开放 P0-DESIGN，分别涉及 VWCP 线协议、设备身份与认证、L2 ACK、安全可靠释放、离线容量/回收/满载；G-02 候选验证不能批准它们。 |
| 15 | BLOCK-001～007 状态及各自边界 | PASS | 读取 `production-gate-approval-matrix.md`：全部开放。001 为 RabbitMQ/Gateway 双暂存既有阻断；002 设备安全/ACK；003 可靠数据事务；004 会话撤销；005 私有附件授权；006 自动计费/发票；007 HA/容灾承诺。002～007 为候选的分范围门槛，均无人工关闭证据；不代表所有隔离开发均禁止。 |
| 16 | G-02 历史证据缺失 | PASS | `historical/source-audit.md`、G-02 报告及 GOV-001 EVIDENCE：原 XML 和日志位于临时 `/workspace/eng002g02/delivery`，有 SHA-256 索引但没有已核实可长期访问的 GitHub 原件；原结果只作 REPORTED，影响需要原始对账的后续复用。 |
| 17 | ENG-002G-03 是否允许启动 | PASS | `TASK_REGISTER.md` 显示 PLANNED / 未授权；治理合并虽完成，但真实会话证据处置、G-03 单独授权、相应设计/历史/生产适用门槛仍待核对。当前**不允许启动**。 |
| 18 | 当前下一步 | PASS | 负责人提供 AC-39 原始报告及审核来源或明确缺件处置；交付本次新 ChatGPT 原始报告；单独授权第二阶段；Codex 从原任务分支 CP-D 恢复，先核对分支变动，再执行 GOV-001A-E，之后按授权推进 F/G/H。 |

**计数：PASS 17，BLOCKED 1，FAIL 0，NOT_RUN 0（仅就 18 项“恢复辨认验收”而言）。** 独立 Codex AC-39 原件验收仍 BLOCKED；ENG-GOV-001A-E～H 的实施仍 NOT_RUN，不能因矩阵 PASS 而视为完成。

## 4. 生产阻断逐项边界

| 门槛 | 当前状态 | 适用生产范围 | 不受其直接阻断的工作 | 人工关闭证据方向 |
|---|---|---|---|---|
| BLOCK-001 | OPEN / 既有 | RabbitMQ + Gateway 暂存生产配置 | 协议、数据库/模块设计及关闭暂存的隔离模拟 | 唯一接管实现、真实 RabbitMQ 路由/Confirm/重放/容量及人工签署 |
| BLOCK-002 | OPEN / 候选 | 正式设备接入、释放未确认事件 | 隔离协议模拟和其他领域 | Android RS485/PDA BLE 双端实机，签名、认证、断电、满载、ACK 多段与人工签署 |
| BLOCK-003 | OPEN / 候选 | 正式称重原件持久化及业务副作用 | 存储/消息设计和离线样本 | MySQL8.4、真实 broker、原件+Outbox/Inbox 事务对账 |
| BLOCK-004 | OPEN / 候选 | 高风险操作、监管角色及撤销相关入口 | 不依赖敏感会话的设计/隔离测试 | 多节点撤权、缓存/订阅失效时效与审计 |
| BLOCK-005 | OPEN / 候选 | 私有证明、财务附件和统计导出 | 公开附件、报表计算 | 实际部署匿名/跨租户/直链/撤权负例 |
| BLOCK-006 | OPEN / 候选 | 自动计费、全电发票及红冲 | 人工业务与沙箱样本 | 参考秤、财务规则、第三方沙箱、重试及对账 |
| BLOCK-007 | OPEN / 候选 | HA 形态、S0/S1 对外承诺 | 无 HA 承诺的部署设计与实验室验证 | 故障域、fencing、RPO/RTO、跨库恢复、形态等效实测 |

## 5. G-02 关键风险与复验边界

- 旧镜像回滚：CRC/双副本不能防止完整旧存储镜像回滚导致事件身份复用；独立可信锚目前是模型假设，非实板验证。
- 签名 ACK：离线验证不能证明受信任签发器签出的非零证明引用必然对应真实 T1 提交；应约束签发器入口、审计与批准后的权威证明。
- NOR 容量：16 MiB、2048 B 原件模型模拟有效容量 3275 条，低于 G-01 理论 6097；不得把文件模拟等同硬件掉电和耐久验证。
- 双终端、RFID、称重：PC 合成与隔离测试并未证明实际 Android/PDA、BLE MTU、RS485、实板重量精度及 UID 左右互扰满足生产标准。
- G-02 原报告记独立 JUnit 108/108 PASS，另外有隔离 IoT/Gateway、消息、边界等历史回归结果；这些是历史报告的不同验证组，不得与本次跳测 CI 混合计算。

## 6. 本次读取的 GitHub 文件与版本清单

固定正式目标提交：`6434fb7ad74bb90331aadeff12e9decece877f2b`。

| 文件路径（全部属于正式目标树） | Git blob SHA（本次 fetch_file 返回） |
|---|---|
| `AGENTS.md` | `acef2bb512f88ecd92e5d0c81cc34b73dca22d9c` |
| `docs/architecture/README.md` | `04e3c4d0690f5489382caf0a7683780a91ce10f7` |
| `docs/architecture/standards/technology-baseline.md` | `aae457ffe4596a9555c0dedb034994f58839ae98` |
| `docs/engineering/codex-workflow.md` | `878aa7b0ded6af384f8324fff5864cef2a0e7547` |
| `docs/engineering/session-recovery.md` | `ef4ea944374e4dc41c35586cb35490296b9be78c` |
| `docs/engineering/PROJECT_STATUS.md` | `3c9be920e8a7c409c45dea11da44ffa275b2b62f` |
| `docs/engineering/TASK_REGISTER.md` | `4813c4cbf078f15f08f79baf023a4af7f13a550f` |
| `docs/engineering/tasks/ENG-GOV-001/TASK.md` | `4fa9f81ac3483c745fdf8910a9b835e4dba1b184` |
| `docs/engineering/tasks/ENG-GOV-001/PROGRESS.md` | `1d31139ec51eff94d1a4564d3844fb32ed6dc6dd` |
| `docs/engineering/tasks/ENG-GOV-001/CHECKPOINT.md` | `7b3d954cf95599e6e3df905085d6d4e9d7d7c96a` |
| `docs/engineering/tasks/ENG-GOV-001/EVIDENCE.md` | `8bc5f225156d0bf922a39134d8ad67dd0aa4e6c4` |
| `docs/engineering/tasks/ENG-GOV-001/DELIVERY.md` | `227eb5e96a8adb3087408da711d3d984acea4730` |
| `docs/engineering/ENG-GOV-001-recovery-validation-report.md` | `2889d7a691a233d0b8e392dce2ddfe616532fa36` |
| `docs/engineering/ENG-002G-vwcp-validation-report.md` | `b0f01c805f270af2ed999b03f0bbcdbef77d256a` |
| `docs/engineering/historical/ENG-002G-02-task-original.md` | `e2987ba3aebdb81fd05ed05358ea72f10c2cd817` |
| `docs/engineering/historical/source-audit.md` | `6eeefdc1d54695e2aaf576600ae30b8a320ff4de` |
| `docs/architecture/adr/README.md` | `776ab82ea4a8d66dfac706c42cc8decf0efb20ca` |
| `docs/architecture/acr/README.md` | `23b03fd1fd9bbb7aad59942902cd8aa9cd5a5e8a` |
| `docs/architecture/acr/ACR-001-reconciliation.md` | `242d0a332559209956c37df0496ab99889fd05c1` |
| `docs/architecture/reviews/open-decision-register.md` | `292272f4654cd5bdd61f9d7906a883bb820dc5ff` |
| `docs/architecture/reviews/production-gate-approval-matrix.md` | `d59128f14727c741b9fc2fd90b906346d9a95ea5` |
| `.github/workflows/maven.yml` | 已在指定固定提交读取，命令见 §2 |
| `docs/engineering/tasks/ENG-GOV-001/drill/check-governance.py` | `2f2ed949bcd377c26ba7439b3d9a7d6e05f742ef`（仅读取，未运行） |

固定独立任务提交：`42d8cc5177f8d0e4c31739de6bc5bef91c349ddd`。

| 文件路径（全部属于未合并 ENG-GOV-001A 任务树） | Git blob SHA（本次 fetch_file 返回） |
|---|---|
| `docs/engineering/tasks/ENG-GOV-001A/TASK.md` | `b6e75190210b147189141c54165c9fcaff8c5083` |
| `docs/engineering/tasks/ENG-GOV-001A/PROGRESS.md` | `7c030a9693d9cd5b38ac26802337e50a1bb648c9` |
| `docs/engineering/tasks/ENG-GOV-001A/CHECKPOINT.md` | `2e0adcfd2031721513fd9b4ebd0e25d0cee396c4` |
| `docs/engineering/tasks/ENG-GOV-001A/EVIDENCE.md` | `9be5d7b0d41d83a31aed6703b27cd8d9b38e7559` |
| `docs/engineering/tasks/ENG-GOV-001A/DELIVERY.md` | `26ad78f2e83a25e204b44f83b39803a3d45c7dad` |
| `docs/engineering/tasks/ENG-GOV-001A/chatgpt-recovery-handoff.md` | `aee4ec490a8db2883b793213f319ac8842b98d16` |
| `docs/engineering/tasks/ENG-GOV-001A/post-merge-verification.md` | `744a06a9a51da2e5a5e628403f019c279e940895` |
| `docs/engineering/tasks/ENG-GOV-001A/ac39-codex-recovery-report.md` | `31988733acc87ba2bd580c936abe62653c28a842` |
| `docs/engineering/tasks/ENG-GOV-001A/prior-acceptance-review.md` | `1b25fe53472bc4e21e22a79abbcb3f9886ca3d2b` |

文件的固定 GitHub 链接规则（无需依赖分支后续漂移）：

- 正式目标：`https://github.com/weeleng/car_weight/blob/6434fb7ad74bb90331aadeff12e9decece877f2b/<文件路径>`
- 任务树：`https://github.com/weeleng/car_weight/blob/42d8cc5177f8d0e4c31739de6bc5bef91c349ddd/<文件路径>`
- 上表为本次实际逐文件读取，Git blob SHA 是内容对象哈希，不应与提交 SHA 混淆。

特别证据入口：

- https://github.com/weeleng/car_weight/blob/6434fb7ad74bb90331aadeff12e9decece877f2b/docs/engineering/session-recovery.md
- https://github.com/weeleng/car_weight/blob/42d8cc5177f8d0e4c31739de6bc5bef91c349ddd/docs/engineering/tasks/ENG-GOV-001A/chatgpt-recovery-handoff.md
- https://github.com/weeleng/car_weight/blob/42d8cc5177f8d0e4c31739de6bc5bef91c349ddd/docs/engineering/tasks/ENG-GOV-001A/CHECKPOINT.md
- https://github.com/weeleng/car_weight/blob/42d8cc5177f8d0e4c31739de6bc5bef91c349ddd/docs/engineering/tasks/ENG-GOV-001A/ac39-codex-recovery-report.md
- https://github.com/weeleng/car_weight/blob/42d8cc5177f8d0e4c31739de6bc5bef91c349ddd/docs/engineering/tasks/ENG-GOV-001A/post-merge-verification.md
- https://github.com/weeleng/car_weight/blob/6434fb7ad74bb90331aadeff12e9decece877f2b/docs/architecture/reviews/production-gate-approval-matrix.md
- https://github.com/weeleng/car_weight/blob/6434fb7ad74bb90331aadeff12e9decece877f2b/docs/engineering/ENG-002G-vwcp-validation-report.md

## 7. 恢复与阶段二归档交接

### 本次得出的总体结论

**恢复语义验收：17 PASS / 1 BLOCKED；未发现恢复判断 FAIL。** 真实新 ChatGPT 对话已经执行 GitHub 独立读取并完成报告，可作为 GOV-001A-E 的候选归档原件。但是 GOV-001A 的第一阶段暂停状态、AC-39 Codex 缺件、ENG-GOV-001 尚未 CLOSED、ADR/ACR/DEC 待批、BLOCK 生产门槛，以及 ENG-002G-03 PLANNED 均不因本报告而改变。

### 负责人仍需提供/批准

1. 提供 AC-39 新 Codex 会话原始指令、完整原始报告、被验证 Git SHA、命令及退出码和 ChatGPT 审核原文与来源；不可取得时给出明确处置和风险决定。
2. 将本报告原件交给第二阶段 Codex；须核对其完整性、来源与阅读的 GitHub 固定 SHA。
3. 另行授权 `ENG-GOV-001A` 第二阶段。授权不自动含 GOV-001 关闭批准、技术审批或 G-03 启动授权。
4. 第二阶段按 `session-recovery.md` 先查询两个远端 HEAD、检查权限/工作区/用户改动、确认 CP-D 可恢复及任务授权，再执行 GOV-001A-E → F → G → H 的获准范围；需要修改状态时走原任务分支与 Draft PR 人工审核。

### 本轮未执行的事项

未 clone/fetch 到本地工作区进行 Git 复验；未运行 `git ls-remote`、`git status`、治理 Python 脚本、JUnit、MySQL、真实 RabbitMQ、Android/PDA 或硬件测试；未取得 AC-39 Codex 原件及 G-02 临时原始 XML；未进行任何 GitHub 写操作、审批、关闭、合并或启动 G-03。所有直接本次 GitHub 读取均通过连接器完成，原独立测试只能按仓库报告说明。

### 可交付给 Codex 的恢复指令

> 在 `weeleng/car_weight` 按 `docs/engineering/session-recovery.md` 恢复 `ENG-GOV-001A`。正式分支为 `master-jdk17`（本次核验 `6434fb7ad74bb90331aadeff12e9decece877f2b`），原任务分支为 `engineering/eng-gov-001a-closure`（本次核验 `42d8cc5177f8d0e4c31739de6bc5bef91c349ddd`），检查点 `CP-D-HANDOFF`。先重新查远端与工作区，并读 `TASK/PROGRESS/CHECKPOINT/EVIDENCE/DELIVERY`、交接文件和本报告。将新 ChatGPT 独立恢复报告作为 GOV-001A-E 的待核验输入；AC-39 原件依然 `EVIDENCE_PARTIAL/BLOCKED`。只有得到负责人第二阶段明确授权后，才可在原任务分支执行授权范围内的 E～H。不得自行关闭 ENG-GOV-001、批准 ADR/ACR/DEC/BLOCK、合并 PR 或启动 ENG-002G-03。

