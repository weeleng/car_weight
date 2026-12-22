# ENG-002G-17 实施证据

证据范围固定为批准材料附件 E。运行验证使用独立 MySQL 8.4.13、回环 Redis、RabbitMQ 及完整 Server，固定 RuoYi 基线显式 baseline 0。新库与升级库独立。历史目录、校验和、批准 SQL 及业务保护清单按实际字节核查。

原始构建、迁移、定向 JUnit、浏览器、HTTP 和 SQL 记录在本机持久目录 `/home/jimmy/workspace/eng002g17-validation`。归档挑选必要材料，保留失败及定向复验，成员清单逐项记录字节长度和 SHA-256。浏览器和接口证据使用隔离合成业务数据。环境记录省略数据库、Redis、RabbitMQ 认证信息、Token、Cookie、账户密码及原始运行配置。
