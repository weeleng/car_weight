# ENG-002G-10 终端认证与可信接入上下文基础组件

## 0. 新会话恢复与执行入口

你是垃圾车载称重系统项目的 Codex 工程实施代理。ChatGPT 担任工程主控，项目负责人负责技术审批、工程验收、PR 合并批准及正式关闭批准。

本指令为 ENG-002G-10 限定工程实施指令，同时作为 Codex 新会话恢复入口。

- 仓库：weeleng/car_weight
- 正式目标分支：master-jdk17
- 预期 Base SHA：88b7a0bd07338531b029be3aad65d414d7c799cc
- 预期 Base Git Tree：a321fa92705b5aa72c56298a1de89699be802888
- 任务编号：ENG-002G-10
- 任务分支：engineering/eng-002g-10-auth-core
- 任务目录：docs/engineering/tasks/ENG-002G-10/
- 新增模块：sanitation-modules/sanitation-auth-core/
- 交付方式：Draft PR
- 自动合并：禁止
- 生产实施：禁止

若为首次执行，按 CP-000 初始化。

若为恢复执行，先查询实际远端目标分支及任务分支，核对 TASK.md、PROGRESS.md、CHECKPOINT.md、EVIDENCE.md、DELIVERY.md、chatgpt-recovery-handoff.md 及原始批准。

从最近有效检查点的首个未完成且已授权步骤继续。禁止重新创建已有任务分支、重复实施已经完成的工作或覆盖已有证据。

若任务已经进入 REVIEW_PENDING，仅报告恢复结果，不继续修改软件。

必须持续执行 GOV-REC-01。所有重要交接材料、检查点报告及最终交付报告开头必须附最新新会话恢复提示词。

## 1. 负责人批准原文

以下为项目负责人实际提交的批准原文，必须逐字保存，不得重构、补写或扩大解释：

> 作为项目负责人，我批准 ENG-002G-10 AUTH-REVIEW-FINAL 中以下限定技术审批项：AUTH-APR-01、AUTH-APR-02、AUTH-APR-03、AUTH-APR-04、AUTH-APR-05、AUTH-APR-06、AUTH-APR-07、AUTH-APR-08。批准按完整限定范围进入 Codex 工程实施指令准备。接受 AUTH-FIX-01～04 对应已批准范围内的修正。严格执行本审批包的路径白名单、检查点、证据要求及全部禁止事项。正式 DEC、ADR、ACR、AUTH-D、HTTP-06/07、FINAL-R01～08、BLOCK-001～007 和历史证据状态保持不变。不得自动合并或生产实施。

将上述原文与本完整实施指令分别归档：

- authorization-owner.md：负责人原始批准。
- authorization-implementation.md：完整工程实施指令。

不得将 ChatGPT 编制的实施细节标记为负责人逐字批准原文。

本指令由负责人转交 Codex 执行后，按已批准限定范围实施。若存在授权来源冲突，停止受影响工作。

## 2. 强制读取的工程依据

实施前实际读取：

1. 根目录 AGENTS.md 及受影响目录中的适用 AGENTS.md。
2. docs/architecture/README.md。
3. docs/architecture/standards/technology-baseline.md。
4. docs/engineering/PROJECT_STATUS.md。
5. docs/engineering/TASK_REGISTER.md。
6. docs/engineering/codex-workflow.md。
7. docs/engineering/session-recovery.md。
8. docs/engineering/validation-matrix.md。
9. docs/engineering/tasks/README.md。
10. docs/engineering/templates/ 下适用模板。
11. ENG-002G-05、08、09、09A 相关任务授权、技术契约及证据。
12. 正式开放决策索引、生产门槛矩阵、HTTP-06/07、AUTH-D01～12、FINAL-R01～08 的实际来源。
13. sanitation-modules/pom.xml、sanitation-common/pom.xml、sanitation-http-codec/pom.xml。
14. 根 POM 和相关依赖管理配置，仅用于读取及核查。

记录实际读取路径、固定 SHA、必要 Blob SHA、相关约束及缺失材料。

不能仅依据任务名称、历史摘要或 ChatGPT 记忆宣称已经核实正式契约。

## 3. 已批准限定技术范围

### AUTH-APR-01：独立基础模块

新增 sanitation-auth-core Maven JAR。

只允许在 sanitation-modules/pom.xml 增加聚合模块声明。

不改变现有九个业务逻辑模块的职责。

不新增应用进程、服务监听端口或部署单元。

### AUTH-APR-02：工具链及依赖

使用 OpenJDK21 和 Maven 3.9.12 作为正式工程构建工具链。

Java 编译目标为 Java17。

必须实际使用 JDK17 执行隔离测试。

生产代码仅使用 Java SE。

JUnit 仅作为测试依赖，版本沿用仓库适用依赖管理。

不得引入 Spring、Jackson、JWT 库、System、IoT、sanitation-common、sanitation-http-codec 或其他生产第三方依赖。

核查 effective POM、编译及运行依赖、测试依赖和实际构件内容。

### AUTH-APR-03：身份及凭据模型

实现身份值对象、未认证凭据输入、非秘密凭据引用、必要防御性复制及敏感信息保护。

上传终端身份、用户身份、来源设备身份必须保持语义隔离。

不得使用上传终端身份替代事件来源身份。

不得将请求提供的 tenantId、projectId、vehicleId 或其他标识直接认定为可信绑定。

### AUTH-APR-04：机制无关认证

实现 CredentialVerifier、CredentialVerification、TerminalAuthenticator 及认证结果模型。

认证结果区分成功、拒绝、不可用。

不提供任何真实凭据签发、验证、刷新、轮换或撤销机制。

不实现正式 Bearer、JWT、HMAC 或其他具体认证协议。

### AUTH-APR-05：两级可信结果

实现 AuthenticatedTerminal 与 TrustedIngressContext。

可信对象使用受限构造、不可变状态及显式传递。

不得通过外部 JSON 反序列化、公开构造函数、公开便利工厂或默认成功验证器直接产生可信对象。

不得将 ThreadLocal、Spring SecurityContext、LoginUser 或跨租户访问标志作为本组件的信任来源。

### AUTH-APR-06：资源及操作授权

实现机制无关授权 SPI、授权请求、授权协调器及授权结果。

授权必须绑定具体终端、租户、资源及操作。

不实现正式业务授权策略、真实绑定查询、历史补传授权或跨租户授权。

授权成功不代表来源事件真实性已验证，也不代表数据已持久接受。

### AUTH-APR-07：验证及证据

建立64项基础测试场景、8项补充负向检查、12项工程验收。

测试数量、断言数量、场景数量和工程检查数量分别统计。

不得将候选测试场景数直接登记为实际 JUnit 执行次数。

### AUTH-APR-08：治理及交付

执行本指令的路径白名单、检查点、历史治理补记、证据持久化及 Draft PR 交付。

禁止自动合并。

## 4. 最终设计修正

### AUTH-FIX-01：包级构造边界

认证协调器、授权协调器、可信结果及需要访问受限构造函数的结果包装类型，放在同一个受控 Java 包。

建议核心包：

cn.iocoder.yudao.module.sanitation.auth.core

允许身份及凭据类型使用 identity、credential 子包。

Java 子包与父包不存在 package-private 访问特权。

不得为解决跨包访问问题而开放可信对象构造函数。

### AUTH-FIX-02：协调器装配信任

验证器 SPI 属于受信任适配器边界。

协调器装配属于受信任组合根职责。

不得提供生产默认成功验证器、测试后门或公共便利成功工厂。

模拟验证器仅存在于 src/test。

必须明确记录：Java 非公开构造函数不能防御恶意同 JVM 代码、反射攻击或错误装配的受信任验证器。

本阶段不实施生产组合根。

### AUTH-FIX-03：验证结果与可信对象隔离

CredentialVerification 不等于 AuthenticatedTerminal。

AuthorizationVerification 不等于 TrustedIngressContext。

协调器必须核查验证器结果的状态、必要字段、时间有效性、身份及作用域一致性。

不完整、冲突、过期或异常结果不得形成可信对象。

不得将模拟验证器返回成功宣称为真实终端认证成功。

### AUTH-FIX-04：有效期及授权复用

认证截止时间和授权截止时间必须存在。

使用注入的 java.time.Clock 和 Instant 进行时间判断。

当前时间等于截止时间时即视为失效。

授权有效期不得超过认证有效期。

必须考虑验证器执行期间的时间变化，在形成可信结果之前重新检查适用时间边界。

授权上下文不得扩大原授权的终端、租户、资源或操作范围。

过期上下文不得继续作为有效授权结果。

不得由此确定正式 Token TTL、时钟容差、缓存有效期、撤销传播时限或事务内复核策略。

## 5. 候选核心类型及接口

保留以下24个候选类型的职责。允许使用嵌套类型或合理的内部辅助类型，不以类文件数量作为验收标准。

身份值对象：

1. TerminalId
2. TenantRef
3. ResourceRef
4. ActionRef
5. CredentialRef
6. AuthorizationVersion

凭据：

7. UntrustedCredential

认证组件：

8. CredentialVerifier
9. CredentialVerification
10. TerminalAuthenticator

认证结果：

11. AuthenticationResult
12. AuthenticationSuccess
13. AuthenticationRejected
14. AuthenticationUnavailable

授权组件：

15. AuthorizationRequest
16. IngressAuthorizationVerifier
17. AuthorizationVerification
18. IngressAuthorizer

授权结果：

19. AuthorizationResult
20. AuthorizationGranted
21. AuthorizationDenied
22. AuthorizationUnavailable

可信对象：

23. AuthenticatedTerminal
24. TrustedIngressContext

候选接口轮廓：

```java
public interface CredentialVerifier {
    CredentialVerification verify(
            UntrustedCredential credential);
}

public final class TerminalAuthenticator {
    public AuthenticationResult authenticate(
            UntrustedCredential credential);
}

public interface IngressAuthorizationVerifier {
    AuthorizationVerification verify(
            AuthenticatedTerminal terminal,
            AuthorizationRequest request);
}

public final class IngressAuthorizer {
    public AuthorizationResult authorize(
            AuthenticatedTerminal terminal,
            AuthorizationRequest request);
}
```

在 CP-01 中完成实际构造函数、字段类型、可见性、返回类型、错误分类、时间检查和包结构设计。

以上接口是限定基础契约，不是正式网络协议。

不得擅自确定生产身份编码、数据库主键格式、Token 格式、授权版本编码或正式 HTTP 错误码。

如确需为隔离测试使用临时标识格式，明确标记为候选内部表示，不形成外部契约。

## 6. 必须满足的基础安全不变量

### 6.1 身份

- 不允许必要身份字段缺失。
- 不允许通过隐式默认值获得可信身份。
- 不允许将不同身份类型自动互换。
- 不允许从未经验证的请求字段直接建立可信租户或资源绑定。
- 不允许授权验证器返回与认证主体不一致的成功结果。

### 6.2 凭据

- 凭据不得进入可信上下文。
- 不得在 toString、异常消息、日志、测试报告及证据中泄露原始凭据。
- 可变凭据输入及输出必须进行必要防御性复制。
- 明确凭据所有权、使用生命周期及清理责任。
- 不得宣称 Java 堆内存能够保证所有秘密副本被彻底清除。
- 不得使用真实生产凭据作为测试夹具。

### 6.3 认证

- 拒绝结果不得生成 AuthenticatedTerminal。
- 不可用结果不得生成 AuthenticatedTerminal。
- null、无效、冲突或异常验证结果不得被视为成功。
- 不得存在失败后回退到默认成功的路径。
- 不得将普通用户 Token、刷新 Token 或 IoT 设备 Token 自动视为本组件认可的终端凭据。

### 6.4 授权

- 未认证、已过期或作用域不一致的主体不得形成可信接入上下文。
- 授权验证器拒绝、不可用或异常时失败关闭。
- 授权结果必须绑定具体主体、租户、资源及操作。
- 授权结果有效期不得超过认证结果有效期。
- 不允许从一次授权自动扩张至其他资源或操作。

### 6.5 可信上下文

- 使用不可变值对象及显式参数传递。
- 不依赖隐式线程上下文。
- 不包含原始凭据。
- 不包含权威持久接收状态或权威回执。
- 不代表事件来源真实性已经验证。
- 不代表数据库事务已提交。
- 不代表 Outbox 已写入。
- 不代表设备可以释放本地原件。

## 7. 文件变更白名单

### 7.1 软件路径

仅允许：

```text
sanitation-modules/pom.xml
sanitation-modules/sanitation-auth-core/**
```

sanitation-modules/pom.xml 仅允许增加对应聚合模块声明。

新增模块允许：

- pom.xml
- src/main/java/
- src/test/java/
- 必要合成测试夹具
- 与本模块直接相关的说明及验证辅助文件

不允许提交 target/、缓存、真实凭据、未脱敏日志或临时二进制构件。

### 7.2 任务文档路径

```text
docs/engineering/tasks/ENG-002G-10/**
```

至少建立：

```text
TASK.md
PROGRESS.md
CHECKPOINT.md
EVIDENCE.md
DELIVERY.md
chatgpt-recovery-handoff.md
authorization-owner.md
authorization-implementation.md
technical-design.md
acceptance-matrix.md
risk-register.md
SHA256SUMS
```

必要证据和复现脚本可以存放于任务目录下。

### 7.3 限定共享治理路径

```text
docs/engineering/PROJECT_STATUS.md
docs/engineering/TASK_REGISTER.md
docs/engineering/approvals/APR-GOV-010.md
docs/engineering/tasks/ENG-002G-09A/closure-review.md
docs/engineering/tasks/ENG-002G-09A/post-merge-verification.md
docs/engineering/tasks/ENG-002G-08A/authorization-source-correction.md
```

APR-GOV-010 为候选编号。

CP-000 必须核实实际编号、路径、原始批准及未合并分支中的潜在冲突。

不允许自动改用其他审批编号或扩大治理文件范围。

### 7.4 禁止修改

除白名单外，禁止修改所有其他路径，特别是：

```text
pom.xml
AGENTS.md
.github/workflows/**
docs/architecture/**
yudao-framework/**
yudao-module-system/**
yudao-module-iot/**
yudao-server/**
sanitation-modules/sanitation-common/**
sanitation-modules/sanitation-http-codec/**
```

既有其他业务模块同样禁止修改。

允许只读核查和回归验证。

不得为使测试通过而修改既有模块、CI 配置、根 POM 或正式架构文件。

## 8. CP-000：授权归档与工程初始化

### 8.1 环境核查

记录：

```bash
git remote -v
git status --short --branch
git rev-parse HEAD
git --version
java -version
mvn -version
```

输出及归档前对可能包含凭据的远端 URL 等内容进行脱敏。

保留用户已有改动。禁止未经授权 reset、clean、stash、覆盖或丢弃用户工作。

如当前工作区不适合安全切换，使用独立检出。

### 8.2 精确远端核查

```bash
git ls-remote --heads origin \
  refs/heads/master-jdk17

git ls-remote --heads origin \
  refs/heads/engineering/eng-002g-10-auth-core
```

记录实际退出码及返回内容。

区分远端 ref 不存在与查询失败。

正式目标必须等于：

88b7a0bd07338531b029be3aad65d414d7c799cc

若发生漂移，停止任务初始化并报告。

若任务分支已经存在，核对原始授权、祖先关系及检查点，禁止覆盖或重新创建。

### 8.3 创建任务分支

仅在确认目标基线正确且任务分支不存在后执行：

```bash
git fetch --no-tags origin \
  refs/heads/master-jdk17:refs/remotes/origin/master-jdk17

git switch -c engineering/eng-002g-10-auth-core \
  origin/master-jdk17

git rev-parse HEAD
git rev-parse HEAD^{tree}
```

核对 Base SHA 与 Git Tree。

### 8.4 持久化授权

保存负责人实际批准原文及完整实施指令。

建立任务五文件、恢复材料及任务台账记录。

当前状态按实际阶段登记。

禁止提前登记测试通过、MERGED 或 CLOSED。

### 8.5 ENG-002G-09A 关闭补记

依据负责人原始关闭批准及实际 GitHub 证据，核查并记录：

- ENG-002G-09A：CLOSED。
- PR #37：MERGED。
- Merge SHA：88b7a0bd07338531b029be3aad65d414d7c799cc。
- 第一父提交：7cd70dea523303f18acd8b0a19619c7e77974821。
- 第二父提交：8a5cd19b34c86a3b9f551d3702d199ca09b8b163。
- Git Tree：a321fa92705b5aa72c56298a1de89699be802888。
- CI #23：SUCCESS，仅 JDK21 跳测构建。
- 前序 ChatGPT 独立核查记录：09A 新增11项证据摘要匹配。

上述为前序核查记录中的预期值，必须实际复核。

如无法取得负责人完整原始关闭批准，不得用本指令中的摘要替代原件。

应保留已有历史记录，采用追加式补记。

更新项目恢复入口和任务台账。

不建立 ENG-002G-09B。

### 8.6 ENG-002G-08A 历史授权来源纠正

在限定路径建立追加式来源纠正记录。

区分：

- 原始历史批准。
- 后续负责人确认。
- PR #36 合并批准原文。
- 未完成的全文逐字比对。
- 实际补录时间。
- 仍然存在的证据缺口。

禁止倒签、覆盖原始批准或虚构缺失原件。

若原件不可获得，保留来源缺口及其影响。

不得因为后续确认而自动关闭其他历史任务。

### 8.7 CP-000 退出

完成授权及治理核查后，更新进度、检查点、证据和恢复材料。

提交并推送原任务分支。

实际核对远端 HEAD、提交对象及关键文件可读性。

CP-000 未达到可恢复状态前，不进入软件实施。

## 9. CP-01：最终设计及接口一致性

在 technical-design.md 中完成：

1. 24个候选类型职责及实际类结构。
2. 包结构与构造可见性。
3. 认证 SPI 与协调器的信任边界。
4. 授权 SPI 与协调器的信任边界。
5. 可信结果构造及装配约束。
6. 身份值对象及必要字段不变量。
7. 凭据所有权、复制及清理责任。
8. Instant/Clock 时间模型。
9. 成功、拒绝、不可用及异常处理模型。
10. 认证主体与授权作用域一致性。
11. AUTH-FIX-01～04 的实现映射。
12. 测试编号与具体断言映射。
13. 生产依赖白名单。
14. 明确不实施的生产能力。

在 risk-register.md 中保留前序22项候选风险的来源及处理范围。

如无法取得前序风险逐项原文，登记来源缺口，不得编造历史风险描述。可以另列本轮实际识别的候选风险，但必须区分来源。

不得将候选风险登记为已确认漏洞或正式生产阻断。

完成设计检查后保存 CP-01。

若设计无法在已批准边界内实现，停止受影响工作并请求审批，不得自行扩大技术范围。

## 10. CP-02：模块骨架及身份凭据模型

新增 sanitation-auth-core Maven JAR。

仅增加 sanitation-modules 聚合声明。

实现身份值对象及 UntrustedCredential。

落实：

- 必要字段校验。
- 类型隔离。
- 不可变身份值对象。
- 凭据防御性复制。
- 凭据生命周期说明。
- 脱敏输出。
- 合成测试夹具。
- 生产依赖隔离。

执行本阶段定向测试。

检查模块 POM 和实际依赖边界。

保存 CP-02。

## 11. CP-03：认证基础契约

实现：

- CredentialVerifier。
- CredentialVerification。
- TerminalAuthenticator。
- AuthenticationResult。
- AuthenticationSuccess。
- AuthenticationRejected。
- AuthenticationUnavailable。
- AuthenticatedTerminal。

验证：

- 成功路径必要字段完整。
- 拒绝与不可用路径不产生可信主体。
- 异常及不完整结果失败关闭。
- 时间边界正确。
- 受限构造。
- 凭据不进入可信主体。
- 无默认成功验证器。
- 测试验证器不进入生产源码。

保存 CP-03。

## 12. CP-04：授权及可信接入上下文

实现：

- AuthorizationRequest。
- IngressAuthorizationVerifier。
- AuthorizationVerification。
- IngressAuthorizer。
- AuthorizationResult。
- AuthorizationGranted。
- AuthorizationDenied。
- AuthorizationUnavailable。
- TrustedIngressContext。

验证：

- 认证主体有效性。
- 终端及租户一致性。
- 资源及操作一致性。
- 授权有效期。
- 验证器执行期间的时间变化。
- 作用域不可扩张。
- 异常失败关闭。
- 可信对象不可直接构造。
- 无隐式线程上下文依赖。

保存 CP-04。

## 13. CP-05：隔离验证及回归

### 13.1 基础测试场景

保留以下64项候选编号及分类。

以下逐项描述为本实施指令根据已批准分类展开的测试追溯基线，不是历史测试原件。

CP-01 核对已有详细设计。若存在冲突，不得擅自覆盖原有验收要求。

#### T01～T08：身份值对象

- T01：有效 TerminalId。
- T02：TerminalId 缺失或无效输入。
- T03：有效 TenantRef。
- T04：TenantRef 缺失或无效输入。
- T05：ResourceRef 必要字段校验。
- T06：ActionRef 必要字段校验。
- T07：CredentialRef 非秘密引用及必要字段校验。
- T08：AuthorizationVersion 值语义及必要字段校验。

#### T09～T16：凭据保护

- T09：有效合成凭据输入。
- T10：null 或空凭据拒绝。
- T11：输入可变数据防御性复制。
- T12：输出可变数据防御性复制或不暴露内部数据。
- T13：toString 不泄露原始凭据。
- T14：异常及错误结果不泄露原始凭据。
- T15：凭据生命周期及所有权约束。
- T16：可信主体及上下文不持有原始凭据。

#### T17～T26：认证结果

- T17：有效验证结果形成认证成功。
- T18：验证器拒绝。
- T19：验证器不可用。
- T20：验证器抛出异常。
- T21：验证器返回 null。
- T22：成功结果缺少必要主体。
- T23：成功结果缺少必要可信属性。
- T24：成功结果缺少必要时间信息。
- T25：认证结果状态与内容冲突。
- T26：失败路径不存在默认成功回退。

#### T27～T34：时间边界

- T27：认证截止时间之前有效。
- T28：认证截止时间相等时失效。
- T29：认证截止时间之后失效。
- T30：认证时间信息不完整或不一致。
- T31：授权截止时间之前有效。
- T32：授权截止时间相等时失效。
- T33：授权截止时间之后失效。
- T34：授权有效期不得超过认证有效期。

#### T35～T46：授权及作用域

- T35：有效主体及匹配授权请求成功。
- T36：缺少认证主体。
- T37：授权开始前认证已过期。
- T38：授权验证器拒绝。
- T39：授权验证器不可用。
- T40：授权验证结果不完整。
- T41：终端主体不一致。
- T42：租户不一致。
- T43：资源不一致。
- T44：操作不一致。
- T45：授权结果与请求作用域不一致。
- T46：不得扩大已有授权范围。

#### T47～T54：可信构造

- T47：认证主体无公开构造入口。
- T48：可信接入上下文无公开构造入口。
- T49：认证成功包装不能绕过主体约束。
- T50：授权成功包装不能绕过上下文约束。
- T51：认证验证结果不能直接作为可信主体。
- T52：授权验证结果不能直接作为可信上下文。
- T53：不存在公开便利成功工厂。
- T54：不存在生产默认成功验证器。

#### T55～T60：上下文隔离

- T55：不同终端的上下文相互隔离。
- T56：不同租户的上下文相互隔离。
- T57：不同资源的上下文相互隔离。
- T58：不同操作的上下文相互隔离。
- T59：上下文显式传递且不依赖隐式线程状态。
- T60：可信上下文不可变且不持有原始凭据。

#### T61～T64：异常及失败关闭

- T61：认证验证器异常不得生成可信主体。
- T62：授权验证器异常不得生成可信上下文。
- T63：无效或冲突的验证结果不得被转换为成功。
- T64：验证期间有效期变化时不得生成已失效可信结果。

重复风险允许通过不同层级断言覆盖，但必须明确实际测试执行次数。

不得为了达到64次执行而复制等价测试。

### 13.2 补充负向检查

- AUTH-X01：跨包普通调用方不能直接构造可信对象。
- AUTH-X02：不存在公开便利工厂直接产生可信结果。
- AUTH-X03：SPI 验证结果不能直接作为可信上下文使用。
- AUTH-X04：不存在生产默认成功验证器。
- AUTH-X05：验证器调用期间认证到期，不产生有效授权上下文。
- AUTH-X06：验证器返回其他终端或其他作用域，不得成功。
- AUTH-X07：授权上下文不能扩张到其他资源或操作。
- AUTH-X08：生产源码及构件不包含测试专用验证器。

允许通过编译负向夹具、静态检查、反射可见性检查及 JUnit 断言等适当方式验证。

记录具体方法及局限。

不能将反射可见性检查宣称为恶意同 JVM 代码无法绕过的证明。

### 13.3 JDK21 构建及测试

核查实际 Java、Maven 版本。

候选命令：

```bash
mvn -B \
  -pl sanitation-modules/sanitation-auth-core \
  -am clean test
```

根据实际 Reactor 结构调整必要参数，记录调整原因。

### 13.4 JDK17 实际隔离测试

必须使用实际 JDK17 JVM 执行测试。

记录：

- Java 版本。
- Maven 版本。
- JAVA_HOME 或实际工具链。
- 实际执行命令。
- 被测完整 SHA。
- 测试 XML。
- 实际测试数、失败数、错误数、跳过数。
- 退出码。

如仓库父级构建工具链限制导致 JDK17 无法直接执行 Reactor，采用不改变正式 POM 的隔离验证方式。

隔离工程、临时配置、编译参数及与正式构件的差异必须可复现并记录。

不得将仅设置 release=17 视为实际 JDK17 运行验证。

无法取得真实 JDK17 环境时，登记 NOT_RUN 或具体阻断，不得伪造测试结果。

### 13.5 既有基础组件回归

候选命令：

```bash
mvn -B \
  -pl sanitation-modules/sanitation-common,sanitation-modules/sanitation-http-codec \
  -am clean test
```

分别记录两个模块的实际结果。

不得修改既有组件以使回归通过。

### 13.6 默认 Reactor 构建

按照仓库工程验证矩阵，在正式 JDK21 工具链执行受影响 Reactor 及默认 Reactor 的适用构建检查。

明确测试开关、实际执行范围、未运行模块及失败原因。

默认 Reactor 构建成功不代表 IoT Reactor、Gateway 启动或端到端验证通过。

### 13.7 证据保存

保存可复现命令、JUnit XML 或持久化摘要、日志、被测 SHA、工具版本、实际结果和 SHA-256。

若原始大型证据不能持久化，按仓库证据保存规则登记位置、保留条件、可访问性及最小复验方法。

完成 CP-05。

## 14. CP-06：工程验收及证据核验

执行以下12项工程验收：

| 编号 | 验收内容 |
|---|---|
| AUTH-B01 | 正式基线、授权原文及任务来源 |
| AUTH-B02 | 实际 JDK21 构建 |
| AUTH-B03 | 实际 JDK17 隔离运行 |
| AUTH-B04 | Java17 class major version 61 |
| AUTH-B05 | effective POM |
| AUTH-B06 | 完整编译、运行及测试依赖树 |
| AUTH-B07 | 禁止依赖及源码引用检查 |
| AUTH-B08 | sanitation-common 实际回归 |
| AUTH-B09 | sanitation-http-codec 实际回归 |
| AUTH-B10 | 装配隔离及生产构件内容 |
| AUTH-B11 | 完整 Git 变更路径白名单核查 |
| AUTH-B12 | 检查点、证据、恢复入口及远端回读 |

依赖核查候选命令：

```bash
mvn -B \
  -pl sanitation-modules/sanitation-auth-core \
  dependency:tree

mvn -B \
  -pl sanitation-modules/sanitation-auth-core \
  help:effective-pom
```

必须检查实际有效依赖，而不是仅检查子模块 POM。

检查生产构件中全部适用 class 文件版本，不能仅抽查单个类后宣称全部符合。

检查 JAR 不包含测试验证器、测试夹具、真实凭据及非预期依赖。

执行：

```bash
git diff --check
git diff --cached --check
git status --short --branch
```

核对从批准 Base 至当前 HEAD 的完整路径差异。

生成 acceptance-matrix.md，分别登记：

- PASS。
- FAIL。
- SKIPPED。
- NOT_RUN。
- BLOCKED。
- REPORTED。
- EVIDENCE_PARTIAL。

不得用 PASS 替代历史证据状态。

不得将64项基础场景、8项补充检查、12项工程验收相加后报告为84次 JUnit 执行。

保存 CP-06。

## 15. 所有检查点的持久化要求

CP-000、CP-01、CP-02、CP-03、CP-04、CP-05、CP-06、CP-FINAL 均必须遵循：

1. 更新 PROGRESS.md。
2. 更新 CHECKPOINT.md。
3. 更新 EVIDENCE.md。
4. 更新恢复交接材料。
5. 必要时更新 DELIVERY.md。
6. 检查路径白名单。
7. 检查敏感信息。
8. 记录已完成及未完成事项。
9. 记录下一项允许操作。
10. 提交本阶段内容。
11. 推送原任务分支。
12. 实际查询远端 ref。
13. 核对远端 SHA 及关键文件可读性。

禁止在同一提交内虚构其自身最终提交 SHA。

采用仓库检查点模板规定的提交对象、后续索引或远端回读记录方式解决自引用问题。

检查点状态、被测 SHA、证据归档 SHA 和最终交付 HEAD 分别记录。

若推送失败，记录实际错误、本地 SHA、未保存范围及恢复条件。

不能将本地提交等同于远端持久化。

发生关键失败、环境切换、上下文不足或等待审批时，优先保存可恢复 WIP。

## 16. CP-FINAL：最终交付

在完成适用验收且无阻止交付的未解决问题后：

1. 汇总全部实际测试及工程验收。
2. 核对完整授权和变更范围。
3. 核对所有检查点。
4. 核对证据 SHA-256。
5. 更新 DELIVERY.md。
6. 更新最终恢复提示词。
7. 保存最终提交。
8. 推送任务分支。
9. 实际回读远端 HEAD。
10. 核对正式目标分支是否发生漂移。
11. 创建 Draft PR，目标 master-jdk17。
12. 实际核查 PR 状态、Base、Head、提交数和变更路径。
13. 进入 REVIEW_PENDING，等待 ChatGPT 独立审核。

Draft PR 建议标题：

ENG-002G-10: isolated terminal authentication and trusted ingress context foundation

PR 正文必须包含：

- 原始批准来源。
- 实际 Base SHA。
- 实际 Head SHA。
- 软件变更范围。
- 治理补记范围。
- AUTH-APR-01～08 实现映射。
- AUTH-FIX-01～04 实现映射。
- 实际测试结果。
- 工程验收结果。
- 依赖及构件检查。
- 未执行事项。
- 历史证据缺口。
- 生产阻断保持声明。
- 检查点和恢复入口。
- 不自动合并声明。

若 GitHub API 创建 Draft PR 失败，记录实际错误、已推送远端 SHA 和经核实可访问的比较入口。

不得宣称 PR 已创建。

不得以普通 PR、直接合并或直接提交正式分支绕过 Draft PR 要求。

## 17. 明确禁止的技术实施

禁止：

- 正式 Bearer、JWT、HMAC 或其他认证机制选型。
- 真实 Token 签发、刷新、轮换、撤销。
- 真实设备凭据验证。
- 真实设备绑定及历史绑定查询。
- 正式跨租户授权策略。
- 正式历史补传授权。
- Spring Security 集成。
- RuoYi 用户认证修改。
- System 模块修改。
- IoT Gateway 接入。
- HTTP Controller、Filter、Interceptor 或真实网络接口。
- 数据库表及迁移。
- Redis、RabbitMQ、SQLite 集成。
- 权威 INGEST 原件持久化。
- Outbox、Inbox 及可靠事务。
- 权威回执签发。
- STM32、Android、PDA 生产接入。
- 正式协议冻结。
- 生产部署或生产启用。

## 18. 必须保持的正式决策及证据状态

保持 DEC-001～018 的既有开放状态。

保持以下48项指定审批事项 PENDING：

- DEC-001～004。
- AUTH-D01～12。
- IDEM-D01～14。
- TX-D01～18。

保持 HTTP-06、HTTP-07 PENDING。

保持 FINAL-R01～08 OPEN。

不修改正式 ADR、ACR 或技术冻结状态。

保持 BLOCK-001～007。

L3～L7 不产生新的验证通过结论。

保持：

- 历史71次 JDK17 测试未重跑的记录。
- 历史57项及308项证据未完整独立复算的记录。
- PR #36 原始批准全文比对尚未完成的记录。
- 真实独立双会话恢复 NOT_RUN。
- 历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN、REPORTED。

本次隔离测试不得替代历史测试、真实设备认证、实际撤销传播、真实事务或生产验证。

## 19. 强制停止条件

STOP-01：正式基线与批准 SHA 不一致。

STOP-02：任务分支已存在且来源不明。

STOP-03：原始授权缺失或冲突。

STOP-04：用户已有工作可能被覆盖。

STOP-05：必须修改白名单外文件。

STOP-06：必须选择正式认证机制才能继续。

STOP-07：必须引入未批准生产依赖。

STOP-08：可信构造及装配边界无法满足限定设计。

STOP-09：关键负向测试失败。

STOP-10：发现凭据或敏感信息泄露。

STOP-11：历史治理原件与批准记录冲突。

STOP-12：证据 SHA、远端检查点或实际文件不一致。

发生上述条件时，停止受影响工作，保存可恢复检查点并报告。

不受影响的工作仅可在现有授权明确允许且不会掩盖阻断的情况下继续。

不得关闭测试、降低验收要求、扩大授权、修改历史状态或绕过正式工程治理。

## 20. 最终交付报告格式

报告开头必须提供最新新会话恢复提示词。

随后按以下结构输出：

### A. 任务与远端状态

- Task ID。
- 正式目标分支。
- 原 Base SHA。
- 当前目标 SHA。
- 任务分支。
- CP-FINAL SHA。
- 最终远端 HEAD。
- Draft PR 地址。
- 实际任务状态。

### B. 检查点汇总

逐项列出 CP-000、CP-01～06、CP-FINAL 的完整 SHA、完成范围、远端核查及证据入口。

### C. 实施成果

列出实际新增类型、模块结构、接口、信任边界及生产依赖。

### D. 验收结果

分别统计：

- JDK21 实际测试。
- JDK17 实际测试。
- 64项基础场景覆盖。
- 8项补充负向检查。
- 12项工程验收。
- 既有组件回归。
- 默认 Reactor 构建。
- 失败、跳过及未执行事项。

### E. Git 变更范围

列出实际提交数、变更文件数、完整变更路径、白名单核查结果及越界情况。

### F. 治理补记

分别报告 ENG-002G-09A 关闭补记、ENG-002G-08A 来源纠正及未解决缺口。

### G. 证据

列出被测 SHA、命令、环境、退出码、测试 XML、日志、SHA-256、实际可访问性及复现入口。

### H. 正式保留事项

确认正式 DEC、ADR、ACR、HTTP-06/07、AUTH-D、FINAL-R01～08、BLOCK-001～007 及历史证据状态未被擅自改变。

### I. 下一步

仅等待 ChatGPT 工程主控独立审核。

不自动合并，不自行关闭任务，不启动下一项工程任务。

现在从 CP-000 开始执行。若存在已有有效检查点，则按照恢复规范从首个未完成且已授权步骤继续。