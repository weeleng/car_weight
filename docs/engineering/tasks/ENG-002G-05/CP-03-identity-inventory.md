# CP-03 固定树调查

固定起点 `1cd84cc1257e029c0fbbafd60af284f5a70c4a34`；源码和目录调查，全部运行验证 NOT_RUN。

| 文件 | 定位 | 实际能力与复用限制 |
|---|---|---|
| [IotDeviceMessageUtils.java](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/yudao-module-iot/yudao-module-iot-core/src/main/java/cn/iocoder/yudao/module/iot/core/util/IotDeviceMessageUtils.java) | generateMessageId / fastSimpleUUID | 传输 UUID、可供关联；不跨重发稳定 |
| [IotHttpUpstreamHandler.java](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/http/handler/upstream/IotHttpUpstreamHandler.java) | HTTP 上行回 messageId | 适配现有传输关联；不证明 T1 |
| [IotDeviceDO.java](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/yudao-module-iot/yudao-module-iot-biz/src/main/java/cn/iocoder/yudao/module/iot/dal/dataobject/device/IotDeviceDO.java) | id / productKey / deviceName | 业务设备表主键及产品设备引用；需要映射到供应商 UID，不能代替 |
| [TraceFilter.java](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/yudao-framework/yudao-spring-boot-starter-monitor/src/main/java/cn/iocoder/yudao/framework/tracer/core/filter/TraceFilter.java) | doFilterInternal | 链路追踪可参考；不具备事件级去重 |
| [sql/mysql/ruoyi-vue-pro.sql](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/sql/mysql/ruoyi-vue-pro.sql) | PRIMARY KEY / UNIQUE INDEX | 现有 MySQL 约束用法；没有获批全局源身份索引 |
| [TenantDatabaseInterceptor.java](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/core/db/TenantDatabaseInterceptor.java) | getTenantId / ignoreTable | 租户上下文驱动 SQL 插件；全局索引服务须独立最小权限，禁止业务绕过 |
| [IdempotentAspect.java](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/yudao-framework/yudao-spring-boot-starter-protection/src/main/java/cn/iocoder/yudao/framework/idempotent/core/aop/IdempotentAspect.java) | 环绕拦截和临时 Redis 协调 | 请求级辅助；过期、故障时仍须权威唯一约束 |
| [IotRabbitMQMessageBus.java](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/yudao-module-iot/yudao-module-iot-core/src/main/java/cn/iocoder/yudao/module/iot/core/messagebus/core/rabbitmq/IotRabbitMQMessageBus.java) | post / CorrelationData | 消息投递及确认关联；非消费唯一性和事务提交保证 |
| [sanitation-modules/README.md](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/sanitation-modules/README.md) | Maven 装配与模块边界 | 环卫模块骨架，不代表已有权威事件存储 |
| [db/migration/ingest/README.md](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/db/migration/ingest/README.md) | 版本迁移目录 | 仅迁移规则；没有正式 INGEST、Outbox、Inbox 迁移 |

检查根 Reactor、环卫业务目录、IoT Gateway/core/biz、框架 tracer/tenant/protection 和数据库迁移。未发现已启用的权威 HTTP 事件接入链、发放稳定请求 ID 的专项入口或该链路的正式 Outbox/Inbox 数据与生产幂等实现。既有测试夹具不构成生产运行证据。
