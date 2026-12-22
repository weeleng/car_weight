# ENG-002G-16 工程主控恢复入口

正式 Base `729627ed3b9ad48f1009b85147cea225eb027b87`，Tree `6d4922e0f775f783c86e2b238675f9c9ef41bf88`。实施分支 `engineering/eng-002g-16-collection-statistics`。固定批准 `weeleng/car_weight_evidence@a647d9db6c52ed6925683c7bea94d71b8d849a46` 对应 TASK.md。固定恢复规则与索引来自 `7223cd4cee0dba698aaeeb78c7625314ec5810e7`。

从任务分支远端实际 HEAD 回读 CHECKPOINT、DELIVERY、EVIDENCE，不重做 CP-00。当前 CP-02 部分完成，Excel 命中 STOP-02。未进入 CP-FINAL 或创建 Draft PR。其他已验证功能及实际未验证项见 DELIVERY。本机原始测试证据及清单保存在 `/home/jimmy/workspace/eng002g16-validation`。最终私有归档待按附件 D 执行。使用隔离 G15 V0005 目标继续测试，保留共享库迁移边界。
