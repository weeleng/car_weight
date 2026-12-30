# BUG-2026-12-29 ChatGPT 恢复入口

## 固定入口

- 需求原件：`weeleng/car_weight_evidence@9742f76f4d47f2e45dc18e310a98a11863ff3aa8`，`bug_report/车载称重功能修改需求-2026-12-29.xlsx`。
- Draft PR：[weeleng/car_weight#60](https://github.com/weeleng/car_weight/pull/60)。
- 固定受测提交：[f6e278c4870ea7bb75e61e399761b4ea0dd5045d](https://github.com/weeleng/car_weight/commit/f6e278c4870ea7bb75e61e399761b4ea0dd5045d)。
- 固定受测 Tree：`b61eda438814fb8bbfa5ad4d4b4788680bf9e185`。
- 任务文档目录：`docs/engineering/tasks/BUG-2026-12-29/`（读取 PR 当前 HEAD 中的完整版本）。

## 审核入口

1. [TASK.md](TASK.md)：固定 Base、需求来源、24 项范围与忽略 `backend.zip` 的指令。
2. [MODIFICATION-RECORD.md](MODIFICATION-RECORD.md)：逐项实现、逻辑删除评估、首次失败和修正。
3. [EVIDENCE.md](EVIDENCE.md)：命令、退出码、20 项 Java 测试、HTTP 和 108 项浏览器结果。
4. [DELIVERY.md](DELIVERY.md)：交付锚点、范围、限制和审核状态。

## 状态

- 当前状态：`REVIEW_PENDING`。
- PR 状态：OPEN / Draft / 未合并；目标 `master-jdk17`。
- 未授权动作：自动合并、关闭任务、生产迁移、生产部署、连接真实外部地图或统计服务、解除历史生产阻断。
- 本任务未要求指定模型，未声明未经观测的模型或费用字段。
