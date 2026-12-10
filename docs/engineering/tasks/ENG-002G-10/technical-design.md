# 限定基础组件设计

## 24 个职责

- TerminalId、TenantRef、ResourceRef、ActionRef、CredentialRef、AuthorizationVersion 各为独立不可变值。采用非空且非空白的字符串承载；保留原值。CredentialRef 仅接受由集成方提供的非秘密引用。
- UntrustedCredential 拥有非空字节副本，复制读取，由使用方关闭并清理其取得的副本。关闭清理持有数组，Java 堆无法保证清理所有外部副本。可信对象不保留凭据。
- CredentialVerifier 和 CredentialVerification 表达外部 SPI 的判断数据。TerminalAuthenticator 使用注入的 Clock 复核验证后的主体、租户、非秘密引用、认证时间和截止时间。AuthenticatedTerminal 是包内构造的不可变主体。AuthenticationResult 封闭，AuthenticationSuccess 包内构造，AuthenticationRejected 与 AuthenticationUnavailable 无主体。
- AuthorizationRequest 表达期望的终端、租户、资源和操作。IngressAuthorizationVerifier 与 AuthorizationVerification 仅提供验证数据。IngressAuthorizer 对照认证主体和请求，复查验证后时间及完整作用域。TrustedIngressContext 绑定认证主体、确切请求、授权版本和截止时间。AuthorizationResult 封闭；AuthorizationGranted 包内构造，AuthorizationDenied 和 AuthorizationUnavailable 无上下文。

## AUTH-FIX-01～04

1. 协调器、可信主体、上下文与成功包装同属 `cn.iocoder.yudao.module.sanitation.auth.core`，可信构造保持包级；跨包检查采用反射可见性及类型断言。
2. SPI 和协调器装配是受信任组合根责任。生产装配不在本任务范围。反射、恶意同 JVM 代码、错误装配不受此包访问控制保证。
3. 原始验证数据可描述坏结果，协调器拒绝不完整、冲突、过期或异常结果。错误返回有限固定类别，异常详情不跨边界。
4. 授权开始及验证返回后读取 Clock。当前等于截止即失效。权限使用时再次核对钟值和完整作用域，授权截止不得超过认证截止。无线程隐式状态。

## 验证映射

T01～16 对应身份及凭据验证；T17～30、T61 对应认证核查；T31～46、T62～64 对应授权和时间复查；T47～60 及 AUTH-X01～08 对应构造、装配、上下文隔离和构件检查。逐项实际证据随 CP-05 保存。生产依赖限 Java SE，JUnit 使用既有 BOM 的 test scope。既有模块仅回归。机制选型、凭据发行及生命周期策略、实际租户绑定与数据库事务、回执、设备释放和运行装配保持待审批或未执行。
