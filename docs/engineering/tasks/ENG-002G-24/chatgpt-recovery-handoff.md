# ENG-002G-24 ChatGPT 工程主控恢复入口

接收方：ChatGPT 工程主控会话。

当前状态：`REVIEW_PENDING`。本任务已完成 CP-00～CP-03，D1 将固定四份交付文档；私有证据与 Draft PR 归档后仅以 D2 四份文档回填实际锚点。不得由 Codex 自行合并 PR、关闭任务或执行生产迁移/部署。

## 固定锚点

- 业务仓库：`https://github.com/weeleng/car_weight`
- 目标分支：`master-jdk17`
- 任务分支：`engineering/eng-002g-24-route-schedule`
- 固定 Base / Tree：`a94244b56b8fa53a4f11392ce3376eeb73f9e56d` / `fecc5a0e2cd6a9fa179108e4a1b0809863852a51`
- 生效授权 / Tree：`1642c7a971746124dd076206e82467960a8a1fc7` / `6e542dec232edcf9d94ff2934b239178ed35f0f9`
- 原固定设计 / Tree：`ee50210ff3f8ffaf16775b571065802773031540` / `f34af5b0fbe49393151121ba45ac2666b1b2a8c2`
- 固定受测 / Tree：`2e74cb6e90bdda185cffaee9c3abcf8daabd0b9f` / `549dd989faf2142fb3eefa5a5ccbd6fdfa6d89f1`
- 归档时交付 D1：本提交；相对固定受测仅四份交付文档变化。
- 最终交付 D2：D1 推送及私有证据归档后，仅四份交付文档回填实际 D1、私有证据与 Draft PR 锚点；代码 Blob 保持固定受测。
- 私有证据：`weeleng/car_weight_evidence` 的 `evidence/ENG-002G-24/` 六条新增路径；实际 Commit/Tree/ZIP 摘要将在 D2 和私有证据中固定。
- Draft PR：D1 推送后创建，目标 `master-jdk17`；实际编号、Head 与状态在 D2 回读固定。

## 限定复审重点

1. 核对固定 Base/Tree、生效授权与原固定设计七文件；确认白名单为 43 条（39A/4M）且保护路径 12,439 条 base/tested Blob 一致。
2. 抽查 V0012/菜单原字节、`routelab`、空库/V0011 升级/重复迁移、旧目标拒绝及 45 项负向约束/历史事实。
3. 抽查线路/班次不可变版本、旧 enabled 版本绑定、项目锁后重授权、车辆升序锁、幂等/并发/故障回滚、跨项目/复制任务冲突及草稿生成。
4. 抽查真实 Spring 直接调用、预览六种状态、53 表/220 行保护、INGEST 原件、规模实际 Mapper SQL/EXPLAIN、G17 冒烟与 Edge 浏览器。
5. 核对私有证据六路径、Commit/Tree、ZIP 成员摘要、Draft PR 目标/Head/状态及最终 `REVIEW_PENDING`。

## 可直接恢复的提示词

```text
请对 ENG-002G-24 固定收运线路、周期班次及计划批量生成执行 ChatGPT 工程主控限定独立复审。固定 Base a94244b56b8fa53a4f11392ce3376eeb73f9e56d，生效授权 1642c7a971746124dd076206e82467960a8a1fc7，原固定设计 ee50210ff3f8ffaf16775b571065802773031540，固定受测 2e74cb6e90bdda185cffaee9c3abcf8daabd0b9f，任务分支 engineering/eng-002g-24-route-schedule。仅核对本任务、四份交付文档差异、私有证据与 Draft PR，不重复审核 G12～G23 已关闭成果。继承全部历史限制、未批准决定与 BLOCK-001～007，当前状态 REVIEW_PENDING。
```

## 历史与边界继承

继承 G12～G23 已关闭成果、历史失败和限制、未批准技术决定、BLOCK-001～007、原称重/审核/交付/计费/任务事实保护及生产约束。本任务不包含合并、工程关闭、生产迁移、部署、自动调度、自动发布或解除生产阻断。
