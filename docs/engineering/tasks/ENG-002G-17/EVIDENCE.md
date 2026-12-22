# ENG-002G-17 实施证据

证据范围固定为批准材料附件 E。运行验证使用独立 MySQL 8.4.13、回环 Redis、RabbitMQ 及完整 Server，固定 RuoYi 基线显式 baseline 0。新库与升级库独立。历史目录、校验和、批准 SQL 及业务保护清单按实际字节核查。

原始构建、迁移、定向 JUnit、浏览器、HTTP 和 SQL 记录在本机持久目录 `/home/jimmy/workspace/eng002g17-validation`。归档挑选必要材料，保留失败及定向复验，成员清单逐项记录字节长度和 SHA-256。浏览器和接口证据使用隔离合成业务数据。环境记录省略数据库、Redis、RabbitMQ 认证信息、Token、Cookie、账户密码及原始运行配置。

正式归档 [G17 固定证据目录](https://github.com/weeleng/car_weight_evidence/tree/af42e430e0776a4ae10a3a81d9cfa3f24eb41197/evidence/ENG-002G-17)。提交 `af42e430e0776a4ae10a3a81d9cfa3f24eb41197`，Parent `e2082e620623f3066bbae7885fea6c0a05f630c0`，Tree `8976635cbf0a3824d00cd9c6820cbe08d9e6c855`。六条新增，SHA256SUMS 外层五项通过，文件摘要 `02fd2a934964f5b0289005d1d3eb618d3d41608119df55ecec01a2f52cd902c1`。ZIP 共 59 项，58 条内容摘要及 ZIP CRC 通过。实施清单含全部 57 条，重点保护清单比对 1,309 条。证据验收表 AC-30 为归档时快照，最终 Draft PR 回读见 DELIVERY.md。

## G17-FIND-01 追加归档

[固定整改证据目录](https://github.com/weeleng/car_weight_evidence/tree/c427f5d52e2475e885e1c71e60566943920df699/evidence/ENG-002G-17/finding-01) 仅追加三条路径。提交 `c427f5d52e2475e885e1c71e60566943920df699`，Parent `af42e430e0776a4ae10a3a81d9cfa3f24eb41197`，Tree `f442d3ba80cd7974605bfb42e1d91fadac884a53`。原六文件及历史记录保持原 Blob。

`SHA256SUMS` 摘要 `5d141e045711d33d92b033760b5b973d563f3f471c1ced6293ab017f9c89484a`，两条外层摘要均通过。ZIP 摘要 `6cd6c458b34a4cf56a03f637eb9d1d533cebd9bdae007cc5e517fbf115ee1fa9`，校验 8 个内容成员及 ZIP CRC。归档包含构建及测试日志、三份 JUnit XML、受测差异和迟到称重验证记录。
