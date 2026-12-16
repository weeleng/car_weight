# ENG-002G-13 单库后端称重闭环

固定业务目标 master-jdk17，Base fc7ef1ba8c43c657d6bee22184cd6600e70cc99a，Tree 16f1298eb118940ae4a24db8d4331af8b063c2a2，任务分支 engineering/eng-002g-13-weighing。
证据初始提交 25175e6d01838fcdb34877b9555d0a11fc9bce0b，Tree 4423d185d07f7e1e1ca733a71d16f29afba377de。规则提交 ebf8938985b9db119ce992b08b6603b423533480。

仅实施 CP-00～04。在单库中复用可靠接入，建立厂商无关模型、MOBA 隔离测试适配、V0003、可靠 Relay 与 RabbitMQ 消费、同事务业务记录及 Outbox、四项只读管理 API。业务 Outbox 仅持久化。本次不启用生产接入、计费、调度或 CP-05。交付只创建 Draft PR。

批准、附件与补充约束见 [授权](owner-approvals.md)。精确范围见 [白名单](implementation-whitelist.md)。测试及历史回归见 [验收](ACCEPTANCE.md)。

## 强制停止条件

- STOP-01 正式基线漂移
- STOP-02 固定规则或负责人授权缺失、冲突
- STOP-03 需要白名单外文件变更
- STOP-04 固定样本摘要不一致
- STOP-05 隔离MySQL或RabbitMQ不可用
- STOP-06 历史迁移文件发生变化
- STOP-07 绕过认证或来源授权
- STOP-08 原件完整性或事件身份被破坏
- STOP-09 原件与INGEST Outbox原子性失败
- STOP-10 BUSINESS事务原子性失败
- STOP-11 重复消费产生重复业务
- STOP-12 固定测试epoch进入生产配置
- STOP-13 跨租户或项目越权
- STOP-14 JDK17实际测试失败
- STOP-15 引入未批准依赖或模块
- STOP-16 扩展至计费、调度或正式协议冻结
- STOP-17 固定证据不可恢复
- STOP-18 未经批准进入CP-05


## FRONTEND CP-05

BACKEND 已获负责人带限制验收，PR #44 合并提交为 `f2f9d12a3cf72e294198136a87d1e42aa6bcaf96`，第一父 `fc7ef1ba8c43c657d6bee22184cd6600e70cc99a`，第二父及原固定受测提交 `b7e957dac9049209d4c4775f064c7ab8838adb16`。历史审核 32 PASS、6 PASS_WITH_LIMITATIONS，LIM-01～12 保留。GitHub Actions Run 49499580896、Job 152386352000 的历史结论为 success。

FE-PLAN-01 采用固定官方 Vue3 Element Plus 管理端及 Monorepo，保护历史 MES。FE-PLAN-02 复用真实 RuoYi 登录、Token、角色、菜单和隔离项目授权。FE-PLAN-03 使用固定官方导入集和有限业务白名单。FE-PLAN-04～05 确认行业按需纳入、MES 和 ERP 不启用、环卫使用 sanitation-modules 并优先复用公共设施。FE-PLAN-06 按已启用后端、必要功能及依赖闭包确定官方导入。最终业主批准业务白名单为 954 条。

CP-05A 已完成 RC-01～12。CP-05B 保留原 FE-STOP-06 与原失败实例，按补充批准导入固定基础结构后显式 baseline 0，DB-RC-01～12 通过。CP-05C～D 完成称重页面、隔离真实前端和权限闭环。CP-05E 仅办理证据、工程文档及 Draft PR。负责人和 ChatGPT 的实际审核边界与限制见 [验收](ACCEPTANCE.md) 和 [批准](owner-approvals.md)。
