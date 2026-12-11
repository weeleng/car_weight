# ENG-002G-11 正式工程实施指令

## 1. 工程身份与授权

Repository：weeleng/car_weight

Target：master-jdk17

Task：ENG-002G-11

Task Name：可信接入编排与隔离集成验证组件

Approval：APR-GOV-013

Design：INGRESS-IMPLEMENTATION-V1

Branch：engineering/eng-002g-11-ingress-core

Approved Base：

fcafe5c318fad4b8142e2f815ea7514a06072b2a

Approved Base Tree：

270288cafe3349e2837fa46520c25217963c1ca0

项目负责人已经批准规划准备、ING-01～12 限定技术设计及正式工程实施。

本指令允许在明确白名单内创建独立任务分支、开发、测试、提交、推送及创建 Draft PR。

不授权合并、工程关闭、正式技术契约冻结或生产实施。

ChatGPT 工程主控负责独立审核；Codex 不得自行宣布工程验收通过或 CLOSED。

## 2. CP-000 强制开工检查

在创建分支或修改文件之前：

1. 实际查询 GitHub 正式目标 HEAD 和 Tree。
2. 确认与批准基线完全一致。
3. 核查候选任务分支及其他可能冲突的远端分支。
4. 核查 ENG-002G-11、APR-GOV-013、模块名及文件路径是否已被占用。
5. 检查其他相关分支和未合并 PR 是否存在审批编号或工程任务冲突。
6. 核查本地工作区状态，不得覆盖用户未提交修改。
7. 取得三份实际负责人批准正文。
8. 核查批准正文与本指令的授权范围一致。
9. 实际读取已有三个基础模块源码、POM、公开接口及测试。
10. 核查 Maven effective POM、编译目标、Surefire 和现有依赖边界。
11. 确认 JDK17、JDK21 和 Maven 实际可用。
12. 回读正式工程治理文件、技术决定、生产门槛及 GOV-REC-01 要求。

固定恢复及治理入口：

- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md
- docs/engineering/session-recovery.md
- docs/engineering/approvals/APR-GOV-012.md
- docs/engineering/governance/GOV-SYNC-001/RECORD.md
- docs/architecture/reviews/open-decision-register.md
- docs/architecture/reviews/production-gate-approval-matrix.md

上述文件应优先从批准固定 SHA 读取。若实际路径与指令存在差异，核实实际仓库结构，不得凭空创建替代历史文件。

发生基线漂移、批准正文缺失、编号冲突、授权不一致或无法满足前置条件时立即暂停。

不得用主控生成的批准建议稿代替负责人实际提交的批准正文。

## 3. 历史状态保护

ENG-002G-10：CLOSED。

ENG-002G-10A：CLOSED。

GOV-SYNC-001：COMPLETED / POST_MERGE_VERIFIED。

允许在本任务限定 PROJECT_STATUS.md 和 TASK_REGISTER.md 中补记上述完成事实及当前正式基线。

不得新增 GOV-SYNC-002 或递归治理关闭任务。

不得修改原 APR-GOV-012、GOV-SYNC-001 RECORD 或历史快照。

以下状态保持：

- 正式 DEC、ADR、ACR。
- AUTH-D。
- HTTP-06/07。
- FINAL-R01～08。
- BLOCK-001～007。
- 历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN、REPORTED。
- 历史批准来源限制。
- 原 GOV-AC-16、AUTH-B12、SYNC-AC-12 提交前 NOT_RUN 快照。
- 原95次测试与补充95次测试分别保留。
- 补充72项摘要、19份XML、历史Tree恢复及相关补充证据保持 Codex REPORTED。

不得将历史合并事实自动解释为历史任务关闭批准。

## 4. 模块实施边界

新增：

sanitation-modules/sanitation-ingress-core

Java package：

cn.iocoder.yudao.module.sanitation.ingress.core

Java 编译目标：17。

生产依赖仅使用既有：

- sanitation-common
- sanitation-http-codec
- sanitation-auth-core

测试使用现有工程管理的 JUnit Jupiter。

不新增 Spring、Servlet、Netty、MyBatis、Redis、RabbitMQ、数据库驱动、JWT、设备签名库或其他未经批准的直接依赖。

Jackson 仅通过既有 http-codec 间接使用，不直接调用 Jackson API 绕过现有编解码器。

父 sanitation-modules/pom.xml 仅允许增加新模块声明。

不得修改根 POM、全局 BOM 或既有三个基础模块。

## 5. 生产接口设计

以下为已批准的候选接口设计。实施前必须与实际既有 API 核对。

如果发现无法兼容的签名、生命周期或安全语义冲突，暂停并报告，不得修改既有模块规避。

### 5.1 IngressInput

public final class IngressInput implements AutoCloseable

候选构造参数：

- byte[] credentialBytes
- AuthorizationRequest requestedScope
- byte[] versionsJson
- byte[] sourceEventIdJson
- byte[] originalPayloadJson

所有字节数组防御性复制。

凭据副本由输入对象管理。

不得提供公开凭据字节访问方法。

close() 清理对象拥有的凭据副本，关闭后不得继续评估。

重复关闭应安全。

不得通过 toString()、异常或结果泄露凭据及原件。

调用者仍负责清理其原始输入数组。

不得声称 Java 堆中所有凭据副本均可可靠擦除。

必须明确输入对象及凭据的生命周期和并发使用限制。

### 5.2 IngressLimits

public record IngressLimits(
    int maxCredentialBytes,
    int maxJsonFragmentBytes,
    int maxOriginalBytes,
    long maxTotalInputBytes
)

全部限额必须显式配置。

拒绝非法限额配置。

总长度计算使用 long。

合成测试夹具可采用：

- credential：256 B
- JSON fragment：4096 B
- original：2048 B
- total input：16384 B

上述数值不属于正式生产协议限额。

编排器限额不代表网络层请求体限额或完整 DoS 防护。

### 5.3 IngressVersionPolicy

@FunctionalInterface

boolean supports(ProtocolVersions versions)

由可信装配方提供。

禁止自动降级、版本替换和静默接受未知版本。

### 5.4 SourceScopeVerifier

@FunctionalInterface

SourceScopeVerification verify(
    TrustedIngressContext context,
    SourceEventOriginal event,
    ProtocolVersions versions
)

SourceScopeVerification 枚举：

- MATCHED
- DENIED
- UNAVAILABLE

仅实现 SPI 与隔离测试夹具。

不提供默认放行实现。

不提供生产设备绑定、设备注册或设备签名验证实现。

MATCHED 不表示真实设备来源已认证。

必须验证来源绑定检查针对实际解码后的完整事件及授权上下文，而不是单独信任请求提供的 deviceUid。

### 5.5 IngressOrchestrator

候选构造依赖：

- TerminalAuthenticator authenticator
- TerminalJsonCodec codec
- IngressAuthorizer authorizer
- SourceScopeVerifier sourceVerifier
- IngressVersionPolicy versionPolicy
- IngressLimits limits
- Clock clock

候选入口：

IngressResult evaluate(
    IngressInput input,
    Optional<SourceEventOriginal> reference
)

reference 仅为可信隔离装配方提供的比较参考，不是数据库查询结果。

不得将 Optional.empty() 解释为生产数据库不存在该事件。

不得允许外部请求控制比较参考。

### 5.6 结果模型

IngressResult 为 Java17 sealed interface。

仅允许：

- IsolatedEvaluation
- IngressRejected
- IngressUnavailable

IsolatedRelation 枚举：

- NO_REFERENCE
- SAME_ORIGINAL
- DIFFERENT_EVENT_ID

同身份异原件映射为拒绝结果 IDENTITY_CONFLICT。

结果对象不得暴露可被外部复用的 TrustedIngressContext。

结果实现类构造方法限制为包内访问。

不得将包级访问限制宣称为生产安全边界。

### 5.7 内部错误分类

IngressRejectionReason 包含：

- INVALID_INPUT
- INPUT_LIMIT_EXCEEDED
- INPUT_CLOSED
- AUTHENTICATION_REJECTED
- AUTHENTICATION_UNAVAILABLE
- INVALID_FOUNDATION_JSON
- UNSUPPORTED_VERSION
- VERSION_POLICY_UNAVAILABLE
- AUTHORIZATION_DENIED
- AUTHORIZATION_UNAVAILABLE
- SOURCE_SCOPE_DENIED
- SOURCE_SCOPE_UNAVAILABLE
- IDENTITY_CONFLICT
- CONTEXT_EXPIRED_OR_MISMATCHED
- INTERNAL_UNAVAILABLE

错误分类仅为内部隔离结果。

不定义正式 HTTP 状态码、业务错误码或生产重试策略。

既有 JsonCodecException 统一映射至 INVALID_FOUNDATION_JSON，不得通过解析异常文本强行细分。

## 6. 编排处理顺序

严格遵循：

1. 输入空值、关闭状态、字节长度及总量检查。
2. 终端认证。
3. 版本 JSON 解码与显式版本策略检查。
4. 事件身份及原件 JSON 解码、摘要及解码后限额检查。
5. 精确作用域授权。
6. 来源与授权范围绑定。
7. 事件原件关系比较。
8. 输出前重新读取 Clock 并执行可信上下文有效期及精确范围复核。
9. 输出非权威隔离结果。

任何失败路径立即短路。

认证失败后不得继续 JSON 解码或授权。

版本不支持后不得继续事件原件处理。

授权失败后不得继续来源绑定或事件比较。

来源绑定失败后不得继续事件比较。

供应商返回 null、异常、未知或不可用不得默认放行。

只在明确组件调用边界处理预期异常及 RuntimeException。

不得捕获 Throwable 后继续执行。

不得输出供应商异常中的敏感内容。

输出前 permits 复核不代表生产实时撤销验证。

不得将其宣称为完整生产 TOCTOU 防护。

## 7. 原件关系及非权威语义

复用 SourceEventComparator.compare。

不新增第二套事件身份或摘要算法。

映射关系：

- 无参考：NO_REFERENCE。
- 相同身份、相同字节：SAME_ORIGINAL。
- 相同身份、不同字节：IDENTITY_CONFLICT。
- 不同事件身份：DIFFERENT_EVENT_ID。

不得覆盖原件。

不得实现持久化幂等 Repository。

Android/PDA 合成双端样本必须保持相同事件身份和原件，但分别执行终端认证及授权。

禁止仅因一个终端此前成功而跳过另一终端认证授权。

禁止输出：

- COMMITTED
- DUPLICATE_COMMITTED
- L2_ACK_SUCCESS
- RELEASE_ALLOWED
- DEVICE_AUTHENTICATED

不得生成任何权威 ACK、设备释放凭证、真实持久化提交或生产认证结果。

## 8. 精确文件白名单

白名单上限64个路径。

不得使用整个目录作为可任意扩展的白名单。

### 8.1 Maven 配置：2个

sanitation-modules/pom.xml

sanitation-modules/sanitation-ingress-core/pom.xml

### 8.2 生产源码：12个

固定前缀：

sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/

允许文件：

- IngressInput.java
- IngressLimits.java
- IngressVersionPolicy.java
- SourceScopeVerifier.java
- SourceScopeVerification.java
- IngressResult.java
- IsolatedEvaluation.java
- IsolatedRelation.java
- IngressRejected.java
- IngressUnavailable.java
- IngressRejectionReason.java
- IngressOrchestrator.java

### 8.3 测试源码：12个

固定前缀：

sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/

允许文件：

- IngressInputTest.java
- IngressLimitsTest.java
- IngressAuthenticationTest.java
- IngressAuthorizationTest.java
- IngressSourceScopeTest.java
- IngressOriginalIntegrityTest.java
- IngressEventRelationTest.java
- IngressFailureClosedTest.java
- IngressCrossTerminalTest.java
- IngressBoundaryIsolationTest.java
- IngressVersionPolicyTest.java
- IngressTestFixtures.java

IngressTestFixtures.java 为辅助类，不计独立测试类。

### 8.4 治理文件：17个

- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md
- docs/engineering/approvals/APR-GOV-013.md

固定前缀：

docs/engineering/tasks/ENG-002G-11/

允许文件：

- TASK.md
- PROGRESS.md
- CHECKPOINT.md
- EVIDENCE.md
- DELIVERY.md
- technical-design.md
- acceptance-matrix.md
- dependency-boundary.md
- authorization-planning-owner.md
- authorization-design-owner.md
- authorization-implementation-owner.md
- authorization-implementation.md
- chatgpt-recovery-handoff.md
- SHA256SUMS

### 8.5 证据文件：21个

固定前缀：

docs/engineering/tasks/ENG-002G-11/evidence/

允许文件：

- baseline-verification.json
- authorization-provenance.md
- toolchain-jdk17.txt
- toolchain-jdk21.txt
- jdk17-ingress-test.log
- jdk21-ingress-test.log
- jdk17-regression.log
- jdk21-reactor-package.log
- jdk17-ingress-junit.xml
- jdk21-ingress-junit.xml
- jdk17-regression-junit.xml
- test-case-inventory.tsv
- raw-junit-manifest.tsv
- dependency-tree.txt
- effective-pom.xml
- jar-inventory.txt
- classfile-versions.txt
- jdeps.txt
- history-protection.txt
- whitelist-verification.txt
- recovery-verification.txt

总计：

2 + 12 + 12 + 17 + 21 = 64。

预计新增最多61个、修改最多3个。

不要求为凑数量创建空文件。

禁止提交 target/、临时构建文件、凭据、密钥、环境变量转储或白名单外路径。

### 8.6 禁止修改

除上述64个精确路径外，其他所有路径禁止修改。

确需增加文件或修改已有基础模块时立即暂停并申请负责人授权。

## 9. 最小测试场景

至少覆盖以下60项不同验证场景。

场景数量不等于 JUnit 执行次数。

### A. 输入及凭据所有权：6项

A01 凭据输入数组防御性复制。

A02 JSON 输入数组防御性复制。

A03 关闭后拒绝评估。

A04 重复关闭安全。

A05 对象字符串表示不泄露凭据或原件。

A06 外部输入数组修改不影响已拥有的输入副本。

### B. 输入资源限额：6项

B01 凭据边界值。

B02 凭据超限。

B03 JSON 片段边界值及超限。

B04 解码后原件超限。

B05 总输入限额及 long 长度计算。

B06 非法限额配置拒绝。

### C. 终端认证：6项

C01 合法隔离凭据。

C02 非法凭据。

C03 空凭据。

C04 认证供应商异常。

C05 空或无效认证结果。

C06 认证过期及失败短路。

### D. 版本策略：4项

D01 显式支持版本。

D02 不支持版本。

D03 版本策略异常。

D04 不允许自动降级或替换版本。

### E. 原件及 JSON：8项

E01 合法基础 JSON。

E02 非法 UTF-8。

E03 重复字段。

E04 非法 Base64。

E05 原件摘要错误。

E06 非法事件身份字段。

E07 原件字节保真。

E08 非法 JSON 或不支持的基础结构拒绝。

### F. 精确授权：8项

F01 合法精确作用域。

F02 租户不匹配。

F03 终端不匹配。

F04 资源不匹配。

F05 动作不匹配。

F06 授权供应商异常。

F07 空或不一致授权结果。

F08 授权过期及输出前有效期复核。

### G. 来源绑定：6项

G01 合法隔离来源绑定。

G02 未授权设备来源。

G03 来源供应商异常。

G04 空来源结果。

G05 UNAVAILABLE 不得放行。

G06 来源验证针对实际完整原件及授权上下文。

### H. 事件关系：4项

H01 无参考原件。

H02 相同身份、相同原件。

H03 相同身份、不同原件。

H04 不同事件身份。

### I. 跨终端：4项

I01 Android/PDA 合成样本身份及原件一致。

I02 双端分别认证及授权。

I03 跨租户转发拒绝。

I04 一个终端成功不能使另一未授权终端放行。

### J. 失败关闭及模块隔离：8项

J01 输入失败不调用后续组件。

J02 认证失败不调用后续组件。

J03 解码失败不调用授权及来源绑定。

J04 授权失败不调用来源绑定及比较。

J05 来源绑定失败不继续比较。

J06 结果不暴露可复用可信上下文或敏感内容。

J07 不产生持久化、权威 ACK 或 Release 副作用。

J08 无生产装配、无禁止依赖、无既有模块修改。

不得使用反射破坏 SourceEventOriginal 不变量制造伪造 SHA-256 碰撞。

摘要错误构造拒绝、合法同身份异原件测试及比较器实际字节比较源码核查分别记录。

不宣称已验证真实 SHA-256 碰撞。

测试应使用固定 Clock、合成凭据和确定性向量。

无法按实际 API 完成某项场景时不得虚构 PASS，应记录阻断并暂停。

## 10. 工程验收矩阵

建立 ING-AC-01～24：

01 基线、授权、任务编号核查。

02 模块依赖及无循环依赖。

03 输入字节防御性复制。

04 输入资源限额。

05 凭据生命周期及脱敏。

06 合法隔离凭据。

07 无效、空凭据拒绝。

08 认证供应商异常。

09 认证过期拒绝。

10 跨租户、终端不匹配拒绝。

11 错误资源及动作拒绝。

12 授权过期及输出前复核。

13 来源绑定不匹配拒绝。

14 来源验证异常或未知失败关闭。

15 非法 JSON、Base64、摘要拒绝。

16 不支持版本及降级拒绝。

17 原件字节保真。

18 同身份同原件比较。

19 同身份异原件冲突隔离。

20 Android/PDA 合成双端样本。

21 非权威结果边界。

22 JDK17/21 实际测试及既有回归。

23 依赖、构件、白名单及历史证据保护。

24 提交后远端回读及 Draft PR。

每项必须关联实际测试方法、日志、证据或静态核查依据。

不得仅根据设计文档声明 PASS。

ING-AC-24 在提交前保留 NOT_RUN，提交后实际核查作为独立追加事实记录。

不得改写已提交历史快照或伪造自引用 SHA。

## 11. 工具链及测试执行

分别执行：

RUN-01：JDK17 新模块实际测试。

RUN-02：JDK21 新模块实际测试。

RUN-03：JDK17 既有三个基础模块回归。

RUN-04：JDK21 正式 Reactor 跳测打包。

RUN-05：构件、依赖、字节码检查。

候选新模块命令：

mvn -B -ntp -pl sanitation-modules/sanitation-ingress-core -am -Dmaven.test.skip=false -DskipTests=false test

必须根据实际 effective POM 和 Surefire 配置确认测试确实执行。

若 -am 同时执行依赖模块测试，应按模块分别统计。

不得将依赖模块测试重复累计为新模块测试。

已有三个基础模块的历史83次测试仅为参考基准，实际数量必须按本次 XML 核实。

正式 Reactor 打包命令：

mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true

记录实际 JDK、Maven、命令、退出码及日志。

Reactor 跳测打包成功不得登记为软件测试通过。

核查新模块生产 classfile major version 61。

执行 dependency tree、effective POM、JAR inventory、jdeps 及禁止依赖检查。

不得修改既有构建配置来掩盖测试或依赖问题。

## 12. 验收层级限制

L1：限定静态契约及依赖验证。

L2：既有编解码回归及组合验证。

L3：真实 HTTP 接口，NOT_RUN。

L4：仅隔离认证授权组件组合验证，不得标记完整 L4 PASS。

L5：可靠事务，NOT_RUN。

L6：真实终端及设备，NOT_RUN。

L7：生产能力，NOT_RUN。

不批准正式 HTTP Controller、生产认证供应商、真实设备身份认定、数据库事务、Outbox、Inbox、权威 ACK 或设备释放。

## 13. 原始证据与归档

分别归档三份负责人实际批准正文。

归档文件：

authorization-planning-owner.md

authorization-design-owner.md

authorization-implementation-owner.md

在 authorization-provenance.md 中记录：

- 实际提供者及转交路径。
- 原始消息来源。
- 实际执行的文本规范化方式。
- 归档时间。
- 原始会话 ID。
- 原始消息 ID。
- 原始精确批准时间。
- 归档文件 SHA-256。
- 原始消息字节级一致性核查状态。

无法核实的元数据填写 UNKNOWN。

未经原始字节核查不得声明字节级一致。

不得将摘要或重构文本冒充原文。

若负责人通过 ChatGPT 聊天实际消息复制转交，记录实际来源为负责人提供的 ChatGPT 用户消息转交文本。

原始 Surefire XML、完整 Maven 日志、实际构件及其他证据在独立工作目录保留。

白名单中的三个汇总 XML 必须标记为派生汇总文件，不得冒充 Maven 原始输出。

raw-junit-manifest.tsv 必须记录原始文件名、模块、运行组、实际测试树及 SHA-256。

必须提供原始证据目录、可访问交付方式及摘要。

如果无法将原始证据交付给主控，明确登记证据限制。

Codex 实际执行结果与 ChatGPT 独立验证结果分开登记。

## 14. 六个检查点

### CP-000

完成全部开工核查。

在满足授权条件后创建指定分支。

建立 TASK、授权归档、台账、检查点及实施计划。

提交并推送。

实际回读远端检查点。

### CP-01

完成独立模块、输入模型、凭据生命周期、限额及版本策略。

执行对应测试。

提交、推送、实际回读。

### CP-02

完成认证授权、来源绑定 SPI 及隔离测试夹具。

验证拒绝、异常、有效期及失败短路。

提交、推送、实际回读。

### CP-03

完成原件解码、事件比较、双端合成样本、结果模型及完整编排。

执行对应测试。

提交、推送、实际回读。

### CP-04

执行完整 JDK17/21 测试、既有模块回归、正式 Reactor 打包、依赖及构件检查。

生成实际证据及摘要。

提交、推送、实际回读。

### CP-FINAL

完成验收矩阵、证据摘要、精确白名单检查、历史保护及恢复交接。

实际核查所有提交和最终 Git Tree。

提交、推送并实际回读远端。

创建 Draft PR，目标 master-jdk17。

任务状态登记 REVIEW_PENDING。

不得标记 CLOSED。

每个检查点记录实际 SHA、Tree、证据、验收状态及未完成事项。

不得提前填写未来 SHA 或未来验证结果。

## 15. Git 操作约束

只允许在：

engineering/eng-002g-11-ingress-core

实施本任务。

不得直接修改 master-jdk17。

不得 force push、自动合并、绕过检查、删除历史分支或修改其他任务分支。

每次提交前检查暂存区及相对批准基线的变更路径。

检查历史保护文件 Blob。

正式目标发生漂移立即暂停。

不得自动 rebase 或合并新的正式目标以改变批准基线。

CP-FINAL 后创建 Draft PR。

如果 Draft PR 创建失败，记录实际错误并提供固定比较入口，不得虚构 PR 编号。

## 16. 最终交付报告

完成后向项目负责人和 ChatGPT 工程主控提交：

1. Repository、Target、Branch。
2. 批准 Base SHA、Tree。
3. 六个实际检查点 SHA。
4. 最终远端 Head SHA、Tree。
5. Draft PR 编号、链接、实际状态。
6. 实际提交数及变更路径数。
7. 白名单内新增、修改及白名单外数量。
8. 24项验收结果。
9. 60项场景覆盖与实际 JUnit 执行次数。
10. JDK17/21 新模块及回归结果分列。
11. Reactor 跳测打包结果。
12. 实际工具链及 classfile major version。
13. 原始 XML、日志、构件、摘要及交付目录。
14. 证据限制及未执行事项。
15. 历史证据和正式决策保护结果。
16. 实际 GitHub 回读结果。
17. 固定 SHA 的 chatgpt-recovery-handoff.md 链接。
18. 下一步明确为 ChatGPT 主控独立审核。

不得把 Codex 自检表述为 ChatGPT 独立审核。

## 17. 强制停止条件

发生以下任一情况立即暂停：

- 基线漂移。
- 批准原文缺失或授权冲突。
- 编号、分支或路径冲突。
- 白名单越界。
- 现有 API 无法满足已批准设计。
- 依赖边界破坏。
- 测试失败无法在限定范围解决。
- 证据缺失或不一致。
- 认证授权绕过。
- 权威业务语义泄漏。
- 历史证据被修改。
- 需要新增未经批准的技术决定。

完成 CP-FINAL、实际远端回读及 Draft PR 后必须停止。

等待 ChatGPT 工程主控独立审核。

禁止自动合并或进入下一工程任务。

持续执行 GOV-REC-01 和非递归治理机制。
