# ENG-002G-21 ChatGPT 独立审核恢复入口

业务仓库 `weeleng/car_weight`，目标 `master-jdk17`。固定 Base `49718e6d54d84f81063923cfb7afef22b028f948`，Tree `bebdb532fdaa1a20f0111f59bbf21b23b4953d3d`。任务分支 `engineering/eng-002g-21-analysis`。

先读取 [固定设计与批准附件](https://github.com/weeleng/car_weight_evidence/tree/d9bb060fa8eac0637deb722fac061f5e4078f2c8/design/ENG-002G-21)，再按固定 Base/Tree 核对 28 条业务路径（26A/2M）、V0001～V0009 原字节、固定受测 Commit 及受测后仅四份文档差异。

重点独立复核：称重复用 G16 既有口径与父子防重复、未知/0/真实零区分；任务与点位防 JOIN 扇出；交付接受修订/对账快照与批次 cohort 分离；G19 账单金额语义与服务月 cohort；来源权限/项目/租户/导出隔离及撤权；`REPEATABLE_READ` 单事务和 `MANDATORY` 领域 API；Excel 行上限、负金额与公式注入安全；受保护事实保护；10,000 条合成规模仅作隔离效率证据。继承 G12～G20 历史限制和 BLOCK-001～007。

固定受测 Commit `a72898a007f821416f1eaabb575da956beb88631`，Tree `5bbfd1c7cfc3c522e4775f18bd662b4407dd8a12`。固定受测后只比较 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份文档。

[Draft PR #53](https://github.com/weeleng/car_weight/pull/53) 指向 `master-jdk17`。私有证据提交、ZIP/SHA256SUMS 将在最终证据归档后写入 `EVIDENCE.md` 并回读；当前状态 `REVIEW_PENDING`。
