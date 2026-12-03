# ENG-002G-03 交付

基线 e51025c9082cfaa0cea57a9f731875342fad4a9b，目标 master-jdk17，任务分支 engineering/eng-002g-03-decision-preparation。
当前交付为 [CP-000](CHECKPOINT.md) 所列五份初始化记录。完整范围及验收见[授权](TASK.md)。G03-00～07、CP-FINAL 和最终审批交接待完成。

## G03-00 阶段交付

[批准](../../approvals/APR-GOV-001.md)及[合并后核查](governance-closure-verification.md)已归档。AC-G03-01～08 有本阶段证据。专项设计、定向复验、硬件验收和最终评审交接待后续阶段。

## G03-01 阶段验收

| 条目 | 结果 | 依据 |
| --- | --- | --- |
| AC-G03-09 | PASS | [设计、授权、工程树、报告及索引已定位](evidence-baseline.md)；历史运行 REPORTED，证据 EVIDENCE_PARTIAL。 |
| AC-G03-10 | PASS | [17 项逐项映射](approval-traceability-matrix.md)。 |
| AC-G03-11 | PASS | [按决定分阶段的最小复验及证据计划](targeted-validation-plan.md)。 |

CP-01 为文档与证据核查阶段。正式验证及最终 Draft PR 待后续阶段；旧镜像、签发证明、NOR 容量风险均已登记。断电、四端真机及正式 T1 仍待验收。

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

本批 10 份文档：四份 DEC 专项材料、汇总审批包、追踪矩阵以及 DELIVERY、EVIDENCE、PROGRESS、CHECKPOINT。原 TASK 仍为完整授权。硬件、正式 T1、签发权限隔离及其他实机测试未执行。CP-FINAL 待汇总 30 项总体验收及 A～P 交付、最终范围/链接/证据/Git 审计、最终检查点、人工审批交接和 Draft PR。当前暂停等待独立审核。
