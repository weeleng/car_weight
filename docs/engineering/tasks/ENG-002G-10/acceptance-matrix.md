# AUTH-B01～12 验收矩阵

| 编号 | 结果 | 证据 |
|---|---|---|
| AUTH-B01 | PASS | [开工核查](evidence/preflight.txt)、[授权](TASK.md) |
| AUTH-B02 | PASS | [JDK21 隔离](evidence/cp-05-jdk21/execution.txt)及[跳测 Reactor 打包](evidence/cp-05-default/execution.txt) |
| AUTH-B03 | PASS | [实际 JDK17](evidence/cp-05-jdk17/execution.txt) |
| AUTH-B04 | PASS | [全部 production class major 61](evidence/cp-06/jar-contents.txt) |
| AUTH-B05 | PASS | [生效 POM 摘录](evidence/cp-06/effective-pom-excerpt.txt) |
| AUTH-B06 | PASS | [完整依赖树](evidence/cp-06/dependency-tree.txt) |
| AUTH-B07 | PASS | [jdeps](evidence/cp-06/jdeps.txt) 与保护范围 |
| AUTH-B08 | PASS | [既有 common 回归](evidence/cp-06/suite-counts.txt) |
| AUTH-B09 | PASS | [既有 http-codec 回归](evidence/cp-06/suite-counts.txt) |
| AUTH-B10 | PASS | [构件及装配隔离核查](evidence/cp-06/jar-contents.txt)；实际生产装配 NOT_RUN |
| AUTH-B11 | PASS | [核查命令](evidence/cp-06/commands.txt)，提交前白名单与 git diff --check |
| AUTH-B12 | NOT_RUN（提交前快照） | [检查点](CHECKPOINT.md)与[恢复入口](chatgpt-recovery-handoff.md)已生成，CP-FINAL 和 Draft PR 需实际回读 |

[64项场景与8项补充检查](scenario-verification.md)。实际测试执行数以 XML 为准。
