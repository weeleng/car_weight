# CP-05 独立运行夹具

使用 [Compose](compose.yaml) 和临时环境变量，测试专属 loopback 端口，Docker VFS 磁盘受限时顺序运行。MySQL 区段复用 CP-04 隔离 DDL，未纳入正式迁移。依赖 PyMySQL 1.1.2（RSA 支持）、Pika 1.3.2。代理按合成实验的有限 SQL 及 AMQP 帧设计。[执行命令](../../evidence/cp-05/execution.md) · [验证报告](../../CP-05-validation-report.md)
