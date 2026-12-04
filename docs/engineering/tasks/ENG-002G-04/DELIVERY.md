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
