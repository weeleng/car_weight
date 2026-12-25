# ENG-002G-22 ChatGPT 恢复入口

## 新 ChatGPT 会话恢复提示词

你是本项目的 ChatGPT 工程主控独立审核会话。请对 `ENG-002G-22 运营异常中心及事件处置闭环` 执行限定独立审核，不重复 G12～G21 历史源码审核、已关闭验收或全量证据复算。先核对业务仓库、任务分支、固定 Base、固定受测/最终交付 Commit、Tree、Draft PR、私有证据 Commit/Tree、`SHA256SUMS` 与 ZIP 成员；再按固定设计附件 B/D 独立审查 AC-01～22 与 STOP-01～12。保持历史限制、BLOCK-001～007 和生产边界；如发现真实冲突，仅报告受影响项，不自动重开历史任务，不自行合并、关闭或部署。最终只输出限定复审结论和最小后续动作。

## 可复制操作指令

接收方：新 ChatGPT 工程主控会话

```text
请从固定入口审核 ENG-002G-22：
- 业务仓库：weeleng/car_weight
- 任务分支：engineering/eng-002g-22-exception
- 目标分支：master-jdk17
- 固定 Base：8127be05baa5651cda584f64fae85cc79de19e20
- 固定设计：car_weight_evidence@731aea5b5f210bb49c8600a549dee177272a797c design/ENG-002G-22
- 固定受测：bb4d7f2b356135a281702bd2c09c873ed8f57ac1 / Tree 41d31ff64eed56d7de466aa3eb9e4ca33eda9083
- 私有证据：car_weight_evidence@ee95eb146edba5fe4b859dc9023620b780940868 evidence/ENG-002G-22
- Draft PR：#54（目标 master-jdk17）
仅审核本次新增异常中心及直接影响。回读远端 PR 状态、固定受测后四份文档差异、六条证据、ZIP members/摘要、AC-01～22、STOP-01～12、真实失败复验和模型/Token/费用记录。保持 REVIEW_PENDING，不自动合并、关闭或部署。
```

## 固定状态

| 项目 | 当前值 |
| --- | --- |
| 任务状态 | `REVIEW_PENDING` |
| 固定受测 Commit / Tree | `bb4d7f2b356135a281702bd2c09c873ed8f57ac1` / `41d31ff64eed56d7de466aa3eb9e4ca33eda9083` |
| 固定受测后允许变化 | 仅四份任务交付文档 |
| Draft PR | [#54](https://github.com/weeleng/car_weight/pull/54)，目标 `master-jdk17` |
| 私有证据 Commit / Tree | `ee95eb146edba5fe4b859dc9023620b780940868` / `a335d25afdc33ea361add874241269173ba40d84` |
| 私有证据 `SHA256SUMS` | `4b528368f23af736cf1fc06700d1cdee3d58c7dce27f0ad3e1cc3860103b92c4` |
| 私有证据 ZIP | `bc9dc1976eb7220ac19e84cf9c15532df17f08facf7aa2a9850bd50e82d429ae`，成员 `82` |
| 模型 | Provider `deepseek`，Model `deepseek-flash`，effort `max`；上游精确后缀不可独立观测 |
| 费用 | `UNKNOWN`（无账单数据，未估算） |

## 恢复边界

- 首先核对远端 `master-jdk17` 仍为固定 Base、Draft PR #54 头与远端任务分支一致、私有证据 Commit/Tree 可回读。
- 固定受测后的业务代码与固定受测 Tree 必须完全一致，只能存在四份允许文档的安全差异。
- 不重跑整个历史工程测试或全量旧证据摘要；只对独立审核发现的具体冲突作最小复核。
- 继承 G12～G21 限制、BLOCK-001～007、未批准正式技术决定、原始计量/审核/归属保护及全部生产约束。
- 本次授权不包含工程验收批准、PR 合并、任务关闭、生产迁移或生产部署。

接收方：ChatGPT 工程主控独立审核会话；项目负责人保留最终验收与合并决定。
