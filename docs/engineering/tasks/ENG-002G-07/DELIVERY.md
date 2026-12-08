# ENG-002G-07 DELIVERY

## CP-000

负责人实施授权见 [TASK](TASK.md) 第 0 节，沿任务固定记录存档，不设新审批编号。正式基线 `c95dfea5605a794c9f9d7bc61792d66a08749cb3`；PR #32 已合并，双父、同树及 18 路径实查。CI #18 是跳测构建，前序 NOT_RUN 快照保留。05 CLOSED，05A/06/06A REVIEW_PENDING。七项结构限批已合入，正式 DEC 与 BLOCK 维持。[范围](implementation-scope.md) · [工具链](evidence/toolchain.txt) · [基线测试](evidence/cp-000-maven.txt)

## CP-FINAL

JDK17 实测 16 个测试方法，46 次执行，0 失败、0 错误、0 跳过。依赖只有 BOM 管理的 JUnit Jupiter 5.12.2（test）。此前历史跳测/未执行状态保持。

| 验收 | 项目 | 提交前状态 | 实际方法及限制 |
|---|---|---|---|
| DEV-01 | 正式 Maven 模块编译 | PASS | clean test 编译 10 个正式类，3 测试类。[证据](evidence/final-maven.txt) |
| DEV-02 | JDK17 实际运行及测试 | PASS | Maven 及所有 XML 证明 Java 17.0.21.1。[证据](evidence/cp-final/summary.txt) |
| DEV-03 | U64 完整数值表示范围及精确往返 | PASS | U64 0 至 2^64−1 与 2^53 边界。[证据](evidence/cp-final/summary.txt) |
| DEV-04 | U64 非法输入及规范化边界 | PASS | 非法输入及内部规范化；非正式 HTTP 拒绝政策。[证据](evidence/cp-final/summary.txt) |
| DEV-05 | 整数克精度与溢出保护 | PASS | 整数克长整型边界、小数和精确千克。[证据](evidence/cp-final/summary.txt) |
| DEV-06 | 时间偏移及瞬时语义 | PASS | UTC、正负偏移、同瞬时和纳秒；JDBC 未运行。[证据](evidence/cp-final/summary.txt) |
| DEV-07 | Base64 二进制无损往返 | PASS | 规范 Base64，二进制/空/8193 B 往返。[证据](evidence/cp-final/summary.txt) |
| DEV-08 | SHA-256 标准黄金向量 | PASS | abc 授权黄金向量及独立二进制样例。[证据](evidence/cp-final/summary.txt) |
| DEV-09 | 原件变异及摘要异常 | PASS | 字节变异、错误摘要及 Base64 摘要反例。[证据](evidence/cp-final/summary.txt) |
| DEV-10 | 原件防御性复制 | PASS | 输入和输出防御复制。[证据](evidence/cp-final/summary.txt) |
| DEV-11A | 基础 DTO 与纯 Java 编解码 | PASS | DTO 片段、缺失值保留和纯 Java 编解码。[证据](evidence/cp-final/summary.txt) |
| DEV-11B | 实际 Jackson 集成及外部线格式，按授权限制记录 | NOT_RUN | 授权仅 test-scope JUnit；实际 Jackson 与 JSON 运行时未执行。[证据](evidence/runtime-boundary.txt) |
| DEV-12 | 三类版本独立表示 | PASS | 三类版本独立且无降级。[证据](evidence/cp-final/summary.txt) |
| DEV-13 | 基础格式校验 | PASS | 内部格式失败与数值溢出；不映射 HTTP 错误。[证据](evidence/cp-final/summary.txt) |
| DEV-14 | 适配器 SPI 及组合测试 | PASS | 测试夹具显式调用适配器，原件稳定。[证据](evidence/cp-final/summary.txt) |
| DEV-15 | 未批准运行时能力保护 | PASS | JDK 依赖扫描、无 Bean/SPI 自动发现和运行接入。[证据](evidence/runtime-boundary.txt) |
| DEV-16 | 受影响模块及 Reactor 回归 | PASS | 受影响三模块 clean test 全通过；全仓 Reactor 未重跑。[证据](evidence/final-maven.txt) |
| DEV-17 | 正式决策、历史证据及 BLOCK 保护 | PASS | 白名单与历史哈希；正式路径、DEC、8 项差异、BLOCK 保持。[证据](evidence/scope-check.txt) |
| DEV-18 | 远端交付及 Draft PR | NOT_RUN | 提交前快照，实际 GitHub 固定回读及 Draft API 核对见远端交付回报。[证据](CHECKPOINT.md#cp-final) |

L1 静态结构范围、L2 纯 Java 编解码通过，真实 JSON 线格式仍待审批。L3 HTTP、L4 认证、L5 事务、L6 终端/设备、L7 生产均 NOT_RUN。
