# ENG-002G-21 交付

固定 Base `49718e6d54d84f81063923cfb7afef22b028f948`，Tree `bebdb532fdaa1a20f0111f59bbf21b23b4953d3d`。任务分支 `engineering/eng-002g-21-analysis`，正式目标 `master-jdk17`。

固定受测 Commit `a72898a007f821416f1eaabb575da956beb88631`，Tree `5bbfd1c7cfc3c522e4775f18bd662b4407dd8a12`。28 条批准业务路径（26A/2M）全部落地，未修改 V0001～V0009、历史证据、授权及其他目录。分析模块通过既有领域 API 只读聚合称重、收运任务/点位、运输交付/对账与确认账单，不新增表、迁移、数据源、缓存或定时任务。

- 隔离 MySQL 8.4.13 实际执行 Flyway 9 条迁移与重复迁移 0；Vue3 类型检查、生产构建、Windows Edge 联调、Excel 文件级校验通过。
- JUnit 16 项通过（0 失败/0 错误/0 跳过）；受保护 20 张核心事实表摘要前后一致；10,000 条跨月跨项目合成事实查询中位 0.65 秒，12 次核心事实聚合查询，无逐行查询。
- 所有结果仅代表隔离合成环境，不构成生产容量、生产部署或正式硬件验证。G12～G20 历史限制与 BLOCK-001～007 继承。

固定私有证据与最终证据提交将在完成归档回读后补入本文件；等待 ChatGPT 独立审核及负责人验收，状态 `REVIEW_PENDING`。

## 远端交付

[Draft PR #53](https://github.com/weeleng/car_weight/pull/53) 指向 `master-jdk17`，当前 state=open、draft=true、merged=false。AC-01～22 的 Codex 实施验证已完成并在私有证据中保留；等待 ChatGPT 工程主控独立审核及负责人后续验收/合并/关闭。本任务不合并、不关闭、不部署生产。
