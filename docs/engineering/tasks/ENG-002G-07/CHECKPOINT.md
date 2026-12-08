# ENG-002G-07 CHECKPOINT

## CP-000

负责人实施授权见 [TASK](TASK.md) 第 0 节，沿任务固定记录存档，不设新审批编号。正式基线 `c95dfea5605a794c9f9d7bc61792d66a08749cb3`；PR #32 已合并，双父、同树及 18 路径实查。CI #18 是跳测构建，前序 NOT_RUN 快照保留。05 CLOSED，05A/06/06A REVIEW_PENDING。七项结构限批已合入，正式 DEC 与 BLOCK 维持。[范围](implementation-scope.md) · [工具链](evidence/toolchain.txt) · [基线测试](evidence/cp-000-maven.txt)

## CP-01

版本、U64、整数克及偏移时间已实现。JDK17 Surefire 32 次执行全通过；内部规范化不决定正式 HTTP 接收规则。[报告](evidence/cp-01/summary.txt)

## CP-02

原件防御复制、规范 Base64、SHA-256 和结构分离已实现。JDK17 Surefire 累计 43 次执行全通过，本阶段新增 11。空和大于 8192 B 的样例用于保证编解码器不固化业务政策。[报告](evidence/cp-02/summary.txt)

## CP-03

DTO 片段、非权威响应结构与未装配 SPI 已实现。JDK17 Surefire 累计 46 次执行全通过，本阶段新增 3。Jackson 实际集成 NOT_RUN。[测试摘要](evidence/cp-03/summary.txt)

## CP-FINAL

**REVIEW_PENDING**。正式远端目标为 `c95dfea5605a794c9f9d7bc61792d66a08749cb3`，任务分支 `engineering/eng-002g-07-http-foundation`。远端链 CP-000 `f2dba21497f6cd1a0f2a67b763fd50133a16c51e`、CP-01 `33e5de302f81b440a81228701547807a117f4734`、CP-02 `d1b38077719569a38f7a9f715b5ee20e449b49d3`、CP-03 `f6be8e01e585460de579d8d62d1e3bdde49d07b9`。CP-FINAL 从实际 Draft PR 定位；CLI 凭据失效后的本地工作提交与远端提交 ID 不同，文件树逐字节一致。恢复先验证远端 HEAD 和基线，另取已核实检出保护本地镜像，不覆盖已有工作。

[交付及验收](DELIVERY.md#cp-final) · [运行命令](evidence/execution.md) · [正式授权](TASK.md) · [既有双会话模板](../ENG-002G-05/chatgpt-recovery-handoff.md)。等待主控独立审核。
