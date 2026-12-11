# R1 补充测试计划

状态 PLANNED。CP-01 固定受测提交，CP-02 才执行并采集原始证据。

## 7. 测试实施原则

继续使用原有 A～J 十组60项场景编号。

不得删除原有有效测试或降低原有断言强度。

允许拆分测试方法、增加命名清晰的独立测试方法及改进现有夹具。

如现有依赖不支持参数化测试，不得修改 POM 引入新依赖，使用普通 JUnit Test 方法实现。

每项场景必须能够关联具体测试方法、输入、预期结果、精确断言及执行证据。

静态核查、行为证据和实际 JUnit 执行必须分别标记。

不可自然触发的内部防御分支不得通过修改生产源码或伪造可信对象强行制造动态 PASS。

## 8. A组：输入生命周期

覆盖原有 A01～A06，并补充：

- 四组调用方数组的独立防御性复制。
- versions、identity、original 三个 getter 返回副本的独立修改测试。
- openCredential 返回凭据副本，不暴露内部数组。
- close 清零 IngressInput 自身持有的 credential 数组。
- 可使用仅限测试代码的反射检查实际持有数组。
- close 幂等。
- 调用方数组不被清零。
- 已关闭输入 evaluate 返回 IngressRejected / INPUT_CLOSED。
- 已关闭输入不执行认证。
- toString 保持脱敏。

不要求包级 JSON getter 在关闭后拒绝访问。

不宣称清除 JVM 全部凭据副本。

## 9. B组：限额

覆盖原有 B01～B06。

测试夹具现有限额：

maxCredentialBytes = 256
maxJsonFragmentBytes = 4096
maxOriginalBytes = 2048
maxTotalInputBytes = 16384

允许测试使用更小的显式限额，以精确构造边界。

必须覆盖：

- 每项配置零值及负值拒绝。
- 凭据恰好达到上限及超过1字节。
- 三个 JSON 片段分别达到上限及超过1字节。
- 总量恰好达到上限及超过1字节。
- 解码后原件恰好达到上限及超过1字节。
- 完整 evaluate 超限返回 IngressRejected / INPUT_LIMIT_EXCEEDED。
- 编码前超限时认证、版本、授权及来源调用次数为0。
- 解码后原件超限时授权及来源调用次数为0。

有效边界对照组必须使用其他字段均合法的输入，不能以非法 JSON 造成混杂。

long 加法安全通过实际源码类型提升及合理边界测试证明，不要求分配超大数组。

## 10. C组：认证

覆盖原有 C01～C06。

必须使用真实 TerminalAuthenticator，不得绕过认证组件。

精确预期：

- 空输入或空凭据：IngressRejected / INVALID_INPUT。
- 已关闭输入：IngressRejected / INPUT_CLOSED。
- 明确拒绝且无非法声明：IngressRejected / AUTHENTICATION_REJECTED。
- 合法认证声明但凭据已过期：IngressRejected / AUTHENTICATION_REJECTED。
- 供应商返回 null：IngressUnavailable / AUTHENTICATION_UNAVAILABLE。
- 供应商抛 RuntimeException：IngressUnavailable / AUTHENTICATION_UNAVAILABLE。
- 非法认证声明：IngressUnavailable / AUTHENTICATION_UNAVAILABLE。

失败后不得进入版本策略、授权及来源阶段。

使用合法与非法后续 JSON 对照、调用计数及不可达断言证明短路。

如果 TerminalJsonCodec 无法注入调用计数器，明确标记为行为短路证据加静态调用顺序，不得宣称直接测量了解码调用次数。

## 11. D组：版本策略

覆盖原有 D01～D04。

- 支持版本：正常隔离结果。
- 不支持版本：IngressRejected / UNSUPPORTED_VERSION。
- 版本策略异常：IngressUnavailable / VERSION_POLICY_UNAVAILABLE。
- 不允许自动降级、推断或替换版本。
- 核对实际传入版本对象。
- 不支持或异常时，后续授权及来源调用次数为0。
- 使用非法事件 JSON 证明版本失败优先。

不修改既有版本类型及 JSON 组件。

## 12. E组：原件完整性

覆盖原有 E01～E08。

至少验证：

- 非法 UTF-8。
- 非法 JSON 结构。
- 重复字段。
- 尾随 JSON 内容。
- 非法 Base64。
- 非法摘要格式。
- 摘要与原件不一致。
- 非法事件身份。
- 原件字节保真。
- 解码后原件限额。

非法基础 JSON 应精确断言 IngressRejected / INVALID_FOUNDATION_JSON。

解码后原件超限应精确断言 IngressRejected / INPUT_LIMIT_EXCEEDED。

重复字段测试必须包含正确摘要和全部必需字段，仅重复字段一项异常。

提供删除重复字段后的合法对照组。

使用实际摘要计算，不伪造 SHA-256 碰撞。

原件保真至少包含 0x00、0xFF 等二进制内容。

原件失败时授权及来源调用次数为0。

既有 StrictCodecTest 已存在完整版本对象的重复字段测试，保持该文件不变；R1 补足接入层原件测试。

## 13. F组：精确授权

覆盖原有 F01～F08。

必须使用真实 IngressAuthorizer。

分别验证请求终端、租户不匹配，以及供应商返回的终端、租户、资源、动作作用域不匹配。

精确预期：

- 请求终端或租户不匹配：IngressRejected / AUTHORIZATION_DENIED。
- 返回授权作用域不匹配：IngressRejected / AUTHORIZATION_DENIED。
- 明确合法拒绝：IngressRejected / AUTHORIZATION_DENIED。
- 供应商 null：IngressUnavailable / AUTHORIZATION_UNAVAILABLE。
- 供应商异常：IngressUnavailable / AUTHORIZATION_UNAVAILABLE。
- 非法或过期授权区间：IngressUnavailable / AUTHORIZATION_UNAVAILABLE。

请求终端或租户不匹配时，授权供应商调用次数为0。

授权失败时来源供应商调用次数为0。

使用实际可控 Clock 验证最终返回前的授权时间边界。

现有夹具认证有效期60秒，授权有效期30秒。

分别测试授权到期前1纳秒、恰好到期、到期后。

恰好到期及到期后必须返回：

IngressRejected / CONTEXT_EXPIRED_OR_MISMATCHED。

最终作用域复核依据 TrustedIngressContext.permits 的实际源码及合法可构造场景验证。

不得伪造不可变可信上下文或修改既有认证模块来制造作用域篡改测试。

## 14. G组：来源核查

覆盖原有 G01～G06。

精确预期：

- MATCHED：继续隔离比较。
- DENIED：IngressRejected / SOURCE_SCOPE_DENIED。
- UNAVAILABLE：IngressUnavailable / SOURCE_SCOPE_UNAVAILABLE。
- null：IngressUnavailable / SOURCE_SCOPE_UNAVAILABLE。
- RuntimeException：IngressUnavailable / SOURCE_SCOPE_UNAVAILABLE。

每个失败场景使用冲突参考原件，证明来源失败优先于冲突结果返回。

断言来源供应商取得完整事件、原件字节、版本、精确授权作用域及可信终端上下文。

记录实际调用次数。

不将行为优先级证据冒充内部比较器调用计数。

## 15. H组：事件比较

覆盖 H01～H04。

精确预期：

- 无参考原件：IsolatedEvaluation / NO_REFERENCE。
- 同身份同原件：IsolatedEvaluation / SAME_ORIGINAL。
- 同身份不同原件：IngressRejected / IDENTITY_CONFLICT。
- 不同事件身份：IsolatedEvaluation / DIFFERENT_EVENT_ID。

所有成功结果必须精确断言 relation。

不得将 SAME_ORIGINAL 解释为持久化重复事件确认。

## 16. I组：Android/PDA 合成终端

覆盖 I01～I04。

使用两个不同的合成凭据字节序列，分别绑定 Android 与 PDA 合成终端身份。

不得仅根据调用次数选择终端身份。

验证：

- 两类终端分别完成认证。
- 两类终端分别获得精确授权。
- Android 和 PDA 处理同一来源事件及原件。
- PDA 使用参考原件时精确返回 SAME_ORIGINAL。
- 跨租户请求拒绝。
- 授权拒绝后不执行来源核查。
- 认证、授权、来源供应商实际调用次数与预期一致。

禁止真实设备、真实凭据或生产数据。

## 17. J组：边界隔离

覆盖 J01～J08。

精确验证：

IngressResult 允许实现类型集合仅为：

- IsolatedEvaluation
- IngressRejected
- IngressUnavailable

三个类为 final，无 public 构造器。

公开声明方法及返回类型符合：

IsolatedEvaluation.relation() → IsolatedRelation

IngressRejected.reason() → IngressRejectionReason

IngressUnavailable.reason() → IngressRejectionReason

检查公开 API 不暴露凭据、可信上下文、事件原件或持久化凭证。

不得出现权威提交、ACK 签发、设备释放等结果语义。

核查输入失败、认证失败、解码失败、授权失败、来源失败的行为短路。

反射检查仅作为 Java API 结构证据，不宣称抵御恶意反射。

## 18. 统一精确断言契约

禁止使用宽泛的“拒绝或不可用任意一种即可”断言。

根据实际 IngressOrchestrator：

IngressRejected 原因集合：

- INVALID_INPUT
- INPUT_LIMIT_EXCEEDED
- INPUT_CLOSED
- AUTHENTICATION_REJECTED
- INVALID_FOUNDATION_JSON
- UNSUPPORTED_VERSION
- AUTHORIZATION_DENIED
- SOURCE_SCOPE_DENIED
- IDENTITY_CONFLICT
- CONTEXT_EXPIRED_OR_MISMATCHED

IngressUnavailable 原因集合：

- AUTHENTICATION_UNAVAILABLE
- VERSION_POLICY_UNAVAILABLE
- AUTHORIZATION_UNAVAILABLE
- SOURCE_SCOPE_UNAVAILABLE
- INTERNAL_UNAVAILABLE

补充测试夹具可增加精确断言辅助方法，但不得修改生产接口。

不可自然触发的内部防御分支明确记录 STATIC_ONLY 或 NOT_RUN，不制造动态执行结果。

## 19. 60项场景证据矩阵

保留原 test-case-inventory.tsv 不变。

新增 scenario-evidence-matrix.tsv。

至少包含：

scenario_id
observation_id
test_class
test_method
parameter_case_id
input_description
expected_result_type
expected_reason_or_relation
downstream_call_assertions
tested_commit
jdk_version
raw_xml_path
execution_result
evidence_kind
limitations

原60项编号全部具有明确对应关系。

允许同一测试方法覆盖多个场景，但必须具有可识别的独立断言。

不得将方法级 PASS 自动复制为多个没有实际断言证据的场景 PASS。

如场景包含静态边界检查，明确区分静态与动态证据。

## 20. 固定测试 Commit

完成补充测试源码后：

1. 检查生产源码及 POM 全部保持不变。
2. 提交 R1-CP-01。
3. 推送至既有任务分支。
4. 通过 GitHub 实际回读完整 Commit SHA 和 Tree SHA。
5. 从该固定 Commit 建立干净测试工作区。
6. 核查工作区、索引、未跟踪文件及实际构建输入。
7. 生成 tested-source-manifest.tsv。
8. 绑定所有测试执行、原始 XML、日志及构件至该固定 Commit。

测试证据生成期间不得修改受测源码及构建配置。

测试结束后如修改任何受测源码、测试源码、POM 或构建配置，必须重新固定测试 Commit 并重新执行受影响的验收。

不得使用不可访问的临时 Tree 作为唯一受测对象锚点。

## 21. 实际测试及构建

记录实际 JDK、Maven、操作系统、架构及编码。

JDK17 和 JDK21 分别执行：

```bash
mvn -B -ntp \
  -pl sanitation-modules/sanitation-ingress-core \
  -am \
  -Dmaven.test.skip=false \
  -DskipTests=false \
  test
```

JDK17 既有组件独立回归：

```bash
mvn -B -ntp \
  -pl sanitation-modules/sanitation-common,sanitation-modules/sanitation-http-codec,sanitation-modules/sanitation-auth-core \
  -am \
  -Dmaven.test.skip=false \
  -DskipTests=false \
  test
```

JDK21 Reactor 打包：

```bash
mvn -B -ntp -C \
  package \
  --file pom.xml \
  -Dmaven.test.skip=true
```

每次执行前隔离或清理旧 target 和 Surefire 输出，防止旧 XML 混入。

使用仓库外证据目录保存原始输出。

记录实际命令、退出码、开始及结束时间、测试 Commit、模块测试数量、失败、错误、跳过及实际原始 XML 数量。

区分限定测试次数、额外依赖模块测试次数、累计执行次数及唯一测试方法数量。

Reactor 跳过测试只证明打包结果，不得计入测试 PASS。

不得预先指定补充测试数量或伪造执行结果。

## 22. 依赖及实际构件核查

交付：

- 完整 Effective POM，不得使用摘录替代。
- 实际 dependency tree。
- 实际 sanitation-ingress-core JAR。
- JAR inventory。
- 所有 classfile major version。
- jdeps --multi-release 17 结果。
- 实际构件 SHA-256。

确认 Java 17 classfile major 61。

确认实际 JAR 不包含测试类、嵌入依赖、BOOT-INF 或未经批准的生产组件。

区分直接依赖、传递依赖、测试依赖、构建期注解处理器及运行时依赖。

不得修改 POM 以消除已有继承配置。

## 23. 原始证据交付

生成完整仓库外证据目录及压缩包：

eng-002g-11-r1-evidence.tar.gz

至少包含：

```text
manifest.json
SHA256SUMS
source/
toolchain/
jdk17-ingress/
jdk21-ingress/
jdk17-regression/
jdk21-reactor/
dependencies/
artifacts/
```

保留每次执行的全部原始 Surefire XML 和 Maven 日志。

交付实际 JAR，不以文本 inventory 替代二进制构件。

SHA256SUMS 不包含自身摘要。

在仓库内 raw-evidence-manifest.tsv 记录所有原始文件的相对路径、字节数、SHA-256、执行批次及测试 Commit。

artifact-evidence-index.md 记录压缩包名称、实际大小、SHA-256、交付渠道和访问验证状态。

优先提供负责人可实际下载的文件，再由负责人上传至 ChatGPT。

不能仅提供 /workspace/work/... 临时路径并宣称 ChatGPT 可访问。

不得未经批准创建 Release、修改 CI、上传外部服务或扩大仓库文件白名单。

若无法提供实际可访问交付渠道，暂停并报告，不宣称完整交付 PASS。
