# ENG-002G-07 实施授权准备

建议任务“平台 HTTP 基础契约组件正式开发”。编号只作建议；尚未启动或获准实施。负责人应逐项授权下面允许的路径、测试及停止条件。

## 固定树模块与工具链

[固定根 POM](https://github.com/weeleng/car_weight/blob/65a1c47d17b674f6655b095dd1b5cbbf76ccb182/pom.xml)声明 Java release 17、Spring Boot 3.5.16、Surefire 3.5.3。CI 用 JDK21、Maven 3.9.12。默认 Reactor 包含 sanitation-modules，IoT 行注释；[模块骨架](https://github.com/weeleng/car_weight/blob/65a1c47d17b674f6655b095dd1b5cbbf76ccb182/sanitation-modules/README.md)中 sanitation-common 为基础无业务依赖空 JAR，设备及事件模块各有 API/Biz。IoT Gateway 已有 HTTP handlers，但分支上默认 Reactor 未装配 IoT，本首批不接入网络。C-06 保留所有权和公开契约。

现有 yudao-common 含 CommonResult、JsonUtils、ValidationUtils，框架 Web starter 有 YudaoJacksonAutoConfiguration，对 Long 与 LocalDateTime 有现存处理。审批前须复验其与本线类型的交互，不改全局 ObjectMapper、CommonResult、Jackson 配置或 Validator，不复用任何可能使用毫秒数字替代带偏移时间的默认转换。Sanitation-common 当前 POM 无依赖；优先 Java 标准库，禁止新增运行依赖。测试建议仅新增模块 test scope 的 BOM 管理 JUnit 依赖，须负责人在 07 明确授权，根 POM 不改。

## 推荐白名单及验收

推荐实际模块 `sanitation-modules/sanitation-common`，拟用其 `src/main/java/cn/iocoder/yudao/module/sanitation/common/http` 与对应 `src/test/java` 路径。下列均为纯函数、DTO 片段或未装配 SPI，不加 Bean、Controller、服务调用或模块依赖。除测试依赖外不建议 POM 改动。

| 组件及候选子包 | 已批及依赖 | 独立性、待批范围及禁止运行语义 | 验收向量 |
|---|---|---|---|
| A 版本表示 version | HTTP-02/11，C-01/06 | 可独立表示 major/显式消息和设备版本；支持清单、正式路由待 DEC-017 | 分离三类版本，拒绝隐式降级 |
| B DTO 片段 model | HTTP-04，C-02/03/04 | 可独立表示，完整字段字典/必填与公共线封装等待 DEC-017/业务审批 | 可选值不虚构默认，关联 ID 与事件分离 |
| C U64 codec | HTTP-04，C-04 | 可独立表示，禁据此判断发行范围或唯一性 | 0、2^53+1、2^64−1；负值、前导零及溢出 |
| D 整数克 codec | HTTP-04，C-03 | 可独立保护精度，计量舍入、双桶和业务范围待 DEC-005 | 拒绝小数及静默溢出 |
| E 偏移时间 codec | HTTP-04，C-02 | 偏移时间可独立，业务精度与可空条件待 DEC-017 | UTC 和非零偏移往返；缺偏移拒绝 |
| F Base64 codec | HTTP-05，C-04 | 只做规范编码；禁止硬编码 8192 B 或业务限额 | 空/非空表示测试、填充与非规范输入 |
| G SHA-256 codec | HTTP-05，C-04 | 可计算比对摘要，禁据此宣告来源可信 | 原字节向量与变异，区分编码串摘要 |
| H 原件与投影 model | HTTP-01/05，C-04/06 | 分层和引用可独立；持久化、归档冲突仍待 | 原件位序不变，投影变化不改变摘要 |
| I 传输与业务 response | HTTP-08，C-04/05 | 只允许独立结构与逐事件承载；正式枚举、错误、查询和批量待 DEC-017/TX | HTTP 成功形态不能构造权威提交或释放凭据 |
| J 基础校验 validation | HTTP-04/12，C-02/03/04 | 仅已批表示及负例，完整 HTTP 请求校验待批准 | UTF-8、格式、边界、未知值、无默认 |
| K 适配器接口 spi | HTTP-01，C-01/04/06 | 可定义不装配的纯接口；禁止设备字节布局、网络、认证或持久实现 | 合成原件及转换追溯，仅测试夹具 |

获准后建议执行 JDK17 release 的模块单元测试、合成黄金向量及负例。建议 Maven `-pl sanitation-modules/sanitation-common -am test` 并确认实际执行未跳测，记录版本、SHA、退出码及报告。停止条件为已批准结构范围完成、测试与隔离通过、无运行时装配；若需要发布线字段、变更正式 DEC 或实现依赖能力，暂停并请负责人单独审批。

禁止开放事件 Controller、状态查询、批量部分提交、身份发行/幂等 DB、Bearer/HMAC、租户/项目、INGEST、T1/T2、Outbox/Inbox、消息、签发、回收、设备解析、迁移或部署。HTTP-03/06/07/09/10、HTTP-08 权威部分及 DEC-017 未批准内容继续待联合审批。[批准记录](HTTP-limited-approval-record.md)
