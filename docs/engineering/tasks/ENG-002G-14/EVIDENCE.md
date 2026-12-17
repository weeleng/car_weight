# 证据记录

通过 git ls-remote、git show 和路径属性比对核查两个固定提交。业务白名单 SHA-256 为 `6522a43102521cc2252d0f2cc6d9c5872ed4e84cf3e40cad723b183b327a2e9d`，证据白名单为 `4d4ae36ad2aa5c2df5f583fc685e86cf276f99c29b7b43abe5e59afe82108d36`。编号、唯一性及 A/M 属性检查退出 0。

检查本机 Docker Engine 29.10.2、MySQL 8.4 固定镜像可用性、磁盘和开发工具。项目 JDK 21、Maven 3.9.12 工具链可选用，Java 编译级别保持 17。Node 24.24.0、pnpm 10.33.2 已查询。尚未启动或连接 ENG-002G-14 的持久化隔离实例。
