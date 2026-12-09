# 正式实施范围

批准从正式基线 `c95dfea5605a794c9f9d7bc61792d66a08749cb3` 的 ENG-002G-06A 七项限定结构和本任务实施原文取得。[本轮授权](TASK.md) · [限定审批](../ENG-002G-06A/HTTP-limited-approval-record.md)

| 组件 | 批准及约束 | 计划边界 |
|---|---|---|
| 三类版本表示 | HTTP-02/11、C-01/06 | 独立内部值，不定义版本清单、URL 或降级 |
| U64、整数克、偏移时间 | HTTP-04、C-02/03/04 | 精确 Java 表示、内部解析规则；不决定发行范围、重量业务范围或正式 HTTP 错误 |
| 原件、Base64、SHA-256 | HTTP-01/05、C-04 | JDK、不可变原件、解码字节摘要；无业务上限、来源认证或持久化 |
| DTO、响应分层、适配器接口 | HTTP-01/04/08、C-04/06 | DTO 片段、逐事件泛型载荷、未装配 SPI；无真实请求或权威状态 |
| 分层验收 | HTTP-12 | L1/L2 实测范围逐项记录，Jackson、L3～L7 单列 |

实际模块 sanitation-common 是默认 Reactor 的名称和包根已有定义的基础 JAR；IoT Gateway 未加入默认 Reactor。根 POM release 17、Spring Boot 3.5.16、Surefire 3.5.3；父 POM 继承 Spring Boot BOM 管理的 JUnit。全局 Jackson 对 Long 和 LocalDateTime 有定制，CommonResult 与现有 Web 配置均保持。偏移时间作为线边界值，转业务绝对时间使用 Instant；整克采用有符号 64 位，精确千克换算不等于正式 API 定版。
