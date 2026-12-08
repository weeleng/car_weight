# CP-04 固定树事务调查

固定树 `210a36c5e53f702703a681fa7f16127df1765f1e`。源码审阅，所列框架运行均 NOT_RUN。

| 证据 | 已有能力、复用及约束 |
|---|---|
| [sanitation-modules/README.md](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/sanitation-modules/README.md) | 环卫模块装配，INGEST 仅设计和骨架 |
| [db/migration/ingest/README.md](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/db/migration/ingest/README.md) | 独立逻辑库迁移规则，未定位正式 INGEST 表、Outbox/Inbox 和 Flyway 脚本 |
| [yudao-server/src/main/resources/application-local.yaml](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/yudao-server/src/main/resources/application-local.yaml) | spring.datasource.dynamic 和 primary: master；默认数据源路由不能保证三写同资源 |
| [TenantDatabaseInterceptor.java](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/core/db/TenantDatabaseInterceptor.java) | 租户 SQL 过滤；全局身份登记须受控，禁止普通查询跨租户 |
| [DataPermissionRuleHandler.java](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/yudao-framework/yudao-spring-boot-starter-biz-data-permission/src/main/java/cn/iocoder/yudao/framework/datapermission/core/db/DataPermissionRuleHandler.java) | 业务数据权限的 SQL 拦截机制 |
| [IotHttpUpstreamHandler.java](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/http/handler/upstream/IotHttpUpstreamHandler.java) | 传输转发及 messageId，不证明真实事务 |
| [IotRabbitMQMessageBus.java](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/yudao-module-iot/yudao-module-iot-core/src/main/java/cn/iocoder/yudao/module/iot/core/messagebus/core/rabbitmq/IotRabbitMQMessageBus.java) | postConfirmed 以 correlated confirm 配合 mandatory return；register 有 NACK 与有界 requeue；不代替 T1/T2 |
| [IotRabbitMQMessageBusConfirmTest.java](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/yudao-module-iot/yudao-module-iot-core/src/test/java/cn/iocoder/yudao/module/iot/core/messagebus/core/rabbitmq/IotRabbitMQMessageBusConfirmTest.java) | 可参考确认与退回测试；本阶段未运行原工程 |
| [script/database/migration-runner/README.md](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/script/database/migration-runner/README.md) | 独立数据库迁移工具及逻辑库边界 |

Spring 事务和 MyBatis-Plus SQL 操作须绑定同一 INGEST 物理资源与明确事务管理器；动态数据源或跨模块方法的 @Transactional 并不能提供跨库原子性。建议正式集成时证明实际连接、代理调用、传播、路由时点、提交与异常日志。INGEST、BUSINESS、TRACK 各自拥有本地事务。既有消息消费及重试机制可做参考，死信、Outbox Relay/Inbox 和事务关联需本项目独立验收。
