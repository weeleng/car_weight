# DELIVERY

## CP-000

从授权基线 0491d4dd1cf0aea9fb6c9d1a3e658b2b432e9c14 初始化。下一步 CP-01，远端回读后执行。

[授权](TASK.md) · [合并核查](PR33-post-merge-verification.md) · [执行记录](evidence/cp-000/environment.txt)

## CP-01

基础类型及独立 Mapper 已通过真实 Jackson 测试。下一步 CP-02。

[执行记录](evidence/cp-01/execution.txt) · [Maven 日志](evidence/cp-01/maven.log)。父检查点 c0e005f4c9693810fe6df3d060271364d1731d07。

## CP-02

规范 Base64、原件摘要及独立黄金向量实测通过。下一步 CP-03。

[执行记录](evidence/cp-02/execution.txt) · [Maven 日志](evidence/cp-02/maven.log)。父检查点 b9bf426b7f64adc08b5ad402369c5fd059395c4d。

## CP-03

独立版本、严格 UTF-8/JSON、null 与缺失、安全异常和 Mapper 隔离已实测。下一步 CP-FINAL。

[执行记录](evidence/cp-03/execution.txt) · [Maven 日志](evidence/cp-03/maven.log)。父检查点 1d80f3e717b76cde6bcf7a59ea5365b5918ee16b。

[最终验收矩阵](acceptance-matrix.md) · [限定复验](DEV-11B-revalidation.md) · [校验清单](SHA256SUMS)

## CP-FINAL

REVIEW_PENDING。历史状态保持。验收矩阵记录提交前快照；固定回读和 Draft PR 在提交后核实。,

[执行记录](evidence/cp-final/execution.txt) · [Maven 日志](evidence/cp-final/maven.log)。父检查点 47d214a59463080c94987da64cd36fc3bdb2368f。
