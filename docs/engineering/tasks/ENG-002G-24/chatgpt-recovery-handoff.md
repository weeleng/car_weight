# ENG-002G-24 ChatGPT 工程主控恢复入口

接收方：ChatGPT 工程主控会话。

当前状态：`REVIEW_PENDING`。本任务已完成 CP-00～CP-03、固定受测及受测后四份交付文档回填；私有证据与 Draft PR 锚点已由 D2 固定。不得由 Codex 自行合并 PR、关闭任务或执行生产迁移/部署。

## 固定锚点

- 业务仓库：`https://github.com/weeleng/car_weight`
- 目标分支：`master-jdk17`
- 任务分支：`engineering/eng-002g-24-route-schedule`
- 固定 Base / Tree：`a94244b56b8fa53a4f11392ce3376eeb73f9e56d` / `fecc5a0e2cd6a9fa179108e4a1b0809863852a51`
- 生效授权 / Tree：`1642c7a971746124dd076206e82467960a8a1fc7` / `6e542dec232edcf9d94ff2934b239178ed35f0f9`
- 原固定设计 / Tree：`ee50210ff3f8ffaf16775b571065802773031540` / `f34af5b0fbe49393151121ba45ac2666b1b2a8c2`
- 固定受测 / Tree：`2e74cb6e90bdda185cffaee9c3abcf8daabd0b9f` / `549dd989faf2142fb3eefa5a5ccbd6fdfa6d89f1`
- 归档时交付 D1 / Tree：`22b40ac3f8e357000eca9afaec97f0e2923fac0a` / `8f0c2c1f2c5f370ee9ef3c85b5fd7aba11896e62`；相对固定受测仅四份交付文档变化。
- 最终交付 D2：本提交；仅四份交付文档回填证据与 PR 锚点，代码 Blob 保持固定受测；不在文档内伪造尚未生成的 D2 自引用 SHA。
- 私有证据 Commit / Tree：`3233ab0d41ca8c278e0fd4fcd08acd768ed76339` / `f889d59e512940fe3cb0444d6511368414eb955c`；[固定归档目录](https://github.com/weeleng/car_weight_evidence/tree/3233ab0d41ca8c278e0fd4fcd08acd768ed76339/evidence/ENG-002G-24)。相对父提交仅新增 `acceptance.md`、`environment.json`、`implementation-manifest.tsv`、`protected-files.tsv`、`validation-evidence.zip`、`SHA256SUMS`。
- 证据摘要：`SHA256SUMS` SHA-256 `d4b0b7ed8198fb35567c32928a88d002417e915616f846079f5a76685fa699d2`；ZIP `746111` 字节、SHA-256 `c30c005b69d908ccdfff3751a716e303386681a034b78040fd358feab17a6fd1`、105 成员（104 内容 + `members.json`）。
- Draft PR [#56](https://github.com/weeleng/car_weight/pull/56)：目标 `master-jdk17`，D1 Head `22b40ac3f8e357000eca9afaec97f0e2923fac0a`，状态 `OPEN`、Draft、未合并，变更 43 条批准路径。
- 固定恢复入口：本文件所在的任务分支最终 D2；不能在文件自身写入其未来 Commit SHA，独立复审时按 D2 Commit 冻结 `docs/engineering/tasks/ENG-002G-24/chatgpt-recovery-handoff.md` 链接。

## 限定复审重点

1. 核对固定 Base/Tree、生效授权与原固定设计七文件；确认白名单为 43 条（39A/4M）且保护路径 12,439 条 base/tested Blob 一致。
2. 抽查 V0012/菜单原字节、`routelab`、空库/V0011 升级/重复迁移、旧目标拒绝及 45 项负向约束/历史事实。
3. 抽查线路/班次不可变版本、旧 enabled 版本绑定、项目锁后重授权、车辆升序锁、幂等/并发/故障回滚、跨项目/复制任务冲突及草稿生成。
4. 抽查真实 Spring 直接调用、预览六种状态、53 表/220 行保护、INGEST 原件、规模实际 Mapper SQL/EXPLAIN、G17 冒烟与 Edge 浏览器。
5. 核对私有证据六路径、Commit/Tree、ZIP 成员摘要、Draft PR 目标/Head/状态及最终 `REVIEW_PENDING`。

## 可直接恢复的提示词

```text
请对 ENG-002G-24 固定收运线路、周期班次及计划批量生成执行 ChatGPT 工程主控限定独立复审。固定 Base a94244b56b8fa53a4f11392ce3376eeb73f9e56d，生效授权 1642c7a971746124dd076206e82467960a8a1fc7，原固定设计 ee50210ff3f8ffaf16775b571065802773031540，固定受测 2e74cb6e90bdda185cffaee9c3abcf8daabd0b9f，私有证据 3233ab0d41ca8c278e0fd4fcd08acd768ed76339，任务分支 engineering/eng-002g-24-route-schedule，Draft PR #56。仅核对本任务、四份交付文档差异、私有证据与 Draft PR，不重复审核 G12～G23 已关闭成果。继承全部历史限制、未批准决定与 BLOCK-001～007，当前状态 REVIEW_PENDING。
```

## 历史与边界继承

继承 G12～G23 已关闭成果、历史失败和限制、未批准技术决定、BLOCK-001～007、原称重/审核/交付/计费/任务事实保护及生产约束。本任务不包含合并、工程关闭、生产迁移、部署、自动调度、自动发布或解除生产阻断。
