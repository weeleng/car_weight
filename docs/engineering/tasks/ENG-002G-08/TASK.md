# ENG-002G-08：平台 HTTP JSON 线格式与 Jackson 编解码组件正式开发

## 0. 任务性质及执行角色

你是垃圾车载称重系统项目的正式工程实施代理 Codex。

ChatGPT 主控负责工程监督、技术审批组织、独立 GitHub 审核和验收；项目负责人负责技术决定、实施授权、PR 合并及任务关闭批准。

本任务已取得项目负责人明确的限定技术设计及正式代码实施授权。

本任务不是候选技术实验，不是纯文档任务，也不是完整 DEC-017 决策实施任务。

应在正式 Maven 工程中实现可复用、可编译、可测试的 Jackson JSON 基础编解码组件。

除出现明确阻断条件外，连续执行 CP-000、CP-01、CP-02、CP-03、CP-FINAL，不需要在每个检查点等待人工批准。

CP-FINAL 完成后必须暂停，等待 ChatGPT 主控独立审核。

禁止自行合并 PR、关闭工程任务、批准其他技术决定或扩大实施范围。

---

## 1. 仓库、分支及正式基线

仓库：

`weeleng/car_weight`

正式目标分支：

`master-jdk17`

负责人授权基线：

`0491d4dd1cf0aea9fb6c9d1a3e658b2b432e9c14`

前置 PR：

https://github.com/weeleng/car_weight/pull/33

前置任务：

`ENG-002G-07`

前置任务最终提交：

`b8f55571a42668101ab67d3cd83f48d7846a1767`

PR #33 第一父提交：

`c95dfea5605a794c9f9d7bc61792d66a08749cb3`

PR #33 已知 Merge Git Tree：

`1cf888cef8fb4aba6aaa1afacf407eeb68955bc5`

建议任务分支：

`engineering/eng-002g-08-json-codec`

任务目录：

`docs/engineering/tasks/ENG-002G-08/`

新增 Maven 模块：

`sanitation-modules/sanitation-http-codec/`

建议 Java 包：

`cn.iocoder.yudao.module.sanitation.http.codec`

包名属于工程实现建议，应先核对仓库现有命名规范。允许在不改变职责和依赖边界的前提下进行合理调整，并记录原因。

开工前必须实时查询 GitHub 正式目标 HEAD。

若正式目标 HEAD 不等于授权基线，立即暂停并报告，不得自动采用新基线、rebase 或扩大授权。

---

## 2. 项目负责人正式授权原文

必须将以下原文完整持久化至本任务 TASK.md 或独立审批记录，并建立双向引用。不得将摘要替代原文。

> 作为项目负责人，依据正式基线 0491d4dd1cf0aea9fb6c9d1a3e658b2b432e9c14，我批准以下限定 JSON 技术设计：JSON-01 独立 Jackson 编解码边界；JSON-02 规范 U64 字符串；JSON-03 整数克 JSON Token；JSON-04 带偏移时间及精度；JSON-05 Base64 与 SHA-256；JSON-06 null、缺失与类型转换；JSON-07 严格 JSON 解析；JSON-08 版本独立及禁止降级；JSON-09 限定依赖与分层验收。未选事项继续待审批。所有批准遵守上文各项排除范围。
>
> 模块选择：批准新增 sanitation-modules/sanitation-http-codec，允许修改 sanitation-modules/pom.xml 加入 Reactor，保持 sanitation-common 纯 Java，不修改根 POM。
>
> 批准启动 ENG-002G-08，仅实施已批准设计及依赖范围，使用 JDK17 实际 Maven/Jackson 测试。允许在 CP-000 最小补记 PR #33 合并事实及本次授权，不另设治理任务。请生成完整 Codex 开工指令。
>
> 禁止全局 Jackson 修改、正式 Controller、身份发行、认证授权、幂等、可靠事务、权威回执、设备释放及生产部署。完整 DEC-001/017 和其他待决策项保持原状态，8项历史差异及 BLOCK-001～007 保持，不自动关闭历史任务，不覆盖 DEV-11B 和 L3～L7 历史 NOT_RUN。

JSON-01～09 为本任务限定技术审批索引，不是新的正式 DEC 编号。

允许使用 APPROVED_LIMITED 作为本任务记录中的局部说明，但不得擅自扩大全局治理状态枚举或将完整 DEC-017 标记为 APPROVED。

不得擅自占用 APR-GOV-007 或其他正式审批编号。

---

## 3. 开工前强制读取

首先读取实际仓库中的：

- AGENTS.md 及各级适用的工程代理约束。
- docs/engineering/PROJECT_STATUS.md。
- docs/engineering/TASK_REGISTER.md。
- docs/engineering/session-recovery.md。
- docs/engineering/codex-workflow.md。
- 正式架构基线、C-01～06、ADR、ACR、DEC、BLOCK 及验收规则。
- ENG-002G-06 候选 HTTP 契约。
- ENG-002G-06A 七项限定批准记录。
- ENG-002G-07 的 TASK、CHECKPOINT、DELIVERY、EVIDENCE、实施范围及实际源码。
- ENG-002G-07 的 JUnit 测试、黄金向量和 Maven 配置。

重点读取：

`docs/architecture/adr/ADR-008-api-conventions.md`

`docs/architecture/adr/ADR-028-third-party-integration.md`

`docs/architecture/reviews/open-decision-register.md`

`docs/engineering/tasks/ENG-002G-06/contracts/field-dictionary.md`

`docs/engineering/tasks/ENG-002G-06/contracts/contract-versioning.md`

`docs/engineering/tasks/ENG-002G-06/contracts/compatibility-matrix.md`

`docs/engineering/tasks/ENG-002G-06A/HTTP-limited-approval-record.md`

实际核查：

- 根 pom.xml。
- sanitation-modules/pom.xml。
- sanitation-common/pom.xml。
- yudao-dependencies/pom.xml。
- YudaoJacksonAutoConfiguration.java。
- 框架 NumberSerializer.java。
- TimestampLocalDateTimeSerializer.java。
- TimestampLocalDateTimeDeserializer.java。
- JsonUtils.java。
- CommonResult.java。

不得将候选字段字典中的完整字段、业务范围、状态语义或容量限制直接视为已经批准的正式契约。

如果发现本任务授权与生效架构约束冲突，按现有 ACR 流程报告，不得自行解决架构冲突。

---

## 4. 实施范围及依赖约束

### 4.1 模块结构

新增独立 Maven 模块：

sanitation-modules/
- sanitation-http-codec/
  - pom.xml
  - src/main/java/
  - src/test/java/
  - src/test/resources/

允许修改：

`sanitation-modules/pom.xml`

修改仅限将新模块加入现有 Maven Reactor。

禁止修改根 POM、全局 BOM、其他业务模块 POM 或服务器运行装配配置。

新模块依赖方向：

`sanitation-http-codec → sanitation-common`

禁止反向依赖。

保持 sanitation-common 已有纯 Java 运行依赖特性。

本任务原则上不修改 ENG-002G-07 已归档正式源码及测试源码。若现有基础组件存在无法通过适配解决的缺陷，记录复现证据并暂停相关实施，不得静默扩大修改范围。

### 4.2 允许的依赖

新模块允许：

- sanitation-common：compile。
- jackson-databind：compile。
- jackson-datatype-jsr310：compile，仅在确有必要时。
- junit-jupiter：test。

允许上述依赖正常解析所必需的既有 BOM 管理传递依赖。

Jackson 版本必须使用仓库现有依赖管理规则，禁止自行引入其他 Jackson 版本或额外 BOM。

如果现有 BOM 无法管理所需版本，立即报告，不得通过修改根 POM、BOM 或任意指定版本绕过。

禁止新增：

- Spring Web 或 Spring Boot Starter。
- 数据库、ORM、Redis。
- RabbitMQ。
- 认证、安全框架。
- Netty。
- Android 或设备通信依赖。
- 其他未经批准的 JSON 库。

### 4.3 允许的正式实现

- 独立 Jackson ObjectMapper 构造。
- 局部 Jackson Module 或等效显式适配。
- U64 JSON 序列化与反序列化。
- 整数克 JSON 序列化与反序列化。
- 带偏移时间 JSON 编解码。
- Base64 原件编解码。
- SHA-256 摘要表示及一致性校验。
- 版本表示及组合 DTO 的限定 JSON 映射。
- 缺失、null、未知字段和非法 Token 的基础处理。
- 严格 JSON 解析及安全边界。
- 不接入运行时的测试与黄金向量。

### 4.4 禁止实施

禁止：

- 正式 HTTP Controller、路由及接口发布。
- 正式完整 SingleRequest、BatchRequest、EventResult 契约定版。
- 正式支持版本清单。
- 全局 Jackson Module Bean。
- Spring 自动配置或运行时自动发现。
- 修改全局 ObjectMapper、JsonUtils、CommonResult。
- 设备身份发行、Epoch/Seq 发行规则。
- 认证授权、租户及项目权限。
- 幂等及权威状态查询。
- INGEST、T1/T2、Outbox/Inbox。
- RabbitMQ。
- 数据库迁移。
- 权威回执、签发、设备释放。
- VWCP 或供应商设备协议解析。
- 生产部署及生产流量接入。

---

## 5. JSON-01～09 已批准技术规则

### JSON-01：独立 Jackson 编解码边界

使用独立构造的 ObjectMapper。

所有 Module、序列化器和反序列化器必须显式注册。

禁止 findAndRegisterModules 等隐式发现机制。

不得将新 ObjectMapper 或 Module 注册为全局 Spring Bean。

不得修改调用方传入的 ObjectMapper。

如提供对外 codec API，应避免暴露可随意修改的共享 ObjectMapper，优先提供明确的读写入口或受控 ObjectReader/ObjectWriter。

独立编解码器不得影响其他业务 JSON 行为。

### JSON-02：U64 规范 JSON 字符串

复用 ENG-002G-07 的 Unsigned64。

合法范围：

0～18446744073709551615。

合法表示：

`0` 或不带前导零的正十进制数字字符串。

JSON Token 必须为字符串。

拒绝：

- JSON 数字 Token。
- 负数。
- 正号。
- 前导零。
- 空字符串。
- 前后空白。
- 小数。
- 科学计数法。
- 超出 U64 范围。
- 非 ASCII 数字字符。

不得通过 Jackson 默认 coercion 将其他 Token 转换为合法字符串。

0 和最大值的通过只证明表示能力，不代表合法身份发行。

### JSON-03：整数克 JSON Token

复用 WeightGrams。

序列化必须输出 JSON 整数 Token。

反序列化只接受整数 Token。

拒绝：

- 数字字符串。
- 浮点 Token，包括数值等于整数的 1.0。
- 科学计数法形式的浮点 Token。
- 布尔值。
- 超出 signed long 范围的整数。
- 通过浮点转换或截断获得的整数。

测试必须覆盖：

- 0。
- 正数及负数。
- Integer.MIN_VALUE/MAX_VALUE。
- JavaScript 安全整数边界及相邻值。
- Long.MIN_VALUE/MAX_VALUE。
- signed long 上下溢出。

signed long 是基础 Java 表示能力，不是正式业务允许范围。

明确记录 JavaScript 普通 Number 无法精确表示全部 signed long 整数的限制。

不得据此批准正式外部客户端兼容性。

不得改变正式业务千克、数据库 DECIMAL 或计量舍入规则。

### JSON-04：带偏移时间及精度

复用 OffsetTimeCodec 和 OffsetDateTime。

输出 ISO 8601 带明确 UTC 偏移的 JSON 字符串。

必须保留：

- 瞬时语义。
- 原有偏移值。
- JDK 支持的秒小数精度。

测试覆盖 Z、+08:00、负偏移、跨日及纳秒精度。

不要求保留所有输入字符串的逐字符拼写，例如 +00:00 与 Z 的文本差异；应明确区分文本规范化与时间语义丢失。

拒绝无偏移时间、非法日期、数字时间戳及其他不符合已批准表示的输入。

禁止使用服务器默认时区补全。

禁止静默截断为毫秒。

不得批准正式数据库时间映射、业务时间字段必填条件或业务时间精度。

### JSON-05：Base64 与 SHA-256

复用 OriginalBytes、Sha256Digest。

使用规范 RFC 4648 标准 Base64。

摘要为解码后的原始字节的 SHA-256。

摘要输出采用64字符小写十六进制。

摘要输入的规范格式及校验行为应与已批准规则和现有基础类型保持一致；若基础类型存在更宽松行为，允许在新 JSON 边界进行明确的规范检查，不得静默改变基础类型。

测试至少覆盖：

- ASCII 黄金向量 abc。
- 含 0x00、0xFF 的二进制向量。
- Base64 不同填充长度。
- 非法字符。
- URL-safe Base64 混入。
- 非规范填充。
- 非规范尾部填充位。
- 摘要长度错误。
- 摘要字符错误。
- 原件与摘要不匹配。
- 原件防御性复制。
- 8192 B、8193 B 等容量向量。

8193 B 向量用于证明没有误将历史候选8192 B 业务上限硬编码为正式限制。

不得删除 Jackson 自带的合理解析资源保护。

空字节数组的基础编解码行为应与业务合法性分开记录，不得据此批准空原件事件。

禁止将摘要一致性解释为来源认证、签名验证或权威保全。

### JSON-06：null、缺失及默认值

必须区分：

- 字段不存在。
- 字段显式 null。
- 字段具有合法值。
- 字段具有非法值。

禁止将缺失或 null 静默转换为0、空字符串、空字节数组或默认版本。

禁止隐式字符串/数字/布尔类型转换。

对于本任务明确实现的封闭基础结构，未知字段应显式拒绝，或通过经说明的无损保留结构处理，不得静默丢弃。

禁止将封闭测试结构的字段必填性推广为完整业务 DTO 的正式必填规则。

Jackson 对 null 的默认处理可能绕过自定义反序列化器，必须通过真实测试验证，而不能仅检查 deserialize 方法中的逻辑。

### JSON-07：严格 JSON 解析

基础 JSON 入口必须验证：

- UTF-8 编码。
- 重复对象键。
- 根值后的额外 Token。
- 非法 JSON 字符。
- 非标准注释。
- 单引号。
- 非标准未加引号字段。
- NaN、Infinity。
- 非标准尾逗号等宽松语法。

拒绝非法 UTF-8，包括典型截断、多余续字节及非法编码序列。

必须测试 UTF-16/UTF-32 输入不会因 Jackson 自动编码探测而绕过 UTF-8 契约。

若对 BOM 存在未批准的具体兼容规则，应记录当前实现选择及适用范围，不得宣称正式业务契约已经定版。

禁止启用 Jackson Default Typing 或不受控制的多态类型反序列化。

禁止根据外部 JSON 动态加载任意 Java 类。

记录实际生效的 Jackson StreamReadConstraints 及相关资源保护配置。

不得将框架解析阈值登记为正式业务容量上限。

异常输出不得包含完整原件、凭据或其他敏感输入。

测试非法输入时应检查对外异常消息，不能仅验证抛出异常。

### JSON-08：版本独立及兼容性

复用 ProtocolVersions 等已归档基础组件。

路径主版本、消息版本和设备事件版本保持独立。

不得根据其中一个版本自动推断或替换其他版本。

禁止自动降级。

合成版本向量仅用于验证编解码和分离能力。

不得批准实际支持版本集合。

对于尚无正式支持清单的版本值，应区分：

- 表示是否合法。
- 是否获得业务支持。

本任务只负责前者，不建立正式业务版本分派或协商机制。

不得将测试中的版本名称登记为生产支持版本。

### JSON-09：依赖及分层验收

必须在实际 JDK17 环境下使用 Maven 和真实 Jackson 库执行测试。

禁止使用模拟 Jackson、手写替代 JSON 解析器或仅静态检查来替代实际集成测试。

本任务仅验收 L1/L2 范围内的新增编解码能力。

不得声称已完成真实 HTTP L3、认证 L4、事务 L5、设备 L6 或生产 L7。

---

## 6. 建议实现结构

以下类名为实现建议，不是正式 API 命名批准。

可以结合现有源码合理合并或拆分：

- TerminalJsonCodec：独立编解码入口。
- TerminalJsonMapperFactory：受控 ObjectMapper 构造。
- TerminalJsonModule：局部类型适配注册。
- Unsigned64Serializer。
- Unsigned64Deserializer。
- WeightGramsSerializer。
- WeightGramsDeserializer。
- OffsetDateTimeSerializer。
- OffsetDateTimeDeserializer。
- OriginalBytesSerializer。
- OriginalBytesDeserializer。
- Sha256DigestSerializer。
- Sha256DigestDeserializer。
- OriginalPayloadJsonCodec：原件及摘要组合校验。
- ProtocolVersionsJsonCodec：版本独立表示。
- JsonFieldPresence：缺失、null、值的基础区分。
- JsonCodecException：安全的基础异常边界。

不要求机械创建所有类。

优先复用 ENG-002G-07 已有类型、校验和算法，不重复实现 U64、重量、Base64、SHA-256 等核心逻辑。

如使用测试专用组合 DTO，必须明确标记其不是正式业务请求或响应契约。

不得将测试辅助 DTO 作为已冻结的公开 API 发布。

---

## 7. CP-000：正式开工及最小治理同步

### 7.1 实时 GitHub 核查

核实：

- master-jdk17 实际远端 HEAD。
- PR #33 为 CLOSED/MERGED。
- Merge SHA。
- 双父提交顺序。
- 合并树与任务最终树一致。
- 原52条变更路径。
- 37个工程文档/证据文件与15个模块文件的实际范围。
- PR #33 合并后 CI 当前实际状态。
- ENG-002G-07 仍为 REVIEW_PENDING。

如果 CI 已运行，应记录 run ID、head SHA、事件、结论、实际 Maven 参数和测试是否跳过。

CI 未运行则记录 NOT_RUN，不得伪造通过。

CI 失败或出现其他异常，应暂停并报告。

保留主控此前查询时的 NOT_RUN 历史快照。

### 7.2 最小治理同步

允许更新现有工程状态及任务台账：

- 持久化 PR #33 已合并事实。
- 持久化负责人对 PR #33 的归档批准。
- 更新已核实正式基线。
- 登记 ENG-002G-08。
- 保存本任务负责人原文。
- 建立 JSON-01～09 限定批准范围及排除范围。

不得自动关闭 ENG-002G-05A、06、06A、07。

不得回写历史验收结果。

不得另建纯治理任务。

### 7.3 环境及依赖基线

实际执行并记录：

- java -version。
- javac -version。
- mvn -version 或实际 Maven Wrapper 版本。
- JAVA_HOME。
- 当前 Git 分支、HEAD、工作区状态。
- 现有 BOM 管理的 Jackson 版本。
- 现有 JUnit 和 Surefire 版本。
- 现有 Maven 测试跳过配置。
- 当前依赖树。
- 可用磁盘空间。

核查 Maven 实际使用 JDK17，而不是仅检查系统默认 java 命令。

如果环境只有 JDK21，不能将其替代 JDK17 验收。

允许在安全、可用且不修改正式工程配置的情况下准备 JDK17 和 Maven；环境无法满足时暂停报告。

### 7.4 建立任务分支及文件

从授权基线建立任务分支。

建立至少以下文件：

- TASK.md
- PROGRESS.md
- CHECKPOINT.md
- DELIVERY.md
- EVIDENCE.md
- JSON-limited-approval-record.md
- implementation-scope.md
- PR33-post-merge-verification.md
- evidence/

按仓库现有工程治理规范调整文件组织，不重复建立内容相同的台账。

CP-000 完成后提交、推送，并实际回读远端 SHA 和检查点文件。

未确认远端检查点可恢复前，不进入 CP-01。

---

## 8. CP-01：独立 Jackson 与基础类型编解码

完成：

1. 新增 sanitation-http-codec Maven 模块。
2. 修改 sanitation-modules/pom.xml，仅加入新模块。
3. 建立独立 ObjectMapper。
4. 实现 U64 JSON 编解码。
5. 实现整数克 JSON 编解码。
6. 实现带偏移时间 JSON 编解码。
7. 实现相关严格 Token 检查。
8. 建立真实 Jackson JUnit 测试。

必须覆盖 JSON-01、02、03、04 的正向及负向边界。

至少验证：

- U64 完整范围。
- 超过 JavaScript 安全整数的 U64。
- 非法 U64 字符串及数字 Token。
- signed long 重量范围。
- 重量溢出和类型转换拒绝。
- 时间偏移、瞬时、纳秒精度。
- 无偏移时间及数字时间戳拒绝。
- 独立 Mapper 不修改普通 Mapper 的行为。

执行实际 JDK17 Maven 测试。

记录命令、退出码、Surefire 报告和依赖版本。

完成提交、推送及固定 SHA 回读。

---

## 9. CP-02：原件及摘要 JSON 适配

完成：

- OriginalBytes JSON 编解码。
- Sha256Digest JSON 编解码。
- 原件与摘要一致性检查。
- 原件、投影和附录的基础结构隔离。
- 二进制黄金向量。
- Base64 规范性检查。
- 摘要格式及一致性负向测试。
- 8192 B 与8193 B 非业务容量边界测试。
- 防御性复制及无损往返测试。

黄金向量应至少包含独立可验证的已知 SHA-256 值，不得全部使用被测实现动态生成期望值。

必须证明摘要计算对象是解码后的原始字节，而不是 Base64 字符串、JSON 文本或投影对象。

测试不得将合成原件解释为真实设备帧。

完成实际 Maven 测试、证据归档、提交、推送及固定 SHA 回读。

---

## 10. CP-03：组合结构、严格解析及隔离验证

完成：

- 三类版本独立 JSON 表示。
- 缺失/null/值的基础区分。
- 未知字段不静默丢弃。
- 禁止隐式类型转换。
- 重复 JSON 键拒绝。
- 根值后额外 Token 拒绝。
- 非法 UTF-8 拒绝。
- 非 UTF-8 编码绕过测试。
- 非标准 JSON 语法拒绝。
- 多态反序列化安全边界。
- 异常敏感内容保护。
- 解析资源保护配置记录。
- 局部 Mapper 与普通 Mapper 的隔离验证。

隔离验证至少包含：

1. 使用独立 codec 前记录普通 ObjectMapper 的序列化行为。
2. 创建并使用独立 codec。
3. 再次验证原普通 ObjectMapper 行为未改变。
4. 验证新 codec 不依赖全局 Module 注册。
5. 检查未引入 Spring Bean、自动配置或运行时装配。
6. 对现有框架 Jackson 配置及 NumberSerializer 进行实际源码对照。

如果未运行完整 Spring 容器，不得声称真实 Spring 全局 Mapper 集成已经验证。

可以使用普通 Mapper 或合成局部配置证明隔离行为，但必须明确证据边界。

不得为了证明隔离而新增未经批准的 Spring 测试依赖。

记录实际 Jackson 默认行为与本任务显式配置之间的差异。

完成实际 Maven 测试、证据归档、提交、推送及固定 SHA 回读。

---

## 11. CP-FINAL：完整回归与正式交付

### 11.1 实际 Maven 验收

从仓库根目录执行针对新模块及其 Reactor 依赖的完整 clean test。

推荐命令：

`mvn -B -pl sanitation-modules/sanitation-http-codec -am -Dmaven.test.skip=false -DskipTests=false clean test`

如仓库使用 Maven Wrapper，则采用实际适用命令。

应根据实际 effective POM 确认所有测试跳过配置均已解除。

不得通过修改正式根 POM 来解除跳过。

必须检查：

- sanitation-common 实际重新编译。
- ENG-002G-07 原46次测试全部实际执行。
- 新模块实际编译。
- 新模块全部 JUnit 测试实际执行。
- 失败数为0。
- 错误数为0。
- 授权验收所需测试无跳过。
- Maven Reactor 成功。

不得仅依赖 BUILD SUCCESS 判断测试通过。

必须读取 Surefire XML 或等效实际报告，核对每个测试套件的执行数量。

新增测试数量以实际覆盖为准，不得为了凑数量复制无意义测试。

若原46次回归测试未实际执行，不得标记 JSON-AC-13 PASS。

### 11.2 依赖及架构边界

实际检查：

- 新模块 effective POM。
- 新模块完整 dependency tree。
- Jackson core、annotations、databind 实际版本。
- 如使用 jsr310，其实际版本。
- 是否存在 Jackson 版本冲突。
- 正式运行依赖与测试依赖。
- sanitation-common 正式产物仍仅依赖 java.base 的证据。
- 新模块实际字节码或依赖分析结果。
- 新模块没有未经授权的框架或业务依赖。
- 根 POM、BOM、全局 Jackson、JsonUtils、CommonResult 未修改。
- 其他业务模块未修改。
- 没有正式 Controller 或运行时装配。

如果使用 jdeps，应提供完整实际命令及必要 classpath，不能忽略 unresolved dependency 后宣称依赖检查通过。

### 11.3 DEV-11B 限定复验

新增本任务复验记录，例如：

`DEV-11B-revalidation.md`

必须逐项说明：

- 原 ENG-002G-07 DEV-11B 为 NOT_RUN。
- 原历史记录保持不变。
- 本任务实际使用的 Jackson 版本。
- 本任务实际 JDK17/Maven 环境。
- 新增 JSON 编解码能力。
- 实际执行测试及报告。
- 本次复验适用范围。
- 尚未验证的正式 HTTP 和真实 Spring 运行链。

只有实际测试全部满足本任务限定验收要求时，才允许登记：

`DEV-11B — LIMITED_REVALIDATION_PASS`

该描述仅为本任务局部复验结论，不新增全局状态枚举。

不得将 ENG-002G-07 原 DEV-11B 改为 PASS。

不得将 DEV-11B 限定复验扩大为完整 DEC-017 或真实 HTTP 验收通过。

---

## 12. 正式验收矩阵

至少包含以下16项。

| 编号 | 验收事项 | PASS 必要条件 |
|---|---|---|
| JSON-AC-01 | JDK17 Maven Reactor | 实际 JDK17 编译及测试成功 |
| JSON-AC-02 | Jackson 依赖及版本 | BOM 管理、版本实际核查、无越权依赖 |
| JSON-AC-03 | U64 JSON 往返 | 完整表示范围、精确字符串 Token |
| JSON-AC-04 | U64 非法输入 | 非规范字符串、错误 Token、溢出均拒绝 |
| JSON-AC-05 | 整数克 | 精确整数 Token、边界及溢出验证 |
| JSON-AC-06 | 带偏移时间 | 偏移、瞬时及精度无损 |
| JSON-AC-07 | Base64 原件 | 黄金向量、二进制无损、规范编码 |
| JSON-AC-08 | SHA-256 | 独立黄金摘要、原件一致性、错误拒绝 |
| JSON-AC-09 | null 与缺失 | 不静默填默认值、不隐式类型转换 |
| JSON-AC-10 | 严格 JSON | 重复键、额外 Token、非法编码及语法拒绝 |
| JSON-AC-11 | 版本分离 | 三类版本独立、无隐式推断或降级 |
| JSON-AC-12 | Mapper 隔离 | 实际局部隔离测试及全局配置保护 |
| JSON-AC-13 | 历史基础回归 | ENG-002G-07 原46次测试实际执行通过 |
| JSON-AC-14 | 依赖与实施范围 | 无未授权依赖、代码及运行能力 |
| JSON-AC-15 | DEV-11B 限定复验 | 实际 Jackson 测试证据完整 |
| JSON-AC-16 | 治理及远端交付 | 状态保护、远端固定回读、Draft PR 实查 |

每项必须关联：

- 测试类和方法。
- 实际执行命令。
- 日志或报告路径。
- 证据 SHA-256。
- 实际结论。
- 未覆盖范围。

允许根据实际测试进一步拆分子验收项。

禁止将未执行测试标记为 PASS。

禁止将部分验证结果包装成完整验收通过。

若存在 FAIL、BLOCKED、NOT_RUN，应真实保留并说明影响。

---

## 13. 正式状态保护

本任务必须保持：

- DEC-001：PENDING。
- DEC-017：PENDING。
- 其他正式 DEC：原状态。
- 历史 AUTH、IDEM、TX 待决策项：原状态。
- 8项跨阶段契约差异：OPEN。
- BLOCK-001～007：保持。
- L3～L7：NOT_RUN。
- 真实双会话恢复：原 NOT_RUN。
- 历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN：保持。

JSON-01～09 的批准不构成上述正式决策的完整批准。

不得批准正式 API 路径、完整字段字典、正式支持版本、权威状态、业务容量或身份发行。

不得自动关闭任何历史工程任务。

本任务最终状态为 REVIEW_PENDING。

---

## 14. 证据持久化

至少归档：

- 实际基线及远端核查记录。
- PR #33 合并后核查记录。
- JDK17/Maven/Jackson 工具链记录。
- 每个检查点执行命令及退出码。
- 最终 Maven 完整有效日志。
- Surefire XML 或等效机器可读报告。
- 测试套件统计。
- 黄金向量。
- effective POM 或必要的可核验摘录。
- 依赖树及依赖边界检查。
- 解析资源保护配置。
- 全局配置隔离验证记录。
- 正式代码范围检查。
- DEV-11B 限定复验报告。
- 最终验收矩阵。
- SHA256SUMS。

不得将包含真实凭据、Token、敏感环境变量的日志提交到 Git。

必要的日志脱敏必须记录处理方式，不得改变测试结果或伪造原始输出。

对历史证据清单执行必要的完整性复算，保留原始证据文件。

历史文件数及哈希数必须根据实际仓库计算，不得硬编码此前报告中的数字。

本阶段新增证据应具有可重复验证的 SHA-256 清单。

---

## 15. Git 提交及远端交付

检查点：

- CP-000。
- CP-01。
- CP-02。
- CP-03。
- CP-FINAL。

建议每个检查点形成独立可恢复提交。

提交消息应包含 ENG-002G-08 及检查点编号。

每个检查点必须：

1. 检查工作区及变更范围。
2. 执行本检查点必要测试。
3. 持久化证据。
4. 提交。
5. 推送任务分支。
6. 实际回读 GitHub 远端 HEAD。
7. 确认提交父链及检查点文件可恢复。

禁止 force push、覆盖历史提交或修改正式目标分支。

如果 CLI 出现 HTTP 401 或其他鉴权失败：

- 保存真实错误。
- 不输出凭据。
- 不反复进行无效鉴权重试。
- 如可使用已授权 GitHub 连接器，可按实际权限完成任务分支提交。
- 核对远端提交父链。
- 核对本地与远端文件内容。
- 明确区分本地提交 SHA 和远端提交 SHA。
- 后续恢复以实际远端 SHA 为准。

不得将本地不同提交链强推覆盖远端。

无法可靠完成远端提交时暂停，不得声称检查点已交付。

---

## 16. CP-FINAL Draft PR

目标分支：

`master-jdk17`

任务分支：

`engineering/eng-002g-08-json-codec`

创建 Draft PR。

建议标题：

`ENG-002G-08: isolated Jackson HTTP JSON codec foundation`

PR 正文必须说明：

- 正式起始基线。
- 负责人授权。
- JSON-01～09 限定范围。
- 新模块及依赖。
- 实际 JDK17/Maven/Jackson 版本。
- 原46次测试回归结果。
- 新增测试实际数量及结果。
- DEV-11B 限定复验结果。
- 未实施范围。
- 正式 DEC/BLOCK 状态保护。
- 各检查点 SHA。
- 证据路径。
- 已知限制。

不得启用自动合并。

不得自行将 Draft 转为 Ready for review。

不得自行合并。

必须实际回读 PR 状态、Base、Head、变更路径及提交数量。

JSON-AC-16 的远端交付部分只能在实际推送和 PR 创建之后验收。

如果 CP-FINAL 提交前该项尚未执行，应保留 NOT_RUN 快照，并在提交后的交付报告中给出实际核查结果。

禁止在提交前伪造最终远端 SHA 或 PR 编号。

---

## 17. 暂停及阻断条件

出现以下情况时暂停并报告：

- 正式基线漂移。
- 正式架构约束冲突。
- 无法取得 JDK17。
- Maven 依赖无法在授权范围内解决。
- 必须修改根 POM、BOM 或全局 Jackson 才能继续。
- 必须修改 sanitation-common 已归档源码才能满足本次需求。
- 需要扩大业务字段、身份、认证或权威状态语义。
- 原46次测试回归失败。
- 新增关键测试失败且无法在授权范围内修复。
- 发现正式状态或历史证据被意外修改。
- 远端检查点无法可靠恢复。
- PR #33 合并后 CI 出现失败或其他需要人工判断的异常。

对于可在授权范围内修复的普通实现错误，应先修复并重新运行测试，不必因每次开发中间失败请求人工批准。

不得通过删除测试、跳过测试、降低断言或放宽已批准格式绕过失败。

---

## 18. 会话恢复与上下文管理

遵守仓库现有 session-recovery 和 codex-workflow 规范。

每个检查点应持久化：

- 当前任务及授权。
- 已完成事项。
- 实际远端 SHA。
- 下一检查点。
- 待解决问题。
- 验收及证据位置。
- 禁止事项。

如出现上下文压缩、会话中断或恢复风险，应先保存当前可恢复检查点。

不得伪造精确剩余 Token 数量。

若需要切换会话，提供基于实际远端 SHA 的最小恢复指令。

本任务不要求额外执行真实双会话恢复实验，不改变历史 NOT_RUN 状态。

---

## 19. 最终交付报告格式

完成后向 ChatGPT 主控提交：

### A. 工程状态

- ENG-002G-08 当前状态。
- 正式目标 HEAD。
- 任务分支。
- 任务最终远端 HEAD。
- Draft PR 链接及状态。

### B. 检查点

逐项列出 CP-000～CP-FINAL 的实际远端 SHA。

### C. 正式实现

- 新增模块。
- 正式 Java 类及职责。
- 新增依赖及实际版本。
- Maven Reactor 变更。
- 未修改的受保护范围。

### D. 实际测试

- JDK17 版本。
- Maven 版本。
- Jackson 版本。
- Surefire 版本。
- 原46次回归测试结果。
- 新增测试执行数量。
- 失败、错误、跳过数量。
- 最终实际 Maven 命令。
- 测试报告及日志链接。

### E. 验收矩阵

列出 JSON-AC-01～16 的实际 PASS、FAIL、BLOCKED、NOT_RUN。

明确 DEV-11B 限定复验结论。

### F. 证据及远端回读

- 实际变更文件数。
- 实际提交数。
- 固定 SHA 文件回读结果。
- 新增证据哈希复算结果。
- 历史证据哈希复算结果。
- 本地工作区状态。
- 本地与远端 SHA 是否一致及原因。

### G. 正式状态保护

明确：

- DEC-001/017 及其他正式待决策项未获完整批准。
- 8项历史差异保持 OPEN。
- BLOCK-001～007 保持。
- 历史任务未自动关闭。
- L3～L7 仍为 NOT_RUN。
- ENG-002G-07 原 DEV-11B NOT_RUN 未覆盖。
- 无正式 HTTP 运行时接入。
- 无生产部署。

### H. 已知限制及待审核事项

真实列出未验证能力、实现限制、工程取舍、环境异常及需要负责人决定的问题。

最终状态：

`REVIEW_PENDING`

完成后停止实施，等待主控独立审核和负责人下一步批准。

现在开始执行 CP-000。
[限定审批索引](JSON-limited-approval-record.md)
