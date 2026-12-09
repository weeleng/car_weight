# 实施范围

新增独立 sanitation-http-codec，父 Reactor 仅增加模块。以 JDK 基础模块为下游依赖，使用 BOM 管理 Jackson databind，JUnit 为 test。C-02 偏移时间保留瞬时与精度，C-03 基础整克保持精确，C-04 原件与摘要不产生权威提交或释放授权，C-05 不接入事务，C-06 隔离 Mapper；C-01 不影响部署和拓扑。已对照 ADR-008/028、DEC-017、ENG-002G-06 候选字典与 ENG-002G-06A 局部批准。全局 Mapper 的数字及 LocalDateTime 定制保持原样。

## 线格式边界

- `TerminalJsonCodec` 构造私有 Mapper，注册显式适配器，仅读写明确允许的基础类型。严格 UTF-8 Reader 阻止 Jackson 自动探测 UTF-16/32；本实现拒绝 UTF-8 BOM，后续正式兼容策略留待审批。
- `OriginalPayload` 对解码后的原始字节校验 SHA-256。原件、投影和终端附录各自独立；`abc` 等合成向量不涉及设备帧、来源认证或权威保全。空字节及 8193 B 往返仅为表示测试。
- 封闭的原件摘要对和版本组合拒绝未知字段，并区分缺失、显式 null 和错误 Token。字段名及必需性适用于两个基础组合。合成版本只验证各值独立，无支持清单或降级。
- 整克始终使用 JSON 整数。JavaScript 普通 Number 无法精确表达全部 signed long。时间规范化可以将 +00:00 表达为 Z，保留瞬时、偏移值及小数秒。
- 默认 Jackson 可探测字节编码，在常见 DTO 绑定中可做类型转换。这里由严格 Reader、显式 Token、重复键检测及尾随 Token 检查限制入口。Jackson StreamReadConstraints 现场记录为深度 1000、数字长度 1000、字符串长度 20000000、字段名长度 50000，文档总长和 Token 总数为 -1（默认不限）。这些是解析器配置。
- `JsonCodecException` 提供固定消息，去除可携带输入的底层 cause。Mapper 不使用 Default Typing、自动发现、Spring Bean 或应用装配。
- 框架 `YudaoJacksonAutoConfiguration` 注册 `NumberSerializer` 和本地日期时间时间戳适配器，并调用 `JsonUtils.init`。现有 `NumberSerializer` 的范围判断在 JavaScript 安全整数上下界处输出字符串。新 Mapper 的隔离由普通 Jackson 实测及源码对照支持，真实 Spring 容器验收仍为 NOT_RUN。
