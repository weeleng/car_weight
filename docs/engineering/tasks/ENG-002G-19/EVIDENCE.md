# ENG-002G-19 证据

采用固定设计及 DDL，实际运行使用 G19 独立 MySQL 8.4.13、回环 Redis 独立数据库和 RabbitMQ vhost。开发共享库未施加 V0008。原始运行记录及复验保存于本地隔离证据目录，按批准范围集中持久化。

## 私有固定证据

Commit `8bec4058570c58f77553a4c1afd41f834c65a7e0`，Parent `a6a94354ece43f8f290a635ccf49556a5171b461`，Tree `c963aab38f1d46b357e07d0500668f43131980da`。实际只新增六条授权路径。清单 SHA-256 为 `81fa2c68b63948495473703ae32139c076c11309efdc97929d305865ed1d2c57`。

验证包为 359,249 字节，SHA-256 为 `65d321b7b5e0dcc11f9ba2efa08ce182c3926443dd3617830c747090952ddd7a`。从固定 Git 对象回读验证 96 个证据文件摘要及成员清单，共 97 个成员。业务保护清单核实 12,260 个未授权变更路径保持对象和 mode。原失败和修复复验、真实 JUnit/HTTP/浏览器/Excel、迁移、数据量及隔离结果均归档。私有 AC-24 为创建 Draft 前的历史快照，最终判定见业务 DELIVERY.md 及 [Draft PR #51](https://github.com/weeleng/car_weight/pull/51)。

[固定私有证据](https://github.com/weeleng/car_weight_evidence/tree/8bec4058570c58f77553a4c1afd41f834c65a7e0/evidence/ENG-002G-19)
