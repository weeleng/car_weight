# JSON-AC-01～16

每行统一关联 [最终实际命令/退出码](evidence/cp-final/execution.txt)、[JUnit XML 所在目录及统计](evidence/cp-final/suite-counts.txt)、[Maven 日志](evidence/cp-final/maven.log) 和 [SHA-256](SHA256SUMS)。以 CP-FINAL 内容提交核查为恢复点。

| 验收项 | 结果 | 方法或检查 | 未覆盖范围 |
|---|---|---|---|
| JSON-AC-01 | PASS | 4 模块 clean test、release 17、Surefire XML | 全仓及运行链 |
| JSON-AC-02 | PASS | dependency:tree、effective POM、jdeps | 外部客户端运行环境 |
| JSON-AC-03 | PASS | ScalarCodecTest.canonicalUnsigned64 | 业务发行 |
| JSON-AC-04 | PASS | ScalarCodecTest.canonicalUnsigned64 | 身份语义 |
| JSON-AC-05 | PASS | ScalarCodecTest.exactIntegerGrams | 业务范围、JS 兼容 |
| JSON-AC-06 | PASS | ScalarCodecTest.offsetInstantAndNanoseconds | 数据库映射 |
| JSON-AC-07 | PASS | OriginalCodecTest.independentGoldenBytesAndDigests、rejectsNoncanonicalBase64AndDigests、historicalCandidateCapacityIsNotHardCoded | 业务容量 |
| JSON-AC-08 | PASS | OriginalCodecTest.independentGoldenBytesAndDigests、originalIsIndependentOfJsonProjectionAndSupplement、rejectsNoncanonicalBase64AndDigests | 签名、权威保全 |
| JSON-AC-09 | PASS | StrictCodecTest.distinguishesMissingNullValidAndInvalid | 全业务 DTO |
| JSON-AC-10 | PASS | StrictCodecTest.rejectsDuplicateFieldsTrailingTokensAndLenientSyntax、rejectsMalformedAndNonUtf8Input、rejectsUnapprovedTypesAndDoesNotExposeSensitiveInput、retainsJacksonReadConstraints | HTTP 传输及端点资源预算 |
| JSON-AC-11 | PASS | StrictCodecTest.versionsAreIndependentAndNeverInferred、distinguishesMissingNullValidAndInvalid | 实际支持集合及协商 |
| JSON-AC-12 | PASS | ScalarCodecTest.plainMapperMaintainsItsOwnBehavior、框架源码对照 | Spring 容器验收 |
| JSON-AC-13 | PASS | sanitation-common 三套测试共 46 次，XML 逐套核对 | 更早阶段及实际系统 |
| JSON-AC-14 | PASS | dependency:tree、jdeps、Git 路径范围 | 部署 |
| JSON-AC-15 | PASS | 三套新测试，[局部复验](DEV-11B-revalidation.md) | 正式 HTTP |
| JSON-AC-16 | NOT_RUN（提交前快照） | 需提交后回读固定 SHA 并核对 Draft PR | 主控独立审核 |
