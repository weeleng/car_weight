# ENG-002G-16 工程主控恢复入口

正式 Base `729627ed3b9ad48f1009b85147cea225eb027b87`，Tree `6d4922e0f775f783c86e2b238675f9c9ef41bf88`。实施分支 `engineering/eng-002g-16-collection-statistics`。固定批准 `weeleng/car_weight_evidence@a647d9db6c52ed6925683c7bea94d71b8d849a46` 对应 TASK.md。固定恢复规则与索引来自 `7223cd4cee0dba698aaeeb78c7625314ec5810e7`。

从任务分支远端实际 HEAD 回读 CHECKPOINT、DELIVERY、EVIDENCE，不重做 CP-00。当前 CP-02 部分完成，Excel 命中 STOP-02。未进入 CP-FINAL 或创建 Draft PR。其他已验证功能及实际未验证项见 DELIVERY。本机原始测试证据及清单保存在 `/home/jimmy/workspace/eng002g16-validation`。最终私有归档待按附件 D 执行。使用隔离 G15 V0005 目标继续测试，保留共享库迁移边界。

## STOP-02 限定恢复后的独立审核入口

受测 `6a2cfe1d4360a2882ddcae71f5bfb6d30ec03b5a`（Tree `3894edae1b376ef64db05e70cd32839ec1643614`）。业务 Base、批准材料提交及长期规则见本文件上段和 TASK.md。当前源码范围 21A／1M。唯一已有文件调整为获准的 Excel starter 依赖。固定受测之后只允许 G16 工程文档。

[私有归档固定入口](https://github.com/weeleng/car_weight_evidence/tree/b066033d2f45a04c21599b3d4b489887be2d9414/evidence/ENG-002G-16)，Tree `4ec4a5e6df89b6014fd0f05913e00d6c64845032`，SHA256SUMS 自身摘要 `8e4ef4a0f7d8974cf68b41a6656cdee28a764cfb745e86131fa625f6e26b72d7`。回读六条路径、ZIP 清单和真实 Excel 验证。原 27 PASS、1 PARTIAL、2 BLOCKED 作为历史阶段记录保留。最新验收见 DELIVERY。生产规模、生产操作及历史 BLOCK 延续既有批准边界。


## 实际 Draft PR 与验收状态

Draft PR [#48](https://github.com/weeleng/car_weight/pull/48)，目标 `master-jdk17`、源分支 `engineering/eng-002g-16-collection-statistics`。以 PR 实际 Head 核对最终交付，以固定受测提交核对软件差异。当前 `REVIEW_PENDING`。请复核 AC-01～30、STOP-02 的历史触发和恢复、私有包摘要、STOP-12 的最终回读。
