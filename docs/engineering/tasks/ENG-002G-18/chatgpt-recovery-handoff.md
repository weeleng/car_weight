# ENG-002G-18 ChatGPT 工程主控恢复入口

按 TASK.md 回读固定批准、Base、长期规则和远端。核对 60 条业务白名单、实际检查点及定向验收。审批与代码、运行证据分别复核。

CP-00 提交 `e334c428d98b6c8eb05941d4654067376e6a7d39`。独立空库和 V0006 升级实测见 CHECKPOINT.md。最终受测、私有证据及 Draft PR 见本文件 CP-FINAL 记录。

## CP-FINAL 独立审核入口

实际回读 `weeleng/car_weight` 的目标 `master-jdk17` 及任务分支 `engineering/eng-002g-18-delivery`。Base `241bfa9c3b22a127ff7473a6fd0ef75ff7e8f225`，Tree `745a659d43c8d38647d60b7c98a1838797b8d983`。在该 Base 上按固定附件 C 复核 56A／4M 与 V0001～V0006 保护。

固定受测提交 `49b0d15b29ad08b1f38c0a664bcbb5bc443ac656`，Tree `bfc6fda89924d99ad4b4d94a2341d00054229487`。后续差异限 CHECKPOINT.md、DELIVERY.md、EVIDENCE.md、chatgpt-recovery-handoff.md。实际验收、历史失败处理与限制见 DELIVERY.md，证据来源及摘要见 EVIDENCE.md。

固定私有证据提交 `93a9f5ff99fbc8014b6af2b4076d27cd358aa56d`，Tree `6eb64dad1cf8181a7ab22623f12e32c911786354`，Parent `06c389f599110ea84b085e3b09e800cdbc396da0`。独立回读固定批准归档和规则提交 `7223cd4cee0dba698aaeeb78c7625314ec5810e7`。核对证据摘要、受测提交、[Draft PR #50](https://github.com/weeleng/car_weight/pull/50) 与已记录限制，再形成独立审核意见。当前状态 REVIEW_PENDING。

[固定私有证据](https://github.com/weeleng/car_weight_evidence/tree/93a9f5ff99fbc8014b6af2b4076d27cd358aa56d/evidence/ENG-002G-18)

## G18-FIND-01

继续使用 [Draft PR #50](https://github.com/weeleng/car_weight/pull/50)。本轮受测 `7682c01e1f9cbc16cbf0ffe0b50e545c2dfcadc8`，Tree `9764c64027d8a0866b504e7a5b04fea126b71f42`，受测后仅追加获准交付文档。对照固定证据复核候选最新审核、原计量质量以及未审核仍可关联的真实运行证据。有限复审范围为 G18-FIND-01、AC-09、AC-20 和直接影响。状态 REVIEW_PENDING。

[固定整改证据](https://github.com/weeleng/car_weight_evidence/tree/1561859d9aa120a8e45bbcf00983642e5b4f7d22/evidence/ENG-002G-18/finding-01)
