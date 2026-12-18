# 实施检查点

CP-00 起于固定 Base，暂存范围为本任务初始文档。无同名远端任务分支或 PR，原工作区保持原状。下阶段执行固定 DDL/seed、Runner 和隔离迁移。

## CP-01 STOP-05

初始检查点 `fb5783f39be96b9ec58da1e422fc74f392fe5d38`。固定 SQL 均逐字节核对并保存。Runner `migrate review` 执行 V0005 后于 `catalog-after-migrate` 退出 2。只读定位为 `Unexpected check constraints`，MySQL 以 `_utf8mb4` 引入符呈现 V0005 的三个枚举 CHECK。现有目录比较直接比对规范化文本，DDL 与目录表达分歧。

隔离失败实例、数据卷及历史保持原状。后端草稿没有编译、HTTP、数据库或浏览器验收。恢复需处理已触发的 STOP-05，在批准的 Runner 路径对比等价字符集字面量并保留枚举、CHECK、历史保护，再使用独立的 V4→V5 目标复验。
