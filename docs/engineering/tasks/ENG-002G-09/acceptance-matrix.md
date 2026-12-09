# ID-AC-01～19 验收矩阵

被测源码树见 [tree](evidence/cp-final/tested-tree.txt)，JDK17/Maven 命令与退出码见 [执行记录](evidence/cp-final/execution.txt)，原始 XML 与 [套件统计](evidence/cp-final/suite-counts.txt)，完整性见 [SHA256SUMS](SHA256SUMS)。

| ID | 结果 | 证据与范围 |
|---|---|---|
| ID-AC-01 | PASS | 三份原文、远端基线、白名单；仅批准限定基础组件 |
| ID-AC-02 | PASS | SourceEventIdTest.validatesBothIdentifierFieldsWithoutNormalizing；issuer 本地校验 |
| ID-AC-03 | PASS | 同方法；deviceUid 本地校验 |
| ID-AC-04 | PASS | SourceEventIdTest.acceptsFullUnsignedRepresentation、SourceEventIdentityCodecTest；表示边界 |
| ID-AC-05 | PASS | SourceEventIdTest.usesAllFourFieldsAndAvoidsDelimiterAmbiguity；值相等性 |
| ID-AC-06 | PASS | 同方法及字符检查；无正式数据库键 |
| ID-AC-07 | PASS | SourceEventOriginalTest.retainsImmutableOriginalAndAcceptsEmptyRepresentation；防御性复制 |
| ID-AC-08 | PASS | SourceEventComparatorTest.comparesIdentityThenActualBytes；同身份同原件 |
| ID-AC-09 | PASS | 同方法；同身份异原件 |
| ID-AC-10 | PASS | 同方法；异身份同原件 |
| ID-AC-11 | PASS | SourceEventOriginalTest.rejectsMissingComponentsAndWrongDigest、比较器源码调用 OriginalBytes.equals（Arrays.equals）、comparesIdentityThenActualBytes 与 syntheticEqualDigestDoesNotMakeDifferentBytesEqual。模拟不代表真实 SHA-256 碰撞 |
| ID-AC-12 | PASS | SourceEventCrossTerminalTest.syntheticTerminalProjectionAndSupplementDoNotChangeSourceRelations；片段隔离 |
| ID-AC-13 | PASS | 同方法，合成 Android/PDA，不涉及真实终端 |
| ID-AC-14 | PASS | SourceEventIdentityCodecTest.writesCanonicalFieldOrderAndLeavesOrdinaryMapperAlone；局部 JSON |
| ID-AC-15 | PASS | SourceEventIdentityCodecTest.rejectsInvalidFieldsAndDoesNotExposeInput 与原 StrictCodecTest；解析边界 |
| ID-AC-16 | PASS | SourceEventComparatorTest.repeatedParallelComparisonsShareNoMutableState；进程内比较 |
| ID-AC-17 | PASS | 六套原 JUnit XML，60 次实际执行 |
| ID-AC-18 | PASS | dependency:tree、jdeps、Git 白名单；限模块依赖 |
| ID-AC-19 | NOT_RUN（提交前快照） | 推送后核对固定提交、证据和 Draft PR |
