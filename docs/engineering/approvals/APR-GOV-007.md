# APR-GOV-007 ENG-002G-08 关闭与审批准备交接

记录日期 2026-12-09（Asia/Shanghai）。来源为负责人在 ChatGPT 工程主控会话签署并通过 [任务指令](../tasks/ENG-002G-08A/TASK.md#2-项目负责人正式授权原文) 交付的授权。批准基线 e1c696327e2f2bd98b98a2c55e5714bd90bc42e3。

## 负责人原文

作为垃圾车载称重系统项目负责人，依据正式基线 `e1c696327e2f2bd98b98a2c55e5714bd90bc42e3`，以及 PR #34 合并、Codex 只读恢复补查和 ChatGPT 主控独立复审结果：

1. 批准 ENG-002G-08 工程任务以 `CLOSED` 状态关闭，接受其限定 L1/L2 JSON 编解码工程成果，接受38项归档证据 SHA-256 核对及60次 JDK17 测试的已归档记录。接受 CI #20 JDK21 跳测构建结果，但不将其视为 JDK17 测试重跑或 L3～L7 验收。
2. ENG-002G-08 专属历史交接材料在可访问仓库中未定位，按证据缺口如实记录。允许以 CP-FINAL、原始授权、固定 Git 对象及本次独立复审形成新的恢复交接记录，不伪造历史原件，不覆盖历史 NOT_RUN。
3. 批准启动 ENG-002G-09 的 ID-01～10 限定技术设计审批准备，明确此项仅授权准备审批材料，不构成设计批准或正式软件实施授权。
4. 允许准备一次最小工程治理持久化，在独立任务分支中补记 PR #34 事实、ENG-002G-08 关闭审批依据、恢复核查结果及 ENG-002G-09 审批准备状态，提交 Draft PR 待独立审核。不得直接修改 master-jdk17。
5. DEC-001～018 保持原正式审批状态，ENG-002G-05 的48项指定事项全部保持 PENDING；HTTP-06、IDEM-D01～14、FINAL-R01～08及其他未批准条目不自动批准；BLOCK-001～007、L3～L7、历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN 全部保持。不批准正式协议冻结、身份发行、认证授权、真实幂等事务、设备释放或生产部署。

本批准仅在负责人明确签署后生效，不得由 Codex 或 ChatGPT 自动扩大。

## 固定证据

[合并对象](https://github.com/weeleng/car_weight/commit/e1c696327e2f2bd98b98a2c55e5714bd90bc42e3) · [原任务 CP-FINAL](https://github.com/weeleng/car_weight/tree/2c5f1f8e3e71d1f955ca34e4d3be2d0869cb4423/docs/engineering/tasks/ENG-002G-08) · [主控复审摘要](../tasks/ENG-002G-08A/controller-review.md) · [证据复核](../tasks/ENG-002G-08A/recovery-evidence-verification.md)
