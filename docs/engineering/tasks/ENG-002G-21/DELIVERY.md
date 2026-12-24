# ENG-002G-21 交付

固定 Base `49718e6d54d84f81063923cfb7afef22b028f948`，Tree `bebdb532fdaa1a20f0111f59bbf21b23b4953d3d`。任务分支 `engineering/eng-002g-21-analysis`，正式目标 `master-jdk17`。

固定受测 Commit `a72898a007f821416f1eaabb575da956beb88631`，Tree `5bbfd1c7cfc3c522e4775f18bd662b4407dd8a12`。28 条批准业务路径（26A/2M）全部落地，未修改 V0001～V0009、历史证据、授权及其他目录。分析模块通过既有领域 API 只读聚合称重、收运任务/点位、运输交付/对账与确认账单，不新增表、迁移、数据源、缓存或定时任务。

- 隔离 MySQL 8.4.13 实际执行 Flyway 9 条迁移与重复迁移 0；Vue3 类型检查、生产构建、Windows Edge 联调、Excel 文件级校验通过。
- JUnit 16 项通过（0 失败/0 错误/0 跳过）；受保护 20 张核心事实表摘要前后一致；10,000 条跨月跨项目合成事实查询中位 0.65 秒，12 次核心事实聚合查询，无逐行查询。
- 所有结果仅代表隔离合成环境，不构成生产容量、生产部署、正式硬件或关账流程验证。Maven 3.8.7（基线 3.9.12 未提供）以 JDK 21 release 17 编译、JDK 17.0.21.1 运行；Edge 经 WSL 同源代理，Vite 仅有既有大块提示；模型文字差异已如实记录。G12～G20 历史限制与 BLOCK-001～007 继承。

固定私有证据已归档至 [evidence/ENG-002G-21](https://github.com/weeleng/car_weight_evidence/tree/1911ca8aee2490f0a400e6584098fa988b5c75e7/evidence/ENG-002G-21)，证据 Commit `1911ca8aee2490f0a400e6584098fa988b5c75e7`、Tree `a14ff2f3bf1f1afcb1a44c10d615a563f2b4fa33`。外层 `SHA256SUMS` 文件 SHA-256 `135c51c8008b00542d4773d735f064b64c2b2e5022c5e3d11d78f0627f538031`；`validation-evidence.zip` 为 672,479 字节、SHA-256 `a4ef06d85fd14bbb3898d667617f59d0908de84c7071cd74463119c5dcf97839`，共 44 个成员（43 个内容成员 + `members.json`），成员长度与摘要逐项校验通过。外层 `implementation-manifest.tsv` 记录 28 条业务路径（26A/2M），`protected-files.tsv` 记录 12,353 条保护路径。

AC-01～22 全部 PASS；STOP-01～08、STOP-10 未触发，STOP-09 出现真实失败后已复验关闭，详细实测、首次失败、返工复验、实际命令与限制见证据内 `acceptance.md`、`environment.json` 和 `validation-evidence.zip`。证据打包时点记录开发约 51.2 分钟、累计 Token 139,603,473、费用 `UNKNOWN`（不估算）；实际模型配置 provider=`deepseek`、model=`deepseek-flash`、effort=`max`，固定设计、最新指令与本地可核实别名的文字差异均已如实记录，未触发 STOP-08。证据归档快照记录当时交付 head `0bde166337e8b5c0c044016680bdd2c4ac451e35`（Tree `b31d18d4f64ba787b99b0fef5b65687cc7e672a8`）；本 CP-FINAL 文档提交补齐固定证据引用后形成最终交付提交，推送后由 PR #53 的 head 固定，相对固定受测提交仍只有四份文档差异。

等待 ChatGPT 独立审核及负责人验收，状态 `REVIEW_PENDING`。

## 远端交付

[Draft PR #53](https://github.com/weeleng/car_weight/pull/53) 指向 `master-jdk17`，证据归档回读为 state=open、draft=true、merged=false、changed_files=28；最终文档提交推送后再次回读 head 与状态。AC-01～22 的 Codex 实施验证已完成并在私有证据中保留；等待 ChatGPT 工程主控独立审核及负责人后续验收/合并/关闭。本任务不合并、不关闭、不部署生产。
