# 进度

- STOP-03 由 A～D 正文转交解除，平台元数据 UNKNOWN、字节级一致性 NOT_VERIFIED。
- 原 70 条路径通过逐条核查。任务持久化规则要求两条遗漏文件，原暂停为 STOP-05。
- 工程主控独立核查规则 Blob 01fdc2b3d848a0d0ba4c873d32dbaeb4165c11b2。负责人批准 W08-12、13，72 路径复查通过，解除该特定冲突。
- CP-00 初始化，后续记录实际实现与验收。

## 2026-12-14 CP-01 恢复

原云端 Docker 存储不足的历史失败保留。此前本地环境预检 PASS，ChatGPT 远端基线及授权独立核查 PASS。本轮 Codex 复算本地预检证据，核对沙箱拒绝写入，并重新通过实际 SQL 验证两个本地隔离实例。原特定 STOP-07 暂停事件 RESOLVED，任务为 IMPLEMENTATION_IN_PROGRESS。正式 Flyway 和业务验收按实测另行记录。

### CP-01 STOP-09

CP-01 在场景 A 首次实际 Flyway migrate 时暂停。四个错误目标检查分别以退出码 2 拒绝，检查后 A 仍为空。正式 migrate 返回 1，Runner 报告 FlywaySqlException。A 保留两张 V0001 业务表和空的 Flyway 历史表，B 保持空库。只读诊断定位到 Flyway 对历史表执行的 FOR UPDATE 语句失败，且迁移账号出现 ER_TABLEACCESS_DENIED_ERROR。未在失败实例重试、修复、授权或清理。保留本地实现 WIP，待核查历史表锁所需最小权限和新的隔离实例复验方案。

### 2026-12-14 STOP-09 限定恢复核查与 STOP-03

恢复前固定锚点、审核包及原始证据摘要、41 路径完整差异和 35 项工作区快照内容均匹配。A、B 只读复核通过。STOP-09 新批准已追加，初次 AC-05 FAIL 保留，尚无根因复验或 A2 结果。

本次进入 FIX-04 契约核查时触发 STOP-03。C-02 给出 UTC 毫秒语义，但固定的 OriginalPayload 和 SourceEventOriginal 只承载不透明原件及摘要。IngressInput 没有事件时间，TerminalJsonCodec 没有事件时间解析。EventMetadata.observedAt 是可空内部投影，现有批准未规定其可信来源或与原件的约束。ADR-013 的帧字段偏移仍待确认。需核实适用的已批准解析契约，或由负责人批准本任务内的可信内部时间输入、原件绑定及缺失处理。当前保持暂停，未修改应用、测试、迁移或脚本，未创建 A2。

### CP-01 时间内部契约限定恢复

固定 GitHub 分支和提交树、审核包外层 34 项、原始 8 项和 41 路径变更范围复核通过。审核快照 35 项中 30 项与工作区逐字节一致，其余仅为四份上轮追加的任务记录和刷新后的摘要。最新负责人批准解除原设备时间内部契约 STOP-03，通用停止条件保持。FIX-04B 缺少获批的设备字节解析规则及配套测试向量，登记 BLOCKED_BY_PROTOCOL_EVIDENCE，按批准以显式不可用继续，保留 AC-20 原验收要求与首次 AC-05 FAIL。

### CP-01 复验

A2 空库与 B 的 RuoYi 结构迁移实际通过。A2 初次 2 条版本迁移，B 显式 baseline 0 后 2 条，两个实例复验 validate 与重复迁移均通过。独立权限负向夹具实际取得 42000/1142，佐证锁定读取权限不足。原 A 的 Java 异常逐语句关联不可恢复，A 初次 FAIL 与现场均保留。独立目录夹具验证了失败历史、缺表、错误结构及冲突历史的拒绝。

真实 JDK17 定向验证 9 项通过。包括六项终端与内部时间交接测试，其中一项使用实际 MySQL 8.4.13、运行账号、MyBatis 和 RuoYi 租户拦截器，以及三项 Runner 安全输入测试。真实库同时验证 U64 最大值、ASCII 和字节精确性、UTC 毫秒和 NULL 值。正式设备时间解析仍为 BLOCKED_BY_PROTOCOL_EVIDENCE。正式事务、并发、完整 Spring 装配及历史三库 AC-23 由后续检查点验证。

## CP-02 可靠接入及本地事务

CP-01 已推送，固定提交 f829bd4fef4aea527f22c5a1be124ebc2c898e35。CP-02 实际完成可信交接、过期及轮换身份复核、来源与归属验证、同一 MySQL 本地事务及租户约束。真实 Spring、MyBatis 及 MySQL 集成 7 项通过。另有同次 JDK17 定向单元及认证 11 项通过，其中包含一项独立 MySQL 终端校验。基础 common、codec、auth、ingress 109 项通过。历史工具在固定 JDK21、Maven 3.9.12 通过 45 项脚本检查与 12 项 JUnit。本次 AC-23 实际通过，历史三库后续定位 HISTORICAL_VALIDATION_ONLY。

首轮回滚注错未命中，原因是 MyBatis 默认分配 ID 与 MySQL AUTO_INCREMENT 设计不一致，另有单元测试在普通沙箱遇到 Mockito 附加限制。保留失败证据。显式采用数据库生成 ID，夹具查询实时自增值，随后实际数据库 Outbox 唯一冲突触发原件回滚。需保留真实 MySQL 连接断开与模拟提交响应丢失的证据区别。

## CP-FINAL

固定受测 CP-02 `90be2ec3e3bd472ba432f469fc4c383850cbabbd` 上的 JDK17 复验 18 项通过，零跳过。历史三库完成本次 AC-23，后续定位 HISTORICAL_VALIDATION_ONLY。私有证据已归档，交付停在 REVIEW_PENDING 等待独立审核和负责人验收。FIX-04B 维持 BLOCKED_BY_PROTOCOL_EVIDENCE。原 A 首次 FAIL 及 STOP/BLOCK 通用条件继续保留。
