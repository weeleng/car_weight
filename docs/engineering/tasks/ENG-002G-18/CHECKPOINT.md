# ENG-002G-18 检查点

## CP-00

已核对业务、证据远端锚点及批准文件四项 SHA-256。附件 C 的 60 条精确路径、现有四项 Blob 及 mode 全部匹配，未发现同名任务分支或 PR。独立检出工作区干净。固定规则、G17 关闭和 G18 实施约束已回读。

本地开发配置权限 0600。既有回环隔离 MySQL 为 8.4.13，UTC，数据库包上限 64 MiB。测试菜单父节点存在，G18 候选 ID、路径、组件及权限冲突为零。应用已有项目、车辆、称重和 Excel 直接依赖。候选 V0007 使用新 G18 独立卷，原隔离库仅用于本阶段只读核查。

## 开发检查点

V0007 与批准附件 A 原字节一致。独立空库执行 baseline 0、七条迁移、两次 validate 和重复迁移 0 条。第二独立卷由 V0006 升级，首次 1 条、重复 0 条，原目录与数据快照、迁移历史前缀一致。

已实施七表及 Runner、设施档案、历史车辆范围、批次、交付版本、私有附件、计量对账、Excel 和四个 Vue 路由页面。Java 21 编译 release 17 的完整 Server 已启动。隔离 HTTP 首轮走通设施、批次、出发、交付草稿、接收及台账详情。首次编译发现 Excel 注解包名及三个包含数字的字段映射问题已修正。完整定向验收仍在进行。

## CP-01 至 CP-03 复验

CP-01 完成七表 V0007、独立空库及 V0006 升级验证。CP-02 完成真实管理端接口、四个 Vue3 页面、凭证及 Excel。CP-03 在隔离环境通过定向 Maven 测试、前端类型检查和正式构建，以及 Chromium、权限、并发、计量及既有业务定向验证。首次编译、凭证下载、工作簿读取及测试夹具失败和复验原始记录随证据保留。

固定受测提交 `49b0d15b29ad08b1f38c0a664bcbb5bc443ac656`，Tree `bfc6fda89924d99ad4b4d94a2341d00054229487`。

## CP-FINAL 归档

私有证据已提交并回读，证据提交 `93a9f5ff99fbc8014b6af2b4076d27cd358aa56d`。交付提交在固定受测提交后仅修改原批准的四份工程文档。已回读 [Draft PR #50](https://github.com/weeleng/car_weight/pull/50)，目标 `master-jdk17`，任务分支 `engineering/eng-002g-18-delivery`，状态 OPEN、DRAFT。CP-FINAL 进入 REVIEW_PENDING，等待工程主控独立审核。

## G18-FIND-01

负责人已批准 G18-FIND-01 和 EFF-01～08，固定规则提交 `8ef39cd22a5737c6fe61fd0ffd3345af0be8acff`。从 `7176f692ebf68935d048a897f454492ff4ff07d2` 实施限定改动，固定受测为 `7682c01e1f9cbc16cbf0ffe0b50e545c2dfcadc8`，Tree `9764c64027d8a0866b504e7a5b04fea126b71f42`。累计白名单仍为 56A／4M。整改定向复验通过。

[固定整改证据](https://github.com/weeleng/car_weight_evidence/tree/1561859d9aa120a8e45bbcf00983642e5b4f7d22/evidence/ENG-002G-18/finding-01)
