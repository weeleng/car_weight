# 测试场景与覆盖

测试类和方法以 CP-05 原始 XML 为准。场景数、补充检查数与 JUnit 执行数独立统计。

| 场景 | 执行或检查方法 |
|---|---|
| T01～08 | IdentityCredentialTest.identityValuesAreRequiredAndSeparate，逐类验证有效值与缺失，跨类型不相等 |
| T09～15 | IdentityCredentialTest.credentialCopiesRedactsAndCloses，验证私有副本、失败消息及关闭后的访问 |
| T16、T60 | BoundaryTest.trustedStateIsFinalAndContainsNoCredential，检查不可变字段及无凭据成员 |
| T17～26 | AuthenticationTest 两个结果测试，成功、三结果分支及异常/空/冲突逐项断言 |
| T27～30 | AuthenticationTest.successOnlyWithinTheVerifiedInterval 与不完整结果测试 |
| T31～35 | AuthorizationTest.exactScopeAndAllTimeBoundaries |
| T36～37、T41～42 | AuthorizationTest.rejectsAbsentExpiredOrUnmatchedSubjectsBeforeVerifier；完整作用域不一致另由 exactScopeAndAllTimeBoundaries 覆盖 |
| T38～40、T62～63 | AuthorizationTest.verifierFailureOrIncompleteDataDoesNotGrantAccess |
| T43～46、T55～58 | AuthorizationTest.exactScopeAndAllTimeBoundaries 对终端、租户、资源及操作逐个替换 |
| T47～53 | AuthenticationTest 和 AuthorizationTest 的构造与类型检查，以及 BoundaryTest 的公开工厂检查 |
| T54、T59 | 生产源码/构件检查，所有验证器由构造注入，授权对象及作用域显式传递 |
| T61 | AuthenticationTest.declinesRejectsExceptionsAndInconsistentOutcomes |
| T64 | AuthorizationTest.rechecksClockAfterVerification 和 BoundaryTest.authenticationDoesNotGrantIfVerifierReturnsAtExpiry |
| AUTH-X01～04 | 反射构造/工厂、类型隔离、生产源码与装配检查 |
| AUTH-X05～07 | AuthorizationTest.rechecksClockAfterVerification 及 exactScopeAndAllTimeBoundaries |
| AUTH-X08 | CP-06 生产 JAR 清单验证 |

反射只读检查的结论限 Java 公开 API 可见性。所有凭据和验证器均为合成测试输入。
