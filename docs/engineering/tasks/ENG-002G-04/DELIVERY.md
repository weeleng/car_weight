# ENG-002G-04 / CP-000 交付

起始 SHA `5196f594336c70b00c62c6ea40574593acf07f48`。ENG-002G-03A 经 [APR-GOV-003](../../approvals/APR-GOV-003.md) 批准 CLOSED；前置合并已进入目标树，关闭补记在本任务分支。ENG-002G-04 IN_PROGRESS，本检查点完成后 PAUSED。

| 编号 | 判定 | 依据 |
| --- | --- | --- |
| AC-G04-000-01 | PASS | [完整授权](TASK.md)与批准基线、远端和独立检出吻合。 |
| AC-G04-000-02 | PASS | [APR-GOV-003](../../approvals/APR-GOV-003.md)原文与范围已归档。 |
| AC-G04-000-03 | PASS | [PR #27](post-merge-verification.md)双父、同树和 23 路径。 |
| AC-G04-000-04 | PASS | [CI #13](post-merge-verification.md)实际日志与覆盖边界。 |
| AC-G04-000-05 | PASS | [前置关闭补记](../ENG-002G-03A/DELIVERY.md)。 |
| AC-G04-000-06 | PASS | [恢复入口](CHECKPOINT.md)和任务五份记录。 |
| AC-G04-000-07 | PASS | [来源索引](source-index.md)与[议题](decision-working-register.md)。 |
| AC-G04-000-08 | PASS | 正式登记和历史证据保留；[核查](post-merge-verification.md)。 |
| AC-G04-000-09 | PASS | [范围、链接、敏感信息及 Git 检查](EVIDENCE.md)。 |
| AC-G04-000-10 | PASS | 以实际远端 ref 与固定提交文件回读为准；[恢复入口](CHECKPOINT.md)。 |

范围为本任务目录、批准、项目状态与台账，以及前置任务四份追加记录。DEC-001～004 PENDING，BLOCK-001～007、正式 ADR/ACR、真实 T1、签发权限隔离、硬件防回滚与既有 NOT_RUN 均保留。历史 108 项 REPORTED/EVIDENCE_PARTIAL，125 次候选宿主执行含阶段间重复。本轮未重跑、未创建 Draft PR。等待主控审核并授权 CP-01。

## CP-01 最终交付

- A 总体：完成候选契约和宿主证据，任务 IN_PROGRESS，检查点 PAUSED。
- B 批准与起点：[正式执行授权](TASK.md#eng-002g-04--cp-01-正式执行指令)完整追加；起始 `c87ae316771e8627e356034faa29c7ea61a86acb`。
- C 边界：项目限于软件和接入符合性；供应商负责设备及内部实现。原生产路径、架构及历史证据保持。
- D/E 布局与解析：[字段偏移及长度](CP-01-frame-layout.md)与[消息类别约束](CP-01-field-constraints-matrix.md)。
- F/G 版本和原件：[兼容矩阵](CP-01-version-compatibility-matrix.md)和[原件与传输包装](CP-01-field-constraints-matrix.md#原件与传输包装)。
- H 验证：34 项 WireTest 通过，Java/C/Python oracle 一致，均为宿主。[报告](CP-01-validation-report.md)

### I. 12 项验收

| 编号 | 判定 | 依据 |
| --- | --- | --- |
| AC-G04-01-01 | PASS | 授权逐字追加，恢复 SHA 和远端复核通过。 |
| AC-G04-01-02 | PASS | 仅任务文档和独立测试，供应商实现不在范围。 |
| AC-G04-01-03 | PASS | [帧布局](CP-01-frame-layout.md)连续性矩阵。 |
| AC-G04-01-04 | PASS | [字段语义](CP-01-field-constraints-matrix.md)按消息类别。 |
| AC-G04-01-05 | PASS | [边界及解析](CP-01-frame-layout.md#解析边界)及宿主负例。 |
| AC-G04-01-06 | PASS | [候选兼容矩阵](CP-01-version-compatibility-matrix.md)，实机未验。 |
| AC-G04-01-07 | PASS | 重包保留原件、身份、摘要和封印，有独立用例。 |
| AC-G04-01-08 | PASS | [交叉向量](evidence/cp-01/vectors.txt)一致。 |
| AC-G04-01-09 | PASS | [JUnit 原件](evidence/cp-01/TEST-lab.vwcp.WireTest.xml) 34 PASS。 |
| AC-G04-01-10 | PASS | [跨 DEC 与供应商缺口](CP-01-review-issues.md)。 |
| AC-G04-01-11 | PASS | [证据索引](evidence/cp-01/SHA256SUMS)，链接、范围及敏感信息检查。 |
| AC-G04-01-12 | PASS | [检查点](CHECKPOINT.md#cp-01)，以实际推送及回读复核确认。 |

- J 待决：[审查差距](CP-01-review-issues.md)。正式 DEC 全部 PENDING，BLOCK 和历史证据状态保留。
- K 路径：ENG-002G-04 的任务记录、工作台账、CP-01 五份文档和 evidence/cp-01，另含项目状态、任务台账及独立工程的 WireTest.java。
- L 恢复：以独立任务分支的实查 HEAD 与[检查点](CHECKPOINT.md#cp-01)为准。
- M 下一次：CRC/HMAC、密钥与覆盖、消息编号及权限留 CP-02。收到主控专项决定及执行授权后进入。

## CP-02 最终交付

- A 总体：完成安全候选契约与宿主验证，任务 IN_PROGRESS，检查点 PAUSED。
- B 批准：[完整原文](TASK.md#eng-002g-04--cp-02-正式执行指令)已归档，起始 `77486c1fd57babf99a85a89f0b005fc28fd03c81`。
- C 研发边界：软件与供应商接入规范；仅任务记录、治理入口及一个独立测试文件变化。
- D/E/F [CRC 与 HMAC 契约](CP-02-integrity-and-authentication.md)覆盖域、方向、偏移、会话和密钥用途。
- G [19 个 Type 与逐消息约束](CP-02-message-type-register.md)。
- H/I [状态机、权限、重放与错误](CP-02-session-permissions-and-errors.md)。
- J [链路、原件和回执信任域](CP-02-integrity-and-authentication.md#信任域)。
- K [定向验证](CP-02-validation-report.md)，83 次 JUnit 均通过，跨语言向量一致。

### L. 17 项验收

| 编号 | 判定 | 实际依据 |
| --- | --- | --- |
| AC-G04-02-01 | PASS | 起点、远端及原文归档。 |
| AC-G04-02-02 | PASS | 软件范围及独立测试白名单。 |
| AC-G04-02-03 | PASS | [CRC 参数、范围及线序](CP-02-integrity-and-authentication.md)。 |
| AC-G04-02-04 | PASS | [HMAC 候选构造和会话绑定](CP-02-integrity-and-authentication.md)。 |
| AC-G04-02-05 | PASS | [凭据分域](CP-02-integrity-and-authentication.md#信任域)。 |
| AC-G04-02-06 | PASS | [既有 19 个编号登记](CP-02-message-type-register.md)。 |
| AC-G04-02-07 | PASS | [字段候选与载荷待定登记](CP-02-message-type-register.md)，正式逐类解析未验。 |
| AC-G04-02-08 | PASS | [候选状态矩阵](CP-02-session-permissions-and-errors.md)，正式生命周期未验。 |
| AC-G04-02-09 | PASS | [角色与方向候选](CP-02-session-permissions-and-errors.md)，代表性调度夹具覆盖。 |
| AC-G04-02-10 | PASS | [会话重放和业务幂等边界](CP-02-session-permissions-and-errors.md)，窗口未定。 |
| AC-G04-02-11 | PASS | [错误和日志候选](CP-02-session-permissions-and-errors.md)，错误码未批准。 |
| AC-G04-02-12 | PASS | [独立安全对象](CP-02-integrity-and-authentication.md)，真实 T1 等仍 BLOCKED。 |
| AC-G04-02-13 | PASS | [V1 向量复跑和标准检查](CP-02-validation-report.md)。 |
| AC-G04-02-14 | PASS | [候选夹具及受影响宿主回归](CP-02-validation-report.md)，完整生产调度 NOT_RUN。 |
| AC-G04-02-15 | PASS | [跨 DEC 与设备证据缺口](CP-02-review-issues.md)。 |
| AC-G04-02-16 | PASS | [SHA-256 及证据记录](EVIDENCE.md)。 |
| AC-G04-02-17 | PASS | [检查点](CHECKPOINT.md#cp-02)，提交与交接以远端实际回读为准。 |

- M/N [实现差异和供应商待审](CP-02-review-issues.md)。DEC-001～004 PENDING，正式登记及既有 BLOCKED、NOT_RUN、EVIDENCE_PARTIAL 保留。
- O 路径为本任务目录、项目状态/任务台账、独立测试 Cp02ConformityTest.java；[恢复入口](CHECKPOINT.md#cp-02)与实查任务分支 HEAD 定位本版。
- P CP-03 留主控决定 RS485 流式通信、线参数、错误恢复与保密性责任。

## 范围纠偏交付

[范围影响与 HTTP 重规划报告](http-scope-impact-and-replan.md)覆盖 A～I。CP-000～02 历史交付和判定保留。当前 PAUSED，等待主控审议及负责人批准新计划。原 CP-03 与 CP-04 本轮 NOT_RUN。

## 范围调整治理收尾

[A～N 最终报告与 15 项治理验收](scope-closure-report.md)及[全分支合并范围分类](merge-scope-paths.tsv)供人工独立审查。原技术验收保持原状，任务 PAUSED。

## 负责人验收及治理取消

2026-12-04（Asia/Shanghai），[APR-GOV-004](../../approvals/APR-GOV-004.md) 接受 15 项治理 PASS，批准 ENG-002G-04 为 CANCELLED，原因 SCOPE_SUPERSEDED。CP-000～02 历史交付、归档与批准保留；CP-03～06、原技术 CP-FINAL NOT_RUN。本次批准适用于治理归档和送审，DEC-001～004 仍 PENDING。独立 HTTP 专项仅获规划准备同意。

[评审恢复入口](CHECKPOINT.md#治理取消批准与评审交接)

人工审核入口为 [Draft PR #28](https://github.com/weeleng/car_weight/pull/28)。本次批准追加相对原审核版仅涉及 APR-GOV-004、治理状态与任务恢复文档。以 PR 文件接口为当前完整范围，原[范围清单](merge-scope-paths.tsv)保留历史审查时点。
