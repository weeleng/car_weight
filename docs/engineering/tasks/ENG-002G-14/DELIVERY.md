# ENG-002G-14 交付

固定受测提交 `5d11a9f489013525afe29c02b320f2b56a44e539`，Tree `a8f73aeedd5367a689472da5e241b689f256efc3`。原固定 Base `fa77e18a882a61ddc8444f6f256fce0513b85255`。最终任务分支 `engineering/eng-002g-14-business-base`，目标 `master-jdk17`。

私有证据提交 `aed3a992ff6e2ff6f58b6a85c1a0f4bb95e4132f`，父提交 `5fb3dd6a71eb4fca8b2acd0beeb35aaf8b564fd6`，Tree `a75c07d62896fcc7c90446c5ab3b121cdc6dd0db`，远端 main 回读通过。本轮 16A／1M，15 项外层摘要通过。SHA256SUMS 本身的 SHA-256 为 `2987eb199af4256f8e4b4a8e99147898fadadee723c12b763e81a2171baa4423`。

业务变更 102A／21M／0D／0R，共 123 条。136 条白名单中的 13 条允许修改路径未使用。受测后仅任务文档。证据实现清单固定在归档前的文档状态，最终工程文档差异可从受测 SHA 到最终 HEAD 核查。

验收实测与限制见私有验收表。AC-40 PASS。私有归档、摘要、恢复入口和 Draft PR #46 已实际回读。固定验收包的 AC-40 交付前快照继续保留。独立审核使用固定恢复入口。

- [实际验收](https://github.com/weeleng/car_weight_evidence/blob/aed3a992ff6e2ff6f58b6a85c1a0f4bb95e4132f/evidence/ENG-002G-14/acceptance.md)
- [证据摘要](https://github.com/weeleng/car_weight_evidence/blob/aed3a992ff6e2ff6f58b6a85c1a0f4bb95e4132f/evidence/ENG-002G-14/SHA256SUMS)
- [审核恢复入口](chatgpt-recovery-handoff.md)

[Draft PR #46](https://github.com/weeleng/car_weight/pull/46) 为 open/draft，目标 master-jdk17，源分支 engineering/eng-002g-14-business-base。本次 CP-FINAL 交付完成。任务状态 REVIEW_PENDING。ChatGPT 最终独立审核和负责人验收仍待完成。最终提交以 PR 实际 Head 及 Git 回读为准。

## G14-R01～R04 整改交付

批准来源为 [PR #46 正式整改指令](https://github.com/weeleng/car_weight/pull/46#issuecomment-7827843313)。Codex 定向复验 R01～R04 均通过。整改聚焦 AC-07、AC-15、AC-17、AC-38、RF-T11。原独立审核结论等待主控复审更新。

整改固定受测提交 `f571b9d98f3c3b3890e88255595a9d8f9c147b2d`，Tree `508dafc55a0efbae25549aceec7b78f0ab1b5993`。原交付至该固定受测仅修改九个批准文件，受测后仅本任务四份工程文档。累计业务范围仍为 102A／21M。原 Draft PR #46 保持 REVIEW_PENDING，提交以 GitHub 实际 Head 为准。

[整改私有证据](https://github.com/weeleng/car_weight_evidence/tree/743428809e3d3007d1d5bc47ee30fc5349475a3d/evidence/ENG-002G-14)固定提交 `743428809e3d3007d1d5bc47ee30fc5349475a3d`，Tree `901b3160b0a9f96d2e634094932c9fabf1057975`，父提交 `aed3a992ff6e2ff6f58b6a85c1a0f4bb95e4132f`。仅更新五条原授权路径；原包成员逐字节保留。外层摘要共 15 项，SHA256SUMS 本身摘要 `58b69f9b6828b3e160dea9ee58b22681df89b18de6a99813389f8f0386ecf7da`。
