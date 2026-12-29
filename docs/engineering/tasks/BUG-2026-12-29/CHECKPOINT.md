# BUG-2026-12-29 检查点

## CP-00 — 完成

- 基线：`master-jdk17` 提交 `62f60763594028d00a63acb9fc8cd8ba9ced2d1f` / Tree `b63da8e79a73789471851d0180c84787b91560e3`。
- 任务分支：`engineering/bugfix-2026-12-29`，从固定基线创建，工作区初始干净。
- 需求来源：私有仓库 `weeleng/car_weight_evidence@9742f76f4d47f2e45dc18e310a98a11863ff3aa8`；已读取 `bug_report/车载称重功能修改需求-2026-12-29.xlsx`（SHA-256 `c051cf01140668d82ce475417dbbf54a3e7b752596cacdbb07731bd0b794d224`），共 24 项；按负责人修正指令忽略 `backend.zip`。
- 影响范围：sanitation-base、sanitation-device 与登录页/前端 API；不新增表、字段、迁移、菜单、权限或依赖。
- 当前状态：`IN_PROGRESS`，开始 CP-01 实现。
