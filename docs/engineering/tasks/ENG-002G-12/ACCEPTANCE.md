# AC-01～24

| 项目 | 条件 | CP-00 状态 |
|---|---|---|
| AC-01 | 固定 Base、分支、白名单、原始授权一致  预检通过，交付时再核 |
| AC-02 | C-05、ACR-002、相关 ADR 及局部 DEC 更新正确  NOT_RUN |
| AC-03 | 实际 JDK17 编译及非跳过单元测试  NOT_RUN |
| AC-04 | Spring 真实 Bean、Mapper、租户拦截及事务管理器装配  NOT_RUN |
| AC-05 | 空白 MySQL 8.4 单库迁移  NOT_RUN |
| AC-06 | 已有 RuoYi 结构隔离 baseline 及迁移  NOT_RUN |
| AC-07 | 错误目标、UUID、端口、历史表、重复迁移及失败停止  NOT_RUN |
| AC-08 | 合法凭据成功，错误、过期、停用及轮换后旧凭据拒绝  NOT_RUN |
| AC-09 | 伪造租户、项目、车辆、来源及歧义授权拒绝  NOT_RUN |
| AC-10 | 可信租户建立、恢复及异常线程复用隔离  NOT_RUN |
| AC-11 | 原件、身份、版本、授权及业务归属不可替换  NOT_RUN |
| AC-12 | 首次原始事件与 Outbox 原子提交  NOT_RUN |
| AC-13 | Outbox 插入失败，原件回滚  NOT_RUN |
| AC-14 | 外部事务拒绝，提交前无可靠成功  NOT_RUN |
| AC-15 | 同身份同原件重复上传  NOT_RUN |
| AC-16 | 同身份不同原件拒绝  NOT_RUN |
| AC-17 | 并发重复只产生一份原件及 Outbox  NOT_RUN |
| AC-18 | Android/PDA 模拟输入共享全局原始身份  NOT_RUN |
| AC-19 | 跨租户全局唯一冲突无数据泄露  NOT_RUN |
| AC-20 | U64 最大值、ASCII 大小写、字节及 UTC 精确往返  NOT_RUN |
| AC-21 | 撤销、轮换、授权版本变化及归属歧义处理  NOT_RUN |
| AC-22 | 数据库不可用、提交未知及 Outbox 缺失时不误报成功  NOT_RUN |
| AC-23 | common、codec、auth、ingress 历史测试及三库工具兼容性  NOT_RUN |
| AC-24 | 证据、检查点、恢复入口、Draft PR 及生产限制完整  NOT_RUN |

## CP-FINAL 实际验收

固定受测提交 `90be2ec3e3bd472ba432f469fc4c383850cbabbd`。结果由 [证据索引](EVIDENCE.md) 链接。

| 项目 | 结果 | 实际证据与限制 |
|---|---|---|
| AC-01 | PASS | 固定 Base、Tree、任务分支、批准记录及累计 72 路径核对。 |
| AC-02 | PASS | C-05、ACR-002、限定 ADR 与部分 DEC 归档。未批准部分保留。 |
| AC-03 | PASS | JDK17 Server 定向构建及 18 项非跳过测试。 |
| AC-04 | PASS | Server 隔离上下文中实际 Spring Bean、Mapper、租户拦截器及事务管理器。 |
| AC-05 | 复验 PASS，首次 FAIL 保留 | 独立 A2 空库 V0001/V0002、validate、重复迁移。原 A 保留现场。 |
| AC-06 | PASS | 固定 RuoYi 初始化、B 显式 baseline 0、迁移、validate、原有结构及重复检查。 |
| AC-07 | PASS | 错误目标、端口、UUID、账号、标识及历史表拒绝，实际权限失败与残留防护。 |
| AC-08 | PASS | 运行账号、真实 MyBatis 与 MySQL 验证合法、无效、禁用、过期、轮换。 |
| AC-09 | PASS | 伪造租户、项目、车辆、来源及歧义授权拒绝。 |
| AC-10 | PASS | 租户建立、异常后恢复、并发任务结束后线程上下文清理。 |
| AC-11 | PASS | 可信交接持有不可变原件、身份、版本、授权归属与时间投影。合成规则验证绑定。 |
| AC-12 | PASS | 原件和 Outbox 实际同事务提交。 |
| AC-13 | PASS | 真实 Outbox 唯一约束失败使原件回滚。 |
| AC-14 | PASS | 外部事务拒绝；数据库提交前无成功结果。 |
| AC-15 | PASS | 同身份同字节的重传核对完整原件与 Outbox。 |
| AC-16 | PASS | 同身份不同字节拒绝。 |
| AC-17 | PASS | 实际两线程并发，同一身份只有一份原件与 Outbox。 |
| AC-18 | PASS，模拟输入 | Android/PDA 模拟通过；未执行实机验收。 |
| AC-19 | PASS | 跨租户同键不产生第二份记录，公共结果只返回拒绝。 |
| AC-20 | PASS，正式解析待证 | 实际 MySQL 与 JDBC 验证 U64、ASCII 大小写、原始字节及 UTC 毫秒与 NULL。FIX-04B 为 BLOCKED_BY_PROTOCOL_EVIDENCE；合成时间不作为正式设备解析证据。 |
| AC-21 | PASS | 实际撤销、轮换、授权版本变更及歧义；事务内锁定复核。 |
| AC-22 | PASS，故障类别分开记录 | 真实 MySQL 会话断开与缺失 Outbox 拒绝。真实提交后模拟响应丢失，续次确认重复成功。 |
| AC-23 | PASS | JDK17 四组件 109 项通过；历史工具 JDK21/Maven 3.9.12 的 45 项脚本检查及 12 项 JUnit 通过。原缺夹具的试跑失败保留。后续三库定位 HISTORICAL_VALIDATION_ONLY。 |
| AC-24 | 交付核查 | 远端证据已核实，固定提交及恢复入口见交付记录。Draft PR 及实际远端状态由交付命令和最终报告确认。 |
