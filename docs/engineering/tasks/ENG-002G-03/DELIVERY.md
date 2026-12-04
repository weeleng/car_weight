# ENG-002G-03 交付

**当前状态为 REVIEW_PENDING。** CP-FINAL 已完成，[Draft PR #26](https://github.com/weeleng/car_weight/pull/26) 已创建，等待独立复审及负责人另行决定是否合并。当前交付以 [A～P 最终交付报告](#eng-002g-03-最终交付) 为准。

## CP-000 至 CP-07 历史阶段交付记录

以下记录反映各检查点当时的进度。各阶段的待办及审核等待描述均按当时的时点理解。

基线 e51025c9082cfaa0cea57a9f731875342fad4a9b，目标 master-jdk17，任务分支 engineering/eng-002g-03-decision-preparation。
CP-000 当时的交付为 [CP-000](CHECKPOINT.md) 所列五份初始化记录。完整范围及验收见[授权](TASK.md)。G03-00～07、CP-FINAL 和最终审批交接待完成。

## G03-00 阶段交付

[批准](../../approvals/APR-GOV-001.md)及[合并后核查](governance-closure-verification.md)已归档。AC-G03-01～08 有本阶段证据。G03-00 时，专项设计、定向复验、硬件验收和最终评审交接待后续阶段。

## G03-01 阶段验收

| 条目 | 结果 | 依据 |
| --- | --- | --- |
| AC-G03-09 | PASS | [设计、授权、工程树、报告及索引已定位](evidence-baseline.md)；历史运行 REPORTED，证据 EVIDENCE_PARTIAL。 |
| AC-G03-10 | PASS | [17 项逐项映射](approval-traceability-matrix.md)。 |
| AC-G03-11 | PASS | [按决定分阶段的最小复验及证据计划](targeted-validation-plan.md)。 |

CP-01 为文档与证据核查阶段。在 CP-01 时，正式验证及最终 Draft PR 待后续阶段；旧镜像、签发证明、NOR 容量风险均已登记。断电、四端真机及正式 T1 仍待验收。

## G03-02 阶段验收

| 条目 | 结果 | 依据 |
| --- | --- | --- |
| AC-G03-12 | PASS | [候选协议契约](DEC-001-candidate-contract.md)，参数、传输与数据边界及人工审批问题。 |
| AC-G03-13 | PASS | [V1 定向报告](targeted-validation-report.md)，35 项 JUnit 与独立向量核查。 |

两项 PASS 适用于候选文档和宿主验证。实机、正式云契约及 T1 仍待验收；DEC-001 保持 PENDING。

## G03-03 阶段验收

| 条目 | 状态 | 依据 |
| --- | --- | --- |
| AC-G03-14 | PASS | [身份及凭据生命周期候选](DEC-002-candidate-identity-and-security.md) |
| AC-G03-15 | PASS | [V2 宿主旧镜像与身份风险复验](targeted-validation-v2-report.md)；实板防回滚保证另记 BLOCKED |
| AC-G03-16 | PASS | [历史接收与撤销候选](DEC-002-candidate-identity-and-security.md)及 V2 历史授权夹具；正式授权与持久性尚待验证 |

DEC-002 为 PENDING，阶段提交后等待独立审核。

## G03-04 阶段验收

| 条目 | 状态 | 依据 |
| --- | --- | --- |
| AC-G03-17 | PASS | [ACK 候选契约](DEC-003-candidate-ack-and-durability.md) |
| AC-G03-18 | PASS | 候选明确真实 T1 与签发证明边界；正式实施验收 BLOCKED |
| AC-G03-19 | PASS | [V3 宿主结果](targeted-validation-v3-report.md)及[故障注入矩阵](DEC-003-fault-injection-matrix.md) |

DEC-001～004 保持 PENDING。CP-04 交付后暂停等待独立审核。

## G03-05 阶段验收

| 条目 | 状态 | 依据 |
| --- | --- | --- |
| AC-G03-20 | PASS | [容量表](nor-capacity-model.md)及[V4 宿主跑数](targeted-validation-v4-report.md)，复核 6097 理论、3275 模型。 |
| AC-G03-21 | PASS | [V4](targeted-validation-v4-report.md)的满载、未确认保护、隔离与确认后回收用例。 |

PASS 范围为候选设计和宿主测试。实物实现、两端配额和离线运营目标待验证。CP-05 推送后暂停待审核。

## G03-06 阶段验收

| 条目 | 状态 | 依据 |
| --- | --- | --- |
| AC-G03-22 | PASS | [四端候选契约矩阵](cross-end-contract-matrix.md)覆盖字段、职责及 DEC 依赖。 |
| AC-G03-23 | PASS | [兼容与故障验收计划](cross-end-contract-matrix.md)及[V5 复验](targeted-validation-v5-report.md)，实机和正式系统另行验收。 |

DEC-001～004 均保持 PENDING，CP-06 推送后暂停待审核。

## G03-07 阶段验收

| 条目 | 状态 | 依据 |
| --- | --- | --- |
| AC-G03-24 | PASS | [审批包](G03-decision-approval-package.md)链接 4 份专项材料，每份包含授权规定的 18 项；17 项历史映射逐项闭合至审查输入。 |
| AC-G03-25 | PASS | 正式 ADR、ACR、DEC 路径差异核查；待批与 ACR_REQUIRED 条件已登记。 |
| AC-G03-26 | PASS | BLOCK-001～007 的正式登记与基线一致。 |

本批 10 份文档：四份 DEC 专项材料、汇总审批包、追踪矩阵以及 DELIVERY、EVIDENCE、PROGRESS、CHECKPOINT。原 TASK 仍为完整授权。硬件、正式 T1、签发权限隔离及其他实机测试未执行。在 CP-07 时，CP-FINAL 待汇总 30 项总体验收及 A～P 交付、最终范围/链接/证据/Git 审计、最终检查点、人工审批交接和 Draft PR。该阶段在当时暂停等待独立审核。

# ENG-002G-03 最终交付

## A. 总体结论

状态 REVIEW_PENDING。任务分支候选契约、治理关闭记录、定向验证和四份审批材料已交付，目标为 `master-jdk17`。DEC-001～004 均 PENDING，供项目负责人逐项裁定。正式协议冻结、业务实施和生产准入各有独立流程。

## B. APR-GOV-001

[批准原文](../../approvals/APR-GOV-001.md)对应负责人 2026-12-02 正式治理关闭批准，基线 `e51025c9082cfaa0cea57a9f731875342fad4a9b`。

## C. PR #25 合并后核查

2026-12-02T08:53:30Z 合并至目标基线。两父、12 个提交及 20 个变更路径已核查。CI #11 同 SHA，9 步成功、34 条跳测提示、0 Artifact，仅为默认 Reactor 跳测构建。[治理核查](governance-closure-verification.md)

## D. GOV-001/GOV-001A 关闭

两项均经负责人批准 CLOSED，任务分支已登记。原 GOV-001 39 PASS、1 NOT_RUN；综合 AC-39 PASS；ChatGPT 原矩阵 17 PASS、1 BLOCKED；GOV-001A 原交付 29 PASS。历史 EVIDENCE_PARTIAL 保留，关闭记录待人工合并进入目标树。

## E. 历史证据与 V1～V5

| 阶段 | 实际运行 / PASS / FAIL / ERROR / SKIPPED | 范围 |
| --- | --- | --- |
| [V1](targeted-validation-report.md) | 35 / 35 / 0 / 0 / 0 | 帧、向量、BLE 及测量；另有 C/Python 交叉向量 |
| [V2](targeted-validation-v2-report.md) | 14 / 14 / 0 / 0 / 0 | 身份、旧镜像、历史授权 |
| [V3](targeted-validation-v3-report.md) | 43 / 43 / 0 / 0 / 0 | SQLite 交接、签发反例及场景 |
| [V4](targeted-validation-v4-report.md) | 15 / 15 / 0 / 0 / 0 | NOR 满载、恢复、回收；另有容量模型执行 |
| [V5](targeted-validation-v5-report.md) | 18 / 18 / 0 / 0 / 0 | 双端切换、历史授权、RFID |
| 定向执行记录合计 | 125 / 125 / 0 / 0 / 0 | 含跨阶段重复用例 |

历史 108 项为 REPORTED，六份原始 XML 与三份日志 MISSING，整体保留 EVIDENCE_PARTIAL。当前证据另行校验。[证据基线](evidence-baseline.md) · [最终核查](final-verification.md)

## F. DEC-001

建议 AA55 固定布局、小端和 MODBUS，按实测决定 MTU、超时、最大帧及云 ABI。MTU 23 下 4096 B 需 512 片，实机时限未验证。[审批材料](DEC-001-approval-brief.md)

## G. DEC-002

建议逐板凭据、稳定身份、优先比较非对称封印。双副本 CRC 无法阻止整镜像回滚，硬件防回滚 BLOCKED。需选制造标识绑定、可信锚或隔离恢复、算法和历史授权。[审批材料](DEC-002-approval-brief.md)

## H. DEC-003

建议权威 T1 查证、逐事件签发及板端持久收讫。签名和非零引用无法证明真实 T1，正式 T1 与签发隔离 BLOCKED。需选引用、签发权限、回执编码及 Release。[审批材料](DEC-003-approval-brief.md)

## I. DEC-004

建议不跨扇区并按布局验证容量。2048 B 档位 6097 理想整除，模型扫描 3275。需批准实际配额、离线目标、阈值、停收和人工补录。[审批材料](DEC-004-approval-brief.md)

## J. 四端契约

矩阵定义 STM32、Android、PDA、Gateway 的数据所有权、传输、持久状态、重试和故障边界；宿主验证与真实四端 ABI 分列。[四端契约矩阵](cross-end-contract-matrix.md)

## K. 30 项验收矩阵

[逐项矩阵](final-acceptance-matrix.md)列状态、固定 SHA 证据与判定范围。

## L. 遗留阻断与实机缺口

- BLOCKED：真实 INGEST/T1、部署签发权限隔离、可信硬件防回滚。BLOCK-001～007 保留原登记。
- NOT_RUN：实际 STM32 固件和物理掉电、RS485 转向/噪声、Android/PDA BLE/SPP 与原生缓存/配额、ISO15693 多标签和左右读序、物理 NOR 坏区/寿命/升级、正式 Gateway 与可靠交接。已签发但发送前进程退出的独立故障点仍未运行。
- PENDING：真实跨端 ABI 及迁移、运营负载/离线时长、实际硬件和密钥策略、各专项人工决定。

## M. 文件变更

整个分支限于本任务候选文档与证据，另含授权的项目状态、台账、APR-GOV-001 和两份治理交付追加记录。逐路径见[变更清单](final-changed-paths.txt)。

## N. 检查点及 SHA

| 检查点 | SHA |
| --- | --- |
| CP-000 | `8c07044e6c5baeb21adfed804cec61c046db208f` |
| CP-00-GOV-CLOSED | `747ce71eb88193947f92bcbc3eadbad7caa47735` |
| CP-01 | `316c7ad9c8f2a83a40419e22c5df6578190c1bf9` |
| CP-02 | `6aefdd72e0312ce9a56ab132060d396fbb7b62a9` |
| CP-02 原始日志补录 | `a11dd9116bc7ed43b09eb24a93a04137ffc2ac48` |
| CP-03 | `6d25f9b643030b75fd7b61152568e172b9e271ad` |
| CP-04 | `127228178541d23124a1e4553d2ae97d77837cec` |
| CP-05 | `78d4538670ab7da4ec06fb41212fda9c35982ae5` |
| CP-06 | `b1c660c5abc433405b8ae01e9ed84c687e217b30` |
| CP-07 | `79fbe81c6a3de091a201d3211dd899b2318ab8df` |
| CP-FINAL | `1aeff0d00c1ef5c6f6ef8a7fdf21fab426a836ae` |

CP-FINAL 与交接提交见[检查点](CHECKPOINT.md#cp-final)。最终交接提交自身由 Git 和 Draft PR 的实际 HEAD 定位。

## O. Draft PR

[Draft PR #26](https://github.com/weeleng/car_weight/pull/26) 已创建，目标 `master-jdk17`，任务分支 `engineering/eng-002g-03-decision-preparation`。创建时 head `1aeff0d00c1ef5c6f6ef8a7fdf21fab426a836ae`，本次追加交接记录后以 PR 的实时 head 和任务远端 ref 核实。等待主控独立审核与负责人批准。

## P. 负责人待审批事项

逐项选择 DEC-001 布局和链路/云契约、DEC-002 身份及凭据和回滚规则、DEC-003 T1/签发及 Release、DEC-004 容量和满载策略。每项选择可保持 PENDING 补证、有限接受候选方向，或在触发条件时发起独立 ACR。需另行授权正式接口冻结、实机和业务实施验收。[决策审批包](G03-decision-approval-package.md)


## 项目负责人接受 CP-FINAL 工程交付验收

批准日期为 2026-12-04（Asia/Shanghai）。以下为项目负责人正式批准原文。

> 我批准接受 ENG-002G-03 CP-FINAL 工程交付验收。先修复你指出的两处文档问题，重新审核 PR #26 后再决定合并。请生成给 Codex 的最小修订指令；不批准合并、DEC、协议冻结或解除 BLOCK。

批准范围仅限 CP-FINAL 工程交付验收。PR 合并、DEC 技术批准、协议冻结、正式实施和生产准入仍须另行审批，既有 BLOCK 继续适用。任务保持 REVIEW_PENDING。

本次 JUnit、实机测试及正式集成测试均为 NOT_RUN，修订范围仅为文档。

## 2026-12-04 合并与关闭补记

PR #26 已人工合并，最终原任务 head `a316149500dcc17764a763a5af9a1c89763f7a4e`、合并提交 `50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7`。项目负责人通过 [APR-GOV-002](../../approvals/APR-GOV-002.md) 批准 ENG-002G-03 为 CLOSED。CI #12 默认 Reactor 跳测构建成功。历史证据 EVIDENCE_PARTIAL，技术状态保留。合并事实与 CP-FINAL 已在目标树；本关闭补记在 ENG-002G-03A 任务分支等待评审合并。[核查](../ENG-002G-03A/post-merge-verification.md) · [下一阶段审查入口](../ENG-002G-03A/DEC-001-review-handoff.md)
