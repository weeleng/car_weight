# ENG-002G-07 CHECKPOINT

## CP-000

负责人实施授权见 [TASK](TASK.md) 第 0 节，沿任务固定记录存档，不设新审批编号。正式基线 `c95dfea5605a794c9f9d7bc61792d66a08749cb3`；PR #32 已合并，双父、同树及 18 路径实查。CI #18 是跳测构建，前序 NOT_RUN 快照保留。05 CLOSED，05A/06/06A REVIEW_PENDING。七项结构限批已合入，正式 DEC 与 BLOCK 维持。[范围](implementation-scope.md) · [工具链](evidence/toolchain.txt) · [基线测试](evidence/cp-000-maven.txt)

## CP-01

版本、U64、整数克及偏移时间已实现。JDK17 Surefire 32 次执行全通过；内部规范化不决定正式 HTTP 接收规则。[报告](evidence/cp-01/summary.txt)

## CP-02

原件防御复制、规范 Base64、SHA-256 和结构分离已实现。JDK17 Surefire 累计 43 次执行全通过，本阶段新增 11。空和大于 8192 B 的样例用于保证编解码器不固化业务政策。[报告](evidence/cp-02/summary.txt)

## CP-03

DTO 片段、非权威响应结构与未装配 SPI 已实现。JDK17 Surefire 累计 46 次执行全通过，本阶段新增 3。Jackson 实际集成 NOT_RUN。[测试摘要](evidence/cp-03/summary.txt)
