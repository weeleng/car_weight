# ENG-002G-09 正式软件实施指令

## 0. 新会话恢复入口

项目：垃圾车载称重系统。

仓库：weeleng/car_weight

正式目标分支：master-jdk17

批准 Base：

cf720f442177f31d80a74473ea61a5bdec283b52

任务分支：

engineering/eng-002g-09-event-identity

任务目录：

docs/engineering/tasks/ENG-002G-09/

本任务已经获得负责人 ID-01～10 技术设计批准、GOV-REC-01 批准及正式软件实施授权。

如发生会话切换，读取 AGENTS.md、session-recovery.md、codex-workflow.md、PROJECT_STATUS.md、TASK_REGISTER.md，以及本任务 TASK.md、PROGRESS.md、CHECKPOINT.md、EVIDENCE.md、DELIVERY.md 和恢复交接文件。

实际核对远端 HEAD、最近有效检查点、原始批准及证据，从第一个尚未完成且已授权的步骤恢复。

不得重新创建已经存在的任务，不得覆盖已有成果。

## 1. 正式授权及实施目标

执行 ENG-002G-09 事件身份与幂等契约基础组件实施。

负责人已正式批准：

- ID-REVIEW-V1。
- ID-01～10 限定技术设计。
- GOV-REC-01 主动上下文恢复规范。
- CP-000、CP-01、CP-02、CP-03、CP-FINAL。
- 限定生产代码及测试文件。
- 实际 JDK17 测试及历史60次回归。
- 独立任务分支提交、推送、远端回读。
- CP-FINAL 后创建 Draft PR。

本任务必须同时取得三份完整原始负责人批准：

A. ENG-002G-08A CLOSED 批准。

B. ENG-002G-09 ID-01～10 技术设计批准，包含 GOV-REC-01。

C. ENG-002G-09 正式软件实施授权。

上述原始批准由项目负责人随本指令提供。

本指令不得替代缺失的原始授权，不得根据摘要自行补造批准。

## 2. 开工前实际核查

执行 git status、git remote -v、git ls-remote，核查：

- 仓库身份。
- 正式分支实际 HEAD。
- 工作区状态。
- 任务分支是否存在。
- 任务目录是否存在。
- 审批编号是否冲突。
- 原始授权是否完整。

正式 Base 必须为：

cf720f442177f31d80a74473ea61a5bdec283b52

PR #35：

原 Base：
e1c696327e2f2bd98b98a2c55e5714bd90bc42e3

原 Head：
fe9db2f5408aea45b2ec0ed2f475ac452b1ea381

Merge SHA：
cf720f442177f31d80a74473ea61a5bdec283b52

预期双父顺序为原 Base、原 Head。

预期 Merge Tree：
5fc6a58c0d13088a721f04ba1e12ab980128b28c

3个提交，19条变更路径。

实际核查 Merge Commit、双父顺序、Git Tree、19条变更路径、APR-GOV-007 及正式任务台账。

CI #21，Run ID 48231273871，JDK21、Maven 3.9.12 跳测构建成功。

不得解释为 JDK17 测试重跑。

发生基线漂移、分支冲突、授权缺失、工作区覆盖风险或证据异常，停止受影响工作并报告。

不得自动 rebase、强制推送或直接修改正式分支。

## 3. 必须读取的仓库依据

读取：

- AGENTS.md
- docs/architecture/README.md
- docs/architecture/reviews/architecture-constraint-traceability.md
- docs/architecture/reviews/open-decision-register.md
- docs/architecture/reviews/production-gate-approval-matrix.md
- docs/engineering/session-recovery.md
- docs/engineering/codex-workflow.md
- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md
- docs/engineering/approvals/APR-GOV-007.md

读取 ENG-002G-05：

- CP-FINAL-decision-review-package.md
- CP-FINAL-contract-discrepancies.md

读取 ENG-002G-08、ENG-002G-08A 的任务文件、授权、验收、证据、交付及恢复材料。

核查48项 PENDING、八项 OPEN/PENDING、七项 BLOCK 及历史证据限制。

读取两个模块实际源码及 POM：

- sanitation-modules/sanitation-common
- sanitation-modules/sanitation-http-codec

确认 Unsigned64、OriginalBytes、Sha256Digest、OriginalEventParts、EventMetadata、OriginalPayload、TerminalJsonCodec 的现有行为。

## 4. 文件白名单

### 4.1 生产代码

common 现有包 cn.iocoder.yudao.module.sanitation.common.http 中新增：

- SourceEventId.java
- SourceEventOriginal.java
- SourceEventRelation.java
- SourceEventComparator.java

http-codec 中局部修改：

- TerminalJsonCodec.java

实际核对现有源码包路径。

其他生产代码不得修改。

### 4.2 测试代码

common 新增：

- SourceEventIdTest.java
- SourceEventOriginalTest.java
- SourceEventComparatorTest.java

http-codec 新增：

- SourceEventIdentityCodecTest.java
- SourceEventCrossTerminalTest.java

模拟摘要碰撞夹具放入上述测试类内部。

额外测试资源或辅助文件需要另行批准。

### 4.3 工程治理文件

允许：

- docs/engineering/tasks/ENG-002G-09/**
- docs/engineering/approvals/ 下本次新增审批记录
- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md
- docs/engineering/session-recovery.md 的 GOV-REC-01 最小补充

不得修改已有审批原件、历史证据、AGENTS.md 或 codex-workflow.md。

### 4.4 禁止修改

- 根 POM、模块 POM、BOM。
- 全局 Jackson 配置。
- Spring 配置。
- 数据库迁移。
- 正式 ADR、ACR、DEC。
- 生产门槛。
- 历史六个测试类。
- 历史授权及归档证据。

不新增 Maven 模块或运行依赖。

不新增 Controller、Service、Mapper、Repository、Redis、RabbitMQ 实现。

## 5. CP-000：授权、治理及恢复初始化

通过开工核查后创建任务分支。

建立：

- TASK.md
- PROGRESS.md
- CHECKPOINT.md
- EVIDENCE.md
- DELIVERY.md
- technical-design.md
- acceptance-matrix.md
- chatgpt-new-session-prompt.md
- chatgpt-recovery-handoff.md
- codex-new-session-prompt.md

完整保存三份负责人批准原文。

按仓库实际审批编号规则新增审批记录，不覆盖既有批准，不自行扩大授权。

最小化持久化：

1. ENG-002G-08A CLOSED 批准。
2. PR #35 合并后核查。
3. CI #21 实际结果。
4. 正式基线更新。
5. ENG-002G-09 技术设计及实施授权。
6. ENG-002G-09 当前实施状态。

不再创建08A治理子任务。

在 session-recovery.md 中最小化补充 GOV-REC-01：

ChatGPT 工程主控每次输出重要工程任务、专项技术设计、审批材料、Codex 指令、阶段审核、PR 核查及任务关闭时，必须在正文开头设置第0节新会话恢复提示词。

恢复提示词至少包含：

- 项目、仓库、正式分支、完整基线 SHA。
- 当前任务、任务分支、最近检查点。
- 已批准事项、原始授权、待批准事项。
- 已完成工作、证据入口、证据限制。
- 未完成事项、下一项允许执行的操作。
- 未持久化内容及停止条件。
- 实际 GitHub 核查要求。

每次重要状态变化后更新任务恢复材料。

不依赖模型对剩余上下文容量的估计。

不得将候选方案或未执行验证描述为已完成。

新会话发现基线、授权、检查点或证据冲突时，停止受影响工作。

本规范不扩大技术、实施、合并或生产权限。

CP-000 不修改生产代码。

完成 CP-000 后提交、推送、实际回读远端 SHA，再继续 CP-01。

## 6. CP-01：源事件身份

实现不可变 Java record：

public record SourceEventId(
    String issuer,
    String deviceUid,
    Unsigned64 epoch,
    Unsigned64 eventSeq
)

issuer、deviceUid：

- 非 null。
- 长度1～64 ASCII字节。
- 允许字符集合：[A-Za-z0-9._:-]。
- 显式字符遍历校验。
- 大小写敏感。
- 不 trim、不 Unicode 归一化。
- 拒绝空格、控制字符及非 ASCII 字符。
- 异常信息不得泄露完整非法输入。

epoch、eventSeq：

- 非 null。
- 复用现有 Unsigned64。
- 完整 U64 表示范围。
- 不实现实际发行策略。
- epoch 表示发行世代，不是时间戳。

四字段全部参与 equals/hashCode。

禁止未经转义的分隔符拼接身份键。

禁止自动使用 UUID、当前时间、RFID、重量、终端编号补造缺失身份。

不包含租户、项目、车辆、终端、时间、请求编号、协议版本等可变归属。

不修改 EventMetadata 或 SourceEventReference。

新增 SourceEventIdTest。

覆盖：

- 1、64字节接受。
- 0、65字节拒绝。
- null及非法字符拒绝。
- 大小写敏感。
- 四字段独立变化。
- 拼接歧义。
- U64 零值、2^63、最大值及非法表示。

实际运行测试，保存环境、命令、退出码、日志及测试 XML。

完成 CP-01 提交、推送、远端回读。

## 7. CP-02：不可变原件与三关系比较

### 7.1 SourceEventOriginal

实现不可变 Java record：

public record SourceEventOriginal(
    SourceEventId identity,
    OriginalBytes original,
    Sha256Digest digest
)

构造时：

- 三字段均非 null。
- 强制 digest.matches(original)。
- 摘要不匹配拒绝。
- 复用现有基础类型。
- 不重新实现字节或摘要基础能力。

零长度原件允许基础表示，摘要必须匹配。

不规定业务原件长度上限，不将表示合法解释为真实设备事件接纳。

不包含投影、附录、权威接收状态、入账状态、回执或设备释放标志。

### 7.2 SourceEventRelation

仅包含：

SAME_EVENT_SAME_ORIGINAL

SAME_ID_DIFFERENT_ORIGINAL

DIFFERENT_EVENT_ID

### 7.3 SourceEventComparator

实现无状态静态 compare 方法：

public static SourceEventRelation compare(
    SourceEventOriginal left,
    SourceEventOriginal right
)

算法：

1. 拒绝 null 参数。
2. identity 不相等，返回 DIFFERENT_EVENT_ID。
3. identity 相等且 OriginalBytes.equals() 为真，返回 SAME_EVENT_SAME_ORIGINAL。
4. identity 相等但原件字节不同，返回 SAME_ID_DIFFERENT_ORIGINAL。

必须使用实际字节级比较。

不得以摘要相等替代字节相等。

不提供原件覆盖、校验绕过、数据库访问、缓存或全局可变状态。

### 7.4 验证

新增 SourceEventOriginalTest、SourceEventComparatorTest。

覆盖：

- 输入数组、输出副本防御性复制。
- 缺失原件拒绝。
- 错误摘要拒绝。
- 零长度原件基础表示。
- 三种逻辑关系。
- 不同身份但原件相同。
- 投影及附录变化不影响核心关系。
- 并发重复调用。

ID-AC-11 必须提供三类证据：

A. 正式对象摘要错误拒绝测试。

B. 正式生产比较器源码核查及字节级比较测试。

C. 独立测试夹具模拟摘要相同但原始字节不同。

独立夹具仅为合成模型证据，不宣称真实 SHA-256 碰撞，不宣称直接覆盖正式对象不可构造的状态。

不得为测试引入生产校验绕过接口。

并发测试仅证明无状态比较能力，不代表分布式幂等。

完成实际测试、证据归档、CP-02 提交、推送、远端回读。

## 8. CP-03：严格身份 JSON

仅局部扩展 TerminalJsonCodec。

复用现有：

- 独立 ObjectMapper。
- 严格 UTF-8。
- 重复字段检测。
- 尾随 Token 检查。
- 类型白名单。
- 异常处理及输入信息保护。

新增 SourceEventId 类型支持。

JSON 示例：

{
  "issuer": "issuer-A",
  "deviceUid": "device-001",
  "epoch": "18446744073709551615",
  "eventSeq": "1"
}

四字段必须全部存在且为 JSON 字符串。

序列化字段顺序：

issuer、deviceUid、epoch、eventSeq。

反序列化不依赖字段顺序。

epoch、eventSeq 复用 Unsigned64 规范十进制表示。

拒绝：

- 缺失字段。
- 重复字段。
- 未知字段。
- 错误大小写字段名称。
- null。
- 数字 Token 代替 U64 字符串。
- 布尔值、数组、嵌套对象等错误 Token。
- 非规范 U64。
- 非法身份字符。
- 非法 UTF-8。
- 尾随 JSON。
- 现有 codec 已拒绝的其他非法语法。

错误信息不得泄露完整非法输入或原件。

保持已有 Jackson 读取限制及普通 ObjectMapper 行为。

不新增 SourceEventOriginal 完整 JSON 信封。

不定义 HTTP 路由、批量请求、响应契约。

新增 SourceEventIdentityCodecTest、SourceEventCrossTerminalTest。

合成 Android/PDA 向量验证：

- 同源事件产生相同四元组。
- JSON 字段顺序变化不改变身份。
- 不同终端附录不改变核心关系。
- 同身份异原件识别冲突。
- 异身份同原件仍为独立事件。

合成向量不得解释为真实 Android/PDA/STM32/Gateway 联调。

完成实际测试、证据归档、CP-03 提交、推送、远端回读。

## 9. CP-FINAL：实际 JDK17 验收

要求实际 JDK17、Maven 3.9.12。

记录：

java -version

mvn -version

候选命令：

mvn -B -ntp -C -pl sanitation-modules/sanitation-common,sanitation-modules/sanitation-http-codec -am test -Dmaven.test.skip=false -DskipTests=false

根据实际 Reactor 配置确定命令，记录必要调整及原因。

不得修改 POM 规避环境或测试问题。

不得使用 JDK21 跳测构建替代 JDK17 实测。

历史测试必须保持源码不变并实际执行：

- BasicRepresentationTest：32次。
- OriginalBytesTest：11次。
- FoundationCompositionTest：3次。
- ScalarCodecTest：4次。
- OriginalCodecTest：4次。
- StrictCodecTest：6次。

历史合计60次。

要求失败0、错误0、跳过0。

新增测试单独统计，以实际 Surefire XML 为准。

不得以新增总测试次数替代历史60次回归核查。

实际执行 dependency:tree、jdeps 及历史文件完整性核查。

确认：

- common 生产代码仅依赖 java.base。
- http-codec 仅使用已有 common 和 Jackson 运行依赖。
- 无新增运行依赖。
- 无 POM/BOM 变化。
- 无全局 Jackson 配置变化。
- 历史六个测试类不变。
- 历史审批原件及证据不变。

## 10. ID-AC-01～19 验收

ID-AC-01：正式基线、原始授权、白名单及分支。

ID-AC-02：issuer 字符及长度。

ID-AC-03：deviceUid 字符及长度。

ID-AC-04：Epoch、EventSeq 完整 U64 及规范表示。

ID-AC-05：四元组值相等性及 hashCode。

ID-AC-06：大小写敏感、无隐式规范化、拼接歧义。

ID-AC-07：身份与原件不可变性。

ID-AC-08：同身份同原件。

ID-AC-09：同身份异原件。

ID-AC-10：不同身份同原件。

ID-AC-11：正式摘要校验、原件缺失保护、字节比较及独立模拟碰撞夹具。

ID-AC-12：投影与附录隔离。

ID-AC-13：Android/PDA 合成跨端一致性。

ID-AC-14：严格身份 JSON 正向往返。

ID-AC-15：严格身份 JSON 非法输入拒绝。

ID-AC-16：无状态并发比较。

ID-AC-17：历史60次测试实际回归。

ID-AC-18：依赖及架构边界。

ID-AC-19：检查点、证据、Draft PR、实际远端回读。

每项记录实际验证方法、环境、被测版本、证据路径、结果及证据限制。

不得提前填写 PASS。

ID-AC-19 在最终提交及远端交付前保留 NOT_RUN 或待执行状态。

提交前快照和提交后实际交付结果分别记录。

不得伪造自引用 SHA，不覆盖历史快照。

## 11. 证据归档

保存：

- 原始负责人批准。
- 最终技术设计。
- 文件白名单。
- 验收矩阵。
- 各检查点实际执行记录。
- Java/Maven 版本。
- 执行命令及退出码。
- Maven 日志。
- Surefire XML。
- 历史及新增测试统计。
- 依赖树。
- jdeps 结果。
- 历史文件完整性核查。
- 完整变更路径。
- SHA256SUMS。
- 恢复提示词及交接记录。

证据必须与实际被测版本对应。

不得提交凭证、真实设备密钥、个人信息或未经批准的生产数据。

不得将历史证据、静态审查或未执行验证标记为本次实测 PASS。

## 12. CP-FINAL 远端交付

执行：

- git diff --check。
- 文件白名单核查。
- 历史证据完整性核查。
- 文档及链接核查。
- 正式 Base 再次核查。
- 任务分支提交链核查。
- 工作区状态核查。

完成 CP-FINAL 提交、推送。

实际回读远端 HEAD、提交链、文件及证据。

创建以 master-jdk17 为目标的 Draft PR。

实际核对：

- PR Base。
- PR Head。
- Draft 状态。
- Merged 状态。
- Auto-merge 状态。
- 提交数量。
- 完整变更路径。

Auto-merge 必须未启用。

如无法创建 Draft PR，保存实际错误及可恢复分支，不得绕过权限。

最终任务状态 REVIEW_PENDING。

禁止 Ready for Review、自动合并、PR 合并及任务 CLOSED。

## 13. 必须保持的历史审批边界

DEC-001～018 保持原状态。

48项指定事项全部 PENDING：

- DEC-001～004。
- AUTH-D01～12。
- IDEM-D01～14。
- TX-D01～18。

HTTP-06 保持 PENDING。

FINAL-R01～08 保持 OPEN/PENDING。

BLOCK-001～007 全部保持。

历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN 保持。

真实独立双会话恢复 NOT_RUN 保持。

L3～L7 NOT_RUN 保持。

DEV-11B 仅 LIMITED_REVALIDATION_PASS，限定 L1/L2。

不实施：

- 正式设备身份发行。
- Epoch/Seq 持久发行及防回滚。
- 真实设备真实性判断。
- 认证授权。
- 数据库唯一键及并发仲裁。
- 冲突证据持久化。
- 真实接纳隔离策略。
- T1/T2 权威事务。
- Outbox/Inbox。
- 权威回执。
- 设备释放。
- 正式协议冻结。
- 生产部署。

三种逻辑关系不得映射为权威接收成功或设备释放许可。

## 14. 最终报告与停止条件

最终报告开头必须提供第0节最新新会话恢复提示词。

报告：

1. 任务编号及 REVIEW_PENDING 状态。
2. 原始授权及新增审批记录路径。
3. 正式 Base。
4. 任务分支。
5. CP-000、CP-01、CP-02、CP-03、CP-FINAL 完整 SHA。
6. 实际远端 HEAD。
7. 提交数量及完整变更路径。
8. ID-AC-01～19 实际结果。
9. 历史60次及新增测试分别统计。
10. Java/Maven 版本及实际执行结果。
11. 依赖树、jdeps、历史文件完整性。
12. GOV-REC-01 及08A关闭持久化结果。
13. Draft PR URL、Base、Head、Draft、Merged、Auto-merge 状态。
14. 历史证据限制、未执行项、异常及生产阻断。
15. 工作区状态。
16. 恢复提示词及交接文件固定 SHA 链接。
17. 下一步：等待 ChatGPT 工程主控独立审核。

完成后停止。

不得自行进入 ENG-002G-10，不得自动批准后续技术决定，不得合并 PR。

如中途发生阻断，保存最近有效检查点、实际证据及恢复提示词，停止受影响工作并报告负责人。
## 15. 补交负责人原文

[A](authorization-A.md) · [B](authorization-B.md) · [C](authorization-C.md) · [归档](../../approvals/APR-GOV-008.md)
