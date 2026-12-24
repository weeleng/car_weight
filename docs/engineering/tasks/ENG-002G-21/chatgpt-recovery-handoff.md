# ENG-002G-21 ChatGPT 独立审核恢复入口

业务仓库 `weeleng/car_weight`，目标 `master-jdk17`。固定 Base `49718e6d54d84f81063923cfb7afef22b028f948`，Tree `bebdb532fdaa1a20f0111f59bbf21b23b4953d3d`。任务分支 `engineering/eng-002g-21-analysis`。

先读取 [固定设计与批准附件](https://github.com/weeleng/car_weight_evidence/tree/d9bb060fa8eac0637deb722fac061f5e4078f2c8/design/ENG-002G-21)，再读取[固定私有实施证据](https://github.com/weeleng/car_weight_evidence/tree/1911ca8aee2490f0a400e6584098fa988b5c75e7/evidence/ENG-002G-21)（Commit `1911ca8aee2490f0a400e6584098fa988b5c75e7`，Tree `a14ff2f3bf1f1afcb1a44c10d615a563f2b4fa33`）。

恢复核对顺序：

1. 核对业务远端 `master-jdk17` 仍为固定 Base/Tree；核对固定设计归档 Commit `d9bb060fa8eac0637deb722fac061f5e4078f2c8`、Tree `5083a1de0a7bc654efebfb94151b0a005417f5b1` 及四项摘要。
2. 核对 28 条批准业务路径（26A/2M）、V0001～V0009 原字节、固定受测 Commit `a72898a007f821416f1eaabb575da956beb88631` / Tree `5bbfd1c7cfc3c522e4775f18bd662b4407dd8a12`；固定受测到最终交付提交只允许 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份文档变化。
3. 在证据目录执行 `sha256sum -c SHA256SUMS`，核对外层 `SHA256SUMS` 文件 SHA-256 `135c51c8008b00542d4773d735f064b64c2b2e5022c5e3d11d78f0627f538031`；核对 `validation-evidence.zip` 672,479 字节、SHA-256 `a4ef06d85fd14bbb3898d667617f59d0908de84c7071cd74463119c5dcf97839`、44 个成员（43 个内容成员 + `members.json`）及成员长度/摘要；核对 28 条 manifest 与 12,353 条保护路径。
4. 阅读证据内 `acceptance.md`、`environment.json` 与 ZIP 中 JUnit、迁移、联调、Excel、浏览器、规模和 EXPLAIN 证据；保留历史失败、返工与复验，不把合成规模外推生产容量。
5. 核对 [Draft PR #53](https://github.com/weeleng/car_weight/pull/53)：base `master-jdk17`、head `engineering/eng-002g-21-analysis`、draft=true、merged=false、changed_files=28，且 head 为最终交付提交；按远端实际结果记录 CI 状态。

重点独立复核：称重复用 G16 既有口径与父子防重复、未知/0/真实零区分；任务与点位防 JOIN 扇出；交付接受修订/对账快照与批次 cohort 分离；G19 账单金额语义与服务月 cohort；来源权限/项目/租户/导出隔离及撤权；`REPEATABLE_READ` 单事务和 `MANDATORY` 领域 API；Excel 行上限、负金额与公式注入安全；受保护事实保护；10,000 条合成规模仅作隔离效率证据。继承 G12～G20 历史限制和 BLOCK-001～007。

模型与计量：实际配置 provider=`deepseek`、model=`deepseek-flash`、effort=`max`，运行时会话元数据与配置目录一致；最新正式指令指定 `DeepSeek-V4.1-Flash-1214 Max`，固定设计 §6/§7 文本为 `DeepSeek-V4-Pro Max`，无法独立观测上游版本后缀，已如实记录差异且未触发 STOP-08。证据打包快照实测开发约 51.2 分钟、累计 Token 139,603,473（后续编排未计入），费用 `UNKNOWN`，未估算。

AC-01～22 在 Codex 实施验证中全部 PASS；STOP-01～08、STOP-10 未触发，STOP-09 历史失败后已复验关闭（见 `acceptance.md`）。当前状态 `REVIEW_PENDING`，等待 ChatGPT 工程主控独立审核及负责人验收；不自动合并、关闭或部署生产。
