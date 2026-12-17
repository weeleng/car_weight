# 证据记录

通过 git ls-remote、git show 和路径属性比对核查两个固定提交。业务白名单 SHA-256 为 `6522a43102521cc2252d0f2cc6d9c5872ed4e84cf3e40cad723b183b327a2e9d`，证据白名单为 `4d4ae36ad2aa5c2df5f583fc685e86cf276f99c29b7b43abe5e59afe82108d36`。编号、唯一性及 A/M 属性检查退出 0。

检查本机 Docker Engine 29.10.2、MySQL 8.4 固定镜像可用性、磁盘和开发工具。项目 JDK 21、Maven 3.9.12 工具链可选用，Java 编译级别保持 17。Node 24.24.0、pnpm 10.33.2 已查询。尚未启动或连接 ENG-002G-14 的持久化隔离实例。

## CP-01 实际隔离迁移

新库、已有 V0003 称重/原件夹具升级、历史 weighing 目标均通过实际 MySQL 8.4 baseline、validate、migrate、validate 和重复迁移。新库应用四个版本，升级仅应用 V0004，历史目标应用三个版本，重复迁移均 applied=0。升级前后原件字节摘要、重量、旧归属状态及已执行校验和一致，V0004 新明细字段保持 NULL。

首次新库 Flyway 应用四个版本成功，但 Runner 迁移后目录校验退出 2。保留原日志与独立实例。MySQL 将 BIT 字面值 b'0' 回显为 0x00，修正目录表示比较后，原实例只读 validate 成功，全新实例各阶段退出 0。
