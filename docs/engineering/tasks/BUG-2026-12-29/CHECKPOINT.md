# BUG-2026-12-29 检查点

## 固定锚点

- 目标分支：`master-jdk17`。
- 固定 Base：`62f60763594028d00a63acb9fc8cd8ba9ced2d1f` / Tree `b63da8e79a73789471851d0180c84787b91560e3`。
- 任务分支：`engineering/bugfix-2026-12-29`。
- 初始检查点：`68e682bcc9c72d4d476ac9373945892e7d6d9fda`。
- 固定受测 S：`f6e278c4870ea7bb75e61e399761b4ea0dd5045d` / Tree `b61eda438814fb8bbfa5ad4d4b4788680bf9e185`。
- Draft PR：[PR #60](https://github.com/weeleng/car_weight/pull/60)，目标 `master-jdk17`。

## 状态

- CP-00：完成。基线、授权、需求工作簿、忽略 `backend.zip` 的指令与分支已核实。
- CP-01～CP-03：完成。后端远程查询、名称字段、重复校验、前端远程选择与登录页整改均已实现并验证。
- CP-FINAL：完成。固定受测提交与 Draft PR 已建立；最终交付文档集中提交并回读。
- 当前状态：`REVIEW_PENDING`，等待 ChatGPT / 负责人独立审核；未合并、未关闭任务。

## 工作区与恢复

- 固定受测后不再修改业务源码、测试或配置；后续只更新任务交付文档。
- 本轮实际启动的临时后端（`127.0.0.1:48180`）与静态预览服务（`127.0.0.1:48080`）均已停止。
- 本任务未新增数据库迁移、菜单、权限或依赖；共享开发库仅用于只读 HTTP 验证，未写入破坏性测试夹具。
- 交付入口见 [DELIVERY.md](DELIVERY.md)、[EVIDENCE.md](EVIDENCE.md) 与 [chatgpt-recovery-handoff.md](chatgpt-recovery-handoff.md)。
