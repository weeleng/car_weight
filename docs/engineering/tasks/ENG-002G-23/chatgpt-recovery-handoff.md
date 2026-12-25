# ENG-002G-23 ChatGPT 工程主控恢复入口

接收方：ChatGPT 工程主控会话。

当前状态：`REVIEW_PENDING`。本任务已完成 CP-00～CP-03 及 CP-FINAL；归档时 D1 已推送，最终交付 D2 仅回填证据与 PR 锚点，不得由 Codex 自行合并 PR、关闭任务、批准独立验收或执行生产迁移/部署。

## 固定锚点

- 业务仓库：`https://github.com/weeleng/car_weight`
- 目标分支：`master-jdk17`
- 任务分支：`engineering/eng-002g-23-bill-settlement`
- 固定 Base / Tree：`5c82673c3ad8bf2229a2042bdac1958ce83763ac` / `77cd54465586a289f634a1acb8dec5e03d0b52b0`
- 固定设计 / Tree：`26e2bc19620b605c98bc67febf92298f2138f878` / `b1422ee5dc34ae3fb9442a63ce3f146a7f9a95a2`
- 固定受测 / Tree：`f26b88eef25628b0441d2882ad1f4830ea965c18` / `46a107dd06d8c954cb9b8b0a2e8421d4075af5e5`
- 归档时交付 D1 / Tree：`7a5be72603618dd8e73f1e5cfe021f01b687133b` / `e776876c6d3bf69ad565a7c6648dc9f4215e7c49`。
- 最终交付 D2：本提交；从固定受测起累计仅四份交付文档变化，业务/测试代码 Blob 保持固定受测。
- 私有证据 / Tree：`ba4ec537184307fdb060e1afa2f5ac6154864e76` / `1384bfeb8fe920289d4d6b1a44c33b04bc83bd6c`，`https://github.com/weeleng/car_weight_evidence/tree/ba4ec537184307fdb060e1afa2f5ac6154864e76/evidence/ENG-002G-23`。
- Draft PR：[#55](https://github.com/weeleng/car_weight/pull/55)，目标 `master-jdk17`；归档时 Head 为 D1，最终 D2 文档提交推送后保持 `OPEN` / Draft / 未合并。

## 限定复审重点

1. 确认业务任务分支的最终交付相对固定受测仅四份文档变化，39 条业务路径、12,404 条保护路径与 V0001～V0010 原字节符合附件 C/A。
2. 抽查 V0011 原字节、`settlementlab`、全新/升级迁移、17 项负向约束及旧目标上限。
3. 抽查客户 grant、确认账单只读范围、收款/开票/纠错独立、幂等、版本并发、项目锁后重授权与日志故障回滚证据。
4. 核对真实 Spring Service 直接调用、数据库隔离、44 表保护、INGEST 原件、1,000 条实际 SQL/EXPLAIN、G19/G21 冒烟及 Edge 浏览器证据。
5. 核对私有证据六路径、Commit/Tree、SHA256SUMS、ZIP members.json、Draft PR 目标/Head/状态与 `REVIEW_PENDING`。

## 可直接恢复的提示词

```text
请对 ENG-002G-23 月度账单交付及线下收款、开票标记执行 ChatGPT 工程主控独立复审。固定 Base 5c82673c3ad8bf2229a2042bdac1958ce83763ac，固定受测 f26b88eef25628b0441d2882ad1f4830ea965c18，归档时 D1 7a5be72603618dd8e73f1e5cfe021f01b687133b，私有证据 ba4ec537184307fdb060e1afa2f5ac6154864e76，任务分支 engineering/eng-002g-23-bill-settlement，Draft PR #55。仅核对该任务、最终四文档差异、私有证据与 Draft PR，不重复审核 G12～G22 已关闭成果。继承全部历史限制与 BLOCK-001～007，当前状态 REVIEW_PENDING。
```

## 历史与边界继承

继承 G12～G22 已关闭成果、历史失败和限制、未批准技术决定、BLOCK-001～007、原称重/审核/交付/计费事实保护及生产边界。本任务不包含合并、任务关闭、生产迁移或部署。

证据打包快照 `2026-12-25T08:42:32Z`（Asia/Shanghai `2026-12-25T16:42:32Z`）；从 G23 指令进入 `2026-12-25T06:58:00Z` 起真实墙钟耗时 6272.679 秒（104.545 分钟，不代表模型有效推理时间）。实际会话可观测 provider `deepseek`、model alias `deepseek-flash`、reasoning effort `max`；上游精确 `DeepSeek-V4.1-Flash-1214` 后缀无法本机独立观测。截至快照的 Token 增量：input `212,563,454`、cached_input `211,383,168`、cache_write_input `0`、output `337,059`、reasoning_output `150,743`、total `212,900,513`；cached_input 与 reasoning_output 按提供方字段单列，未重复累计至 total。费用为 `UNKNOWN`（无法取得实际账单金额，未估算）。
