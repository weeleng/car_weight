# ENG-002G-07
# 平台 HTTP 基础契约组件正式开发

## 0. 项目负责人正式实施授权

以下为项目负责人实际批准原文：

作为项目负责人，我批准将 weeleng/car_weight 的 PR #32 以 Merge Commit 合并至 master-jdk17，仅用于 ENG-002G-06A 七项限定技术批准记录及实施交接归档。预期 Base 65a1c47d17b674f6655b095dd1b5cbbf76ccb182，Head ce63422a20ccd379bf83a7112bb641b5bee1a43f。执行前必须复核远端，异常暂停；合并后独立核查 Merge SHA、双父、Git Tree、18项文件范围、CI及台账。不得自动关闭 ENG-002G-06A、ENG-002G-06 或 ENG-002G-05A。

我另行正式批准启动 ENG-002G-07 首批基础组件开发，限现有 sanitation-modules/sanitation-common 模块的纯 DTO、版本表示、U64/整数克/带偏移时间编解码、Base64/SHA-256、原件与投影分层、非权威响应结构、基础格式校验及未装配适配器 SPI。允许只在该模块增加 test-scope JUnit 依赖，不增加运行依赖或修改根 POM、全局 Jackson、CommonResult。必须在 PR #32 归档及实际新基线核查后开工，JDK17 下实际执行 Maven 单元测试并保存报告。禁止正式 Controller、身份发行、认证授权、幂等、INGEST、T1/T2、Outbox/Inbox、RabbitMQ、回执、设备解析、迁移或生产部署。DEC-001/017 和其他待决策项继续 PENDING，BLOCK-001～007 保持，不自动关闭历史任务。请完成 PR #32 合并核查后生成可执行的 ENG-002G-07 Codex 开工指令。

## 1. 任务性质及目标

本任务是正式软件开发任务，不是候选技术验证任务。

目标是在现有 sanitation-common Maven 模块内建立平台 HTTP 基础契约组件，为后续 Gateway、终端接入、身份认证、可靠事务等模块提供可独立测试的基础能力。

本次允许新增正式 Java 源码及测试代码。

本次不开放任何真实业务 HTTP 接口，不建立数据库或消息链路，不实现未批准的业务语义。

不得再次开展大规模技术审批准备工作。

## 2. 仓库、基线及远端事实

仓库：

weeleng/car_weight

正式目标：

master-jdk17

预期正式 HEAD：

c95dfea5605a794c9f9d7bc61792d66a08749cb3

任务编号：

ENG-002G-07

建议任务分支：

engineering/eng-002g-07-http-foundation

任务目录：

docs/engineering/tasks/ENG-002G-07/

PR #32：

https://github.com/weeleng/car_weight/pull/32

实际 Merge SHA：

c95dfea5605a794c9f9d7bc61792d66a08749cb3

第一父提交：

65a1c47d17b674f6655b095dd1b5cbbf76ccb182

第二父提交：

ce63422a20ccd379bf83a7112bb641b5bee1a43f

实际 Merge Tree：

e0457aaf3448628905c7633a2eae4f520dc5782f

主控已通过 GitHub 实际核实：

- PR #32 CLOSED / MERGED。
- 双父提交顺序正确。
- Merge Tree 与原任务最终 Tree 一致。
- 正式目标 HEAD 为实际 Merge SHA。
- 2个任务提交加1个 Merge Commit。
- 18条变更路径全部位于 docs/engineering/。
- 七项限定技术批准已进入正式目标树。
- 正式生产代码未改变。
- 合并后 CI 查询时无 Actions run，记录为 NOT_RUN。

Codex 开工时必须重新查询远端及 CI。

如出现基线漂移、CI 失败、任务编号冲突或授权冲突，立即暂停。

不得自动 rebase 到未知基线，不得 force push，不得 reset 或清除未知工作区文件。

## 3. 权威来源及审批边界

从正式固定 SHA 读取：

- AGENTS.md 及适用规则。
- docs/engineering/PROJECT_STATUS.md。
- docs/engineering/TASK_REGISTER.md。
- docs/engineering/codex-workflow.md。
- docs/engineering/session-recovery.md。
- docs/architecture/README.md。
- C-01～06 正式约束及其实际来源。
- docs/architecture/reviews/open-decision-register.md。
- docs/architecture/reviews/production-gate-approval-matrix.md。
- ENG-002G-06A/HTTP-limited-approval-record.md。
- ENG-002G-06A/HTTP-approved-scope-matrix.md。
- ENG-002G-06A/ENG-002G-07-implementation-authorization-package.md。
- ENG-002G-06/CP-FINAL-owner-decision-package.md。
- ENG-002G-06/CP-03-contract-discrepancy-resolution.md。

七项限定技术批准：

HTTP-01、02、04、05、08、11、12。

本次实施授权只覆盖这些批准中的可独立实现部分。

HTTP-03、06、07、09、10 和 HTTP-08 权威状态部分仍待联合审批。

完整 DEC-001、DEC-017 及其他正式待决策项保持原状态。

候选 OpenAPI、Schema 和历史实验可以作为参考或测试向量来源，但不得直接转化为完整正式 API。

如果候选内容与正式批准冲突，以正式批准和已生效约束为准。

## 4. 代码变更白名单

### 4.1 正式源码

sanitation-modules/sanitation-common/src/main/java/cn/iocoder/yudao/module/sanitation/common/http/

### 4.2 测试源码

sanitation-modules/sanitation-common/src/test/java/cn/iocoder/yudao/module/sanitation/common/http/

### 4.3 测试资源

sanitation-modules/sanitation-common/src/test/resources/

仅允许本任务所需黄金向量、合成测试数据和必要测试配置。

### 4.4 Maven 配置

sanitation-modules/sanitation-common/pom.xml

仅允许新增实际 BOM 管理的 JUnit test-scope 依赖。

必须先核实父 POM、BOM、Surefire 及依赖管理方式。

禁止新增运行依赖。

禁止修改根 POM、父模块 POM、全局测试配置或其他模块依赖。

若现有 BOM 无法提供合适 JUnit 依赖，或者需要新增非 JUnit 测试依赖，暂停并报告。

### 4.5 工程治理

允许：

- docs/engineering/tasks/ENG-002G-07/
- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md
- 按既有规范保存本次负责人授权所必需的工程审批记录。

审批编号按实际仓库规则确定，不擅自占用编号。

除此之外的文件变更必须先报告并取得授权。

## 5. CP-000：正式开工与工具链验收

### 5.1 Git 开工核查

实际检查：

- git remote。
- git status。
- 当前分支。
- 暂存区。
- 远端正式 HEAD。
- 任务分支、目录、PR 及编号唯一性。
- PR #32 合并事实。
- 双父及 Tree。
- 18项文件变更范围。
- 最新 CI、Check Runs 和 Commit Status。

从实际正式基线创建任务分支。

不得在 master-jdk17 直接实施。

### 5.2 最小治理更新

保存本次负责人正式实施授权。

登记 ENG-002G-07 启动状态。

补记 PR #32 合并事实及最新正式基线。

同步 PROJECT_STATUS.md 和 TASK_REGISTER.md 中已经过实际核实的动态事实：

- 最近合并为 PR #32。
- ENG-002G-05 关闭记录已进入正式目标树。
- ENG-002G-05A、06、06A 仍 REVIEW_PENDING。
- ENG-002G-07 已获得本次限定实施授权。
- 历史 CI NOT_RUN 快照保留。
- 正式 DEC、BLOCK、证据等级不变。

不得修改历史验收矩阵中的原始状态。

不创建额外治理关闭任务。

### 5.3 实际工程调查

核实：

- 根 POM。
- sanitation-modules/pom.xml。
- sanitation-common/pom.xml。
- 实际 Maven Reactor。
- JDK release。
- Spring Boot 版本。
- Maven Surefire 版本。
- BOM 管理的 JUnit 依赖。
- 现有模块包名及代码规范。
- 已有全局 Jackson、CommonResult 及时间序列化配置。

不得因本任务修改全局框架配置。

### 5.4 工具链硬性要求

实际执行并记录：

- java -version
- javac -version
- mvn -version
- JAVA_HOME
- 实际 Java executable 路径
- 可用磁盘空间

必须确认 Maven 运行时使用 JDK17。

若当前仅有 JDK21：

允许在工作环境中以安全、可验证的方式准备 JDK17。

不得将 JDK21 + release 17 直接等同于 JDK17 实际运行测试。

若无法获得 JDK17、Maven 或必要依赖，报告 BLOCKED 并暂停，不得降低验收标准。

不得修改生产环境或将工具链安装文件提交到仓库。

### 5.5 基线测试

优先实际执行：

mvn -B -ntp -pl sanitation-modules/sanitation-common -am test -DskipTests=false -Dmaven.test.skip=false

如现有构建配置导致命令不能有效测试，分析实际原因。

不得通过修改根 POM 或跳过测试掩盖问题。

记录基线执行命令、退出码、实际模块和测试情况。

### 5.6 开工交付

建立：

- TASK.md
- CHECKPOINT.md
- PROGRESS.md
- DELIVERY.md
- EVIDENCE.md
- 必要恢复交接入口

建立精简组件实施矩阵，逐项映射 HTTP 批准来源。

明确内部 Java 表示与尚未批准的外部线格式之间的边界。

完成 CP-000 提交、推送及固定 SHA 回读。

## 6. CP-01：基础类型与版本组件

### 6.1 版本结构

实现独立的基础版本表示。

至少能够区分：

- HTTP API 主版本。
- 显式消息结构版本。
- 设备原始事件版本。

不得定义实际支持版本清单。

不得实现正式 URL 路由。

不得自动降级。

不得通过默认值将未知版本解释为已支持版本。

具体类名及内部表示按实际工程规范确定。

### 6.2 U64 十进制字符串

实现完整无符号64位数值表示及字符串编解码。

建议采用不可变 BigInteger 值类型或等效安全实现。

数值表示范围：

0 至 18446744073709551615。

必须保证精确转换，不经过 double 或 float。

禁止使用普通有符号 long 解析完整 U64 十进制范围。

必须区分：

- 基础数值表示合法性。
- 外部线格式规范化。
- 设备 Epoch/Seq 发行合法性。

本任务只实现基础数值表示和明确批准的字符串形式。

不实现身份发行范围、保留值、唯一性或幂等。

建议基础测试向量：

- 0
- 1
- 9007199254740991
- 9007199254740992
- 9007199254740993
- 9223372036854775807
- 9223372036854775808
- 18446744073709551615
- 18446744073709551616
- -1
- 小数
- 科学计数法
- 空字符串
- 非 ASCII 数字
- null

前导零、正号、空白等具体输入规范：

先核对正式约束和限定批准来源。

若没有正式批准其外部接收规则，可以采用明确记录的内部规范化工具行为，但不得宣称该行为是正式 HTTP 拒绝规则。

不得把尚待 DEC-017 批准的规则固化为不可替换的外部接口行为。

### 6.3 整数克重量

实现整数克的基础表示及精度保护。

遵循 C-03 正式约束。

禁止：

- 浮点数参与精确重量表示。
- 静默舍入。
- 静默溢出。
- 将未知重量默认设置为0。
- 提前确定未经批准的业务重量上下限。
- 双桶重量分配。
- 计量业务规则。

测试精确往返、溢出及小数输入。

具体内部数值类型依据正式约束选择并说明。

### 6.4 带偏移时间

使用 JDK java.time 提供的合适类型。

建议采用 OffsetDateTime 或等效明确带偏移表示。

测试：

- UTC。
- 非零正偏移。
- 非零负偏移。
- 缺少偏移。
- 非法日期。
- 不同时区偏移对应同一瞬时。
- 精度保持。

不得使用服务器默认时区补全缺失偏移。

不得把 LocalDateTime 毫秒序列化配置直接作为本契约的线格式。

遵守 C-02 UTC 时间语义。

不得擅自批准业务时间精度、字段必填规则或完整正式时间格式。

### 6.5 CP-01 验收

实际执行新增单元测试。

保存 JUnit XML、测试摘要、退出码和工具链信息。

完成 CP-01 提交、推送及固定 SHA 回读。

## 7. CP-02：原件字节、Base64 与 SHA-256

### 7.1 原始字节封装

实现不可变或具备防御性复制的原始字节封装。

必须保证：

- 构造时外部 byte[] 修改不影响内部原件。
- 返回字节时不能通过可变引用修改内部原件。
- 不进行字符集猜测。
- 不进行设备帧解析。
- 不由业务投影重新生成原件。

### 7.2 Base64 编解码

使用 JDK 标准库实现。

编码必须能够无损恢复原始字节。

对标准 Base64 与候选外部规范之间的区别进行记录。

规范化及异常输入行为须明确测试。

禁止硬编码8192 B 原件上限。

禁止擅自设定其他业务容量上限。

空字节数组的编解码测试仅证明基础编码能力，不代表业务事件允许空原件。

### 7.3 SHA-256

使用 JDK MessageDigest 或等效标准库实现。

摘要计算对象必须是解码后的原始字节。

禁止对 Base64 字符串计算摘要后冒充原件摘要。

至少验证：

- 标准黄金向量。
- 二进制原件。
- 原件单字节变化。
- 摘要不匹配。
- 重复调用一致性。
- 原件数组防御性复制。

标准黄金向量：

原件 ASCII abc

HEX：616263

Base64：YWJj

SHA-256：

ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad

摘要值的内部表示与正式 HTTP 字段大小写、字段名等线格式决定分离。

摘要正确不代表来源可信。

禁止实现签名、认证、权威提交证明或回执。

### 7.4 原件与投影分离

建立原件、解析投影及附录的基础结构边界。

允许使用合成测试投影。

修改投影不得改变原件字节及摘要。

转换追溯只表达引用和结构关系。

不实现数据库持久化、归档、冲突证据保存或权威保全。

### 7.5 CP-02 验收

执行真实 JDK17 Maven 单元测试。

保存独立黄金向量、测试报告和执行记录。

完成 CP-02 提交、推送及固定 SHA 回读。

## 8. CP-03：基础 DTO、响应分层及适配器 SPI

### 8.1 基础 DTO 片段

仅实现已批准结构所需的最小 DTO 片段。

允许表达：

- 独立版本信息。
- 基础数值及时间表示。
- 原件及摘要。
- 原件与投影引用关系。
- 请求关联标识与事件身份的结构分离。

禁止建立完整正式事件请求 DTO。

禁止确定尚未批准的完整字段字典。

禁止将候选 OpenAPI 全量生成 Java 类。

禁止通过 Bean Validation 注解提前固定业务必填、业务范围或未批准的长度。

未知值不得被虚构默认值替代。

### 8.2 非权威响应结构

允许建立传输层与事件结果层相互独立的结构。

允许预留逐事件结果承载能力。

禁止：

- 正式权威状态枚举。
- COMMITTED 等权威提交结果构造器。
- UNKNOWN 权威查询实现。
- 批量部分提交规则。
- 正式错误码及重试矩阵。
- 设备释放凭据。
- 模拟成功后向业务调用方返回权威结果。

响应基础结构不得直接暴露内部数据库状态。

### 8.3 基础格式校验

仅实现已批准基础表示的校验及明确的编解码错误。

不实现完整 HTTP 请求业务校验。

不实现身份、租户、项目、认证、历史授权或幂等校验。

内部错误类型不得被自动解释为正式 HTTP 状态码或业务错误码。

### 8.4 未装配适配器 SPI

定义最小平台协议适配器接口边界。

必须满足：

- 不依赖具体供应商设备字节布局。
- 不绑定 VWCP 正式版本。
- 不执行网络请求。
- 不访问数据库。
- 不发送消息。
- 不调用认证服务。
- 不实现真实设备解析。
- 不注册 Spring Bean。
- 不增加 ServiceLoader 自动发现或其他运行时自动装配。

测试实现仅存在于 src/test。

不得在正式源码提供返回伪造业务成功的默认实现。

### 8.5 JSON 集成边界

本模块不允许新增 Jackson 运行依赖或 Jackson 测试依赖。

优先使用 JDK 类型及明确的字符串边界表达。

必须调查现有框架 Jackson 配置可能造成的：

- U64 精度问题。
- Long 字符串或数字处理差异。
- LocalDateTime 时间戳处理。
- 带偏移时间往返。
- null 和默认值行为。

若现有授权和依赖范围无法完成真实 Jackson 序列化集成测试：

将相关验收项标记 NOT_RUN 或 BLOCKED，并说明原因。

不得自行增加 Jackson 依赖。

不得修改其他模块以完成测试。

不得将纯 Java 编解码测试冒充实际 Jackson 集成测试。

真实 JSON 线格式与运行时适配留待相应审批及授权。

### 8.6 CP-03 验收

执行基础组件组合测试。

验证所有生产类未被运行时自动装配。

检查依赖树及正式源码导入。

确认未出现禁止能力。

完成 CP-03 提交、推送及固定 SHA 回读。

## 9. CP-FINAL：正式工程验收

### 9.1 必须实际执行的 Maven 测试

在 JDK17 环境执行：

mvn -B -ntp -pl sanitation-modules/sanitation-common -am clean test -DskipTests=false -Dmaven.test.skip=false

根据实际 Maven 配置确认：

- 正式源码已编译。
- 测试源码已编译。
- Surefire 实际运行。
- 新增测试数量大于0。
- 新增测试失败数量为0。
- 新增测试错误数量为0。
- 本任务必须执行的测试没有被跳过。

不得只依据 BUILD SUCCESS 判定测试通过。

必须检查实际 Surefire 报告。

必要时执行同范围 package 构建，但不得将跳测构建作为测试证据。

### 9.2 验收矩阵

| 编号 | 验收内容 |
|---|---|
| DEV-01 | 正式 Maven 模块编译 |
| DEV-02 | JDK17 实际运行及测试 |
| DEV-03 | U64 完整数值表示范围及精确往返 |
| DEV-04 | U64 非法输入及规范化边界 |
| DEV-05 | 整数克精度与溢出保护 |
| DEV-06 | 时间偏移及瞬时语义 |
| DEV-07 | Base64 二进制无损往返 |
| DEV-08 | SHA-256 标准黄金向量 |
| DEV-09 | 原件变异及摘要异常 |
| DEV-10 | 原件防御性复制 |
| DEV-11A | 基础 DTO 与纯 Java 编解码 |
| DEV-11B | 实际 Jackson 集成及外部线格式，按授权限制记录 |
| DEV-12 | 三类版本独立表示 |
| DEV-13 | 基础格式校验 |
| DEV-14 | 适配器 SPI 及组合测试 |
| DEV-15 | 未批准运行时能力保护 |
| DEV-16 | 受影响模块及 Reactor 回归 |
| DEV-17 | 正式决策、历史证据及 BLOCK 保护 |
| DEV-18 | 远端交付及 Draft PR |

DEV-11A/B 为对原建议 DEV-11 的证据分层，不得用 A 的 PASS 替代 B 的实际结果。

各项分别记录 PASS、FAIL、BLOCKED、NOT_RUN 或仓库既有等效状态。

不得预先填写 PASS。

不得要求所有未授权集成项强行通过。

如果必须实施的基础组件验收失败或未运行，不得宣称正式开发交付通过。

### 9.3 分层验收状态

本任务主要覆盖：

- L1：限定契约静态检查。
- L2：基础组件实际编解码。

L3：真实 HTTP 接口未授权。

L4：身份及认证未授权。

L5：可靠事务未授权。

L6：真实终端及设备未授权。

L7：生产能力未授权。

不得因为本任务 L1/L2 的部分验收通过，自动认定完整契约 L1/L2 或其他层级全部通过。

### 9.4 范围及依赖核查

执行并保存：

- git diff --check。
- git diff --cached --check。
- 实际文件变更清单。
- POM 差异。
- Maven dependency:tree 或等效依赖检查。
- 正式源码禁止依赖检查。
- 测试源码及资源检查。
- 正式架构目录未修改检查。
- 正式决策及 BLOCK 状态保护检查。

禁止新增运行依赖。

禁止根 POM 或全局框架修改。

禁止修改现有设备、事件、Gateway、业务服务或其他模块代码。

### 9.5 证据归档

保存必要且可复核的证据：

- 实际工具链信息。
- 基线测试记录。
- 各检查点测试记录。
- 最终 Maven 命令及退出码。
- 实际测试报告 XML。
- 测试数量汇总。
- 黄金向量来源及结果。
- 依赖树。
- 代码变更范围。
- 正式状态保护。
- 新增证据 SHA-256 清单。
- 关键历史证据保护结果。

不得提交 target/、.class、JAR、Maven 本地缓存或工具链安装包。

不得提交含凭证、Token、环境秘密的日志。

历史大型实验不要求重新执行。

通过 Git Tree、路径范围和必要哈希检查保护历史证据。

## 10. 任务禁止范围

本任务不得实施：

- 正式事件提交 Controller。
- 正式状态查询。
- 正式批量处理。
- 正式 HTTP 路由。
- 完整 API 字段字典。
- 实际支持版本清单。
- 设备身份发行。
- 全局身份唯一性。
- 幂等数据库逻辑。
- Bearer/HMAC 认证。
- 租户、项目及历史授权。
- INGEST 持久化。
- T1/T2。
- Outbox/Inbox。
- RabbitMQ。
- 权威回执签发。
- 设备持久收讫。
- 离线数据回收。
- 原件释放。
- 设备协议解析。
- 数据库迁移。
- 生产配置。
- 生产部署。
- 正式协议冻结。
- BLOCK 解除。

不允许使用临时占位代码绕过上述限制。

## 11. 工程检查点与上下文连续性

本任务采用：

CP-000：正式开工与工具链。

CP-01：基础类型与版本。

CP-02：原件、Base64、SHA-256。

CP-03：DTO、响应结构、适配器 SPI。

CP-FINAL：正式工程验收与交付。

每个检查点：

- 完成实际工作。
- 执行对应测试。
- 保存必要证据。
- 更新任务进度。
- 提交并推送。
- 从固定 SHA 回读。
- 核对任务范围及正式状态。
- 报告下一检查点和实际阻断。

除出现停止条件外，按现有授权连续推进，不要求每个正常检查点重新取得负责人批准。

保持当前 Codex 会话。

如果观察到上下文连续性风险，按照既有 session-recovery.md 执行安全交接。

不得虚构剩余 Token 数量。

真实双会话恢复仍保持历史 NOT_RUN，不因本次普通会话连续性检查自动升级。

## 12. CP-FINAL 远端交付

完成全部已授权基础组件及实际测试后：

- 更新任务记录。
- 保存验收矩阵。
- 保存最终证据。
- 确认工作区干净。
- 推送任务分支。
- 核对实际远端 HEAD。
- 固定 SHA 回读。
- 创建 Draft PR。

PR 目标：

master-jdk17

PR 标题建议：

[ENG-002G-07] Implement platform HTTP foundation components

禁止自动合并。

禁止直接修改正式目标。

禁止自动关闭 ENG-002G-07。

禁止关闭 ENG-002G-05A、06、06A。

最终状态：

ENG-002G-07 REVIEW_PENDING。

如必要基础测试无法完成，则按实际阻断状态交付，不得伪造完成。

## 13. 最终报告格式

最终报告必须包含：

1. 实际正式基线及 PR #32 合并后 CI。
2. 本次负责人实施授权记录位置。
3. 实际 JDK、Maven、Surefire 版本。
4. 实际新增正式源码及测试类。
5. 组件职责和批准来源映射。
6. 实际 POM 变更。
7. CP-000～03、CP-FINAL 提交 SHA。
8. 实际测试方法、数量、失败、错误及跳过。
9. Maven 执行命令及退出码。
10. DEV 验收矩阵。
11. L1～L7 实际覆盖及未覆盖情况。
12. 实际依赖树及越权能力检查。
13. 尚未批准的接口和业务语义。
14. 正式 DEC、8项差异、BLOCK 保持情况。
15. 任务分支、最终 SHA、Draft PR。
16. 新增证据及 SHA-256 核查。
17. 当前上下文连续性及恢复入口。

完成后暂停，等待主控独立审核。

不得自行启动后续认证、幂等、事务或设备接口任务。

指令结束。