# 后端验收矩阵

## 原验收要求
- BE-AC-01 固定基线及样本摘要一致；证据：输入清单；状态 PASS。 固定 Git 对象、Tree、远端和两份原样本摘要均复算一致（input-manifest.json）。
- BE-AC-02 V0001、V0002字节不变；证据：SHA-256；状态 PASS。 V0001 和 V0002 逐字节与固定 Base 相等（input-manifest.json）。
- BE-AC-03 V0003隔离迁移成功；证据：MySQL迁移记录；状态 PASS。 两个隔离库各成功应用 3 条迁移，validate 成功，重复执行应用 0 条（migration-report.md）。
- BE-AC-04 RuoYi公共字段符合规范；证据：Schema查询；状态 PASS。 真实 information_schema 核对 4 张 InnoDB 业务表及公共字段（schema-verification.json）。
- BE-AC-05 全局事件唯一键保持；证据：唯一约束测试；状态 PASS。 真实跨租户 INSERT 被全局事件唯一键拒绝，SQLState 23000、MySQL 1062（schema-verification.json）。
- BE-AC-06 样本A完整原件保存；证据：字节比对；状态 PASS。 A 实际 747 字节，数据库与固定 Git 原件 SHA-256 相等（sample-verification.json）。
- BE-AC-07 样本B完整前缀保存；证据：字节比对；状态 PASS。 B 实际 516 字节，前缀 B88C; 和末尾 LF 均保留（sample-verification.json）。
- BE-AC-08 Token及SourceGrant验证；证据：集成测试；状态 PASS。 真实 Token、跨设备拒绝及禁用、过期来源授权实际断言通过（security-verification.json）。
- BE-AC-09 未授权设备拒绝；证据：负向测试；状态 PASS。 未知 ScaleId、无效 Token、跨源绑定及伪造租户、项目、车辆验证通过（security-verification.json）。
- BE-AC-10 隔离接入默认关闭；证据：启动及路由测试；状态 PASS。 Spring 默认关闭入口，prod 或 production 与隔离 profile 同时设置仍无入口 Bean（MobaTestIngressServiceTest）。
- BE-AC-11 多事件报文明确拒绝；证据：负向测试；状态 PASS。 多事件、重复键及尾随内容被解析器拒绝（MobaEnvelopeParserTest）。
- BE-AC-12 两个样本重量转换正确；证据：精确数值断言；状态 PASS。 真实落库净重 60.000 与 0.000 kg（query-verification.json）。
- BE-AC-13 RFID信息正确保留；证据：投影断言；状态 PASS。 A 的 RFID 字节与投影一致，桶责任主体和净重为空（business-transaction-verification.json）。
- BE-AC-14 无RFID记录正常保留；证据：投影断言；状态 PASS。 B 无明细，主记录和完整原件仍保存（business-transaction-verification.json）。
- BE-AC-15 未知时区不伪造UTC；证据：时间字段断言；状态 PASS。 未知时区对应 NULL 设备时间，时间质量保留（query-verification.json）。
- BE-AC-16 未知厂商状态不认定有效计量；证据：状态断言；状态 PASS。 两个固定样本均为 UNVERIFIED，CONFIRMED 计数 0（query-verification.json）。
- BE-AC-17 单桶称重模型通过；证据：人工测试向量；状态 PASS。 单桶模型和整克转换通过合成向量（StandardWeighingEventTest）。
- BE-AC-18 双桶独立称重模型通过；证据：人工测试向量；状态 PASS。 双桶独立明细通过合成向量（StandardWeighingEventTest）。
- BE-AC-19 双桶合计不虚构单桶重量；证据：人工测试向量；状态 PASS。 合计模式拒绝虚构的逐桶重量（StandardWeighingEventTest）。
- BE-AC-20 重复上传不重复持久化；证据：MySQL集成测试；状态 PASS。 同一固定原件重复上传返回 DUPLICATE_COMMITTED，最终各仅一条（ingest-verification.json）。
- BE-AC-21 同身份不同原件拒绝；证据：冲突测试；状态 PASS。 同一事件身份修改原件字节被拒绝（SanitationWeighingIntegrationTest）。
- BE-AC-22 Relay并发领取安全；证据：并发测试；状态 PASS。 真实 MySQL 并发领取分配不同记录（relay-verification.json）。
- BE-AC-23 Relay领取过期恢复；证据：故障注入；状态 PASS。 租约过期后重新领取并实际送达（relay-verification.json）。
- BE-AC-24 Confirm丢失恢复；证据：故障注入；状态 PASS。 真实发布后模拟 Confirm 响应丢失，重投并收敛（relay-verification.json）。
- BE-AC-25 不可路由消息正确处理；证据：RabbitMQ测试；状态 PASS。 实际不可路由返回使发布无法标记成功（relay-verification.json）。
- BE-AC-26 旧领取者更新被拒绝；证据：并发测试；状态 PASS。 旧 claim_token 条件更新影响 0 行（relay-verification.json）。
- BE-AC-27 重复消费不重复生成称重；证据：重投测试；状态 PASS。 真实 RabbitMQ 重投后两条原件仍仅对应两条称重记录（relay-verification.json）。
- BE-AC-28 并发消费幂等；证据：并发测试；状态 PASS。 两个并发消费提交同一事件，真实 Inbox 唯一约束幂等（SanitationWeighingIntegrationTest）。
- BE-AC-29 BUSINESS事务失败整体回滚；证据：MySQL故障注入；状态 PASS。 真实 Business Outbox 唯一冲突，业务主记录及 Inbox 整体回滚（business-transaction-verification.json）。
- BE-AC-30 提交后重投一致性；证据：故障恢复测试；状态 PASS。 真实发布发生业务提交后再投递，原有业务记录保持一致（relay-verification.json）。
- BE-AC-31 永久解析失败持久化；证据：拒绝记录；状态 PASS。 确定性 malformed 原件形成可追溯拒绝记录，未形成称重（business-transaction-verification.json）。
- BE-AC-32 租户缺失或不一致拒绝；证据：安全测试；状态 PASS。 缺失和不一致 MQ 租户均实际死信，跨租户查询拒绝（relay-verification.json）。
- BE-AC-33 查询租户及项目隔离；证据：安全集成测试；状态 PASS。 七组隔离身份经过 RuoYi 方法权限及真实 SQL 范围验证（security-verification.json）。
- BE-AC-34 原件追溯及独立权限；证据：权限测试；状态 PASS。 Base64 原件及摘要精确，项目、租户和独立原件权限实际拒绝（query-verification.json）。
- BE-AC-35 统计不重复累计主明细；证据：SQL及API断言；状态 PASS。 事务内增加第二条详情，统计仍为两条、60.000 kg（SanitationWeighingSecurityTest）。
- BE-AC-36 不生成自动计费结果；证据：业务范围核查；状态 PASS。 实际 BUSINESS Outbox 只有待发布 WEIGHING_RECORDED，业务库表及交付范围核对未引入自动计费（business-transaction-verification.json）。
- BE-AC-37 JDK17实际测试通过；证据：JUnit XML及日志；状态 PASS。 JDK17 固定提交 139 项，0 失败、0 跳过，44 份 JUnit XML（archive-manifest.json）。
- BE-AC-38 ENG-002G-12必要回归通过；证据：历史回归证据；状态 PASS。 G12 核心及真实隔离回归 119 项通过，兼容 Runner 仅应用 V0001、V0002（regression-report.md）。

## 实施验收边界

固定受测提交 `49ff337cf37fd50aaa19a5bd51630df3b5d5ecec`。上述 PASS 为 Codex 在授权隔离目标执行所得，待 ChatGPT 独立审核和负责人验收。管理端验证使用 Spring MVC、RuoYi 方法级权限、获批测试身份及真实 MySQL。OAuth2 登录签发、线上路由、实际设备、跨网部署、RabbitMQ 多节点故障转移均为 NOT_RUN。Confirm 响应丢失采用真实已确认发布后模拟丢失。首次权限测试源码编译失败已归档，修正后实际通过。

[固定私有证据](https://github.com/weeleng/car_weight_evidence/tree/bf9ffd30a5bd4d4cbf557f9569c3a494a64f8765/evidence/ENG-002G-13/backend)

## FRONTEND CP-05A

| 验收 | 本检查点实际状态 |
| --- | --- |
| FE-AC-01 固定基线 | PASS，三套固定对象与业务及证据远端一致 |
| FE-AC-02 官方导入 | PASS，按最终批准的 932 条路径核对 Git Blob 与 mode |
| FE-AC-03 历史保护 | PASS，六个原始 Blob 和 mode 一致 |
| FE-AC-04 依赖保护 | PASS，官方依赖清单、锁及 workspace 对象一致 |
| FE-AC-05 前端构建 | PASS，正式工作树冻结安装、类型检查、全新 Vite 构建均退出 0 |
| FE-AC-06～24 | NOT_RUN，本检查点未执行正式隔离登录、业务和最终归档验收 |

## FRONTEND CP-05B

FE-AC-06 通过。实际确认隔离 MySQL、Redis、RabbitMQ 及 Server 的回环端点和身份。FE-AC-07 通过。固定 V0001～V0003 摘要一致，真实 baseline 0、首次迁移、两次 validate 及重复 migrate 完成，保留首次历史 catalog 拒绝。FE-AC-09 通过，完整 Server 启动并提供真实管理端 HTTP。FE-AC-10 通过，七个身份各完成一次登录、刷新及退出。FE-AC-08 和 FE-AC-11 在本检查点已核查用户、权限和浏览器动态菜单，项目范围及页面权限指令待 CP-05D 联合验证。

## FRONTEND CP-05D 结果

| 验收 | 状态 | 核查结果 |
| --- | --- | --- |
| FE-AC-01～05 | PASS | 固定基线及父链、932 条官方导入、保护文件、依赖及真实前端构建 |
| FE-AC-06～10 | PASS | 隔离实例、固定迁移、七个真实身份、完整 Server、登录及刷新退出 |
| FE-AC-11 | PASS | 浏览器授权菜单进入真实路由，仅查询账号没有原件操作 |
| FE-AC-12 | PASS | 两个固定 MOBA 原件真实接入，Relay 发布、RabbitMQ 消费及业务持久化 |
| FE-AC-13～15 | PASS | 两个相邻分页、项目和车辆筛选、详情及明细、独立统计 |
| FE-AC-16 | PASS | 独立合成夹具 ID 9007199254740993 在实际浏览器及真实 HTTP 请求和响应中保持十进制字串 |
| FE-AC-17 | PASS | 浏览器 UTC 接收时间、空设备时间和真实零净重对照实际 HTTP |
| FE-AC-18 | PASS | 浏览器原件下载分别为 747 与 516 字节，固定 SHA-256 一致 |
| FE-AC-19～22 | PASS | 双项目、单项目、功能权限、跨租户、伪造上下文、无项目及匿名验证 |
| FE-AC-23 | PASS | 累计文件路径与类型核对，保护文件、锁文件和产物凭据扫描 |
| FE-AC-24 | BLOCKED | 等待扩展证据归档范围确认，Draft PR 未创建 |


## ChatGPT 归档前独立验收判定

固定受测提交 `ffcbd6d865d1b54751992b483f0aaae6f49dc727`，Tree `70a4c5101f59becca3e5b25010e8e5988a9069e0`。审核依据为私有证据提交 `ada3638dae9ac1ef9fbabcbd24c186a680f68f0c`。结论为 `PRE_ARCHIVE_REVIEWED_WITH_LIMITATIONS`，由负责人在 CP-05E 补件中接受。

| 编号 | 验收内容 | 独立审核判定 |
|---|---|---|
| FE-AC-01 | 固定基线及父链 | PASS_WITH_LIMITATIONS |
| FE-AC-02 | 官方932条导入 | PASS_WITH_LIMITATIONS |
| FE-AC-03 | 历史文件保护 | PASS_WITH_LIMITATIONS |
| FE-AC-04 | 官方依赖及锁文件 | PASS_WITH_LIMITATIONS |
| FE-AC-05 | 正式类型检查及构建 | PASS |
| FE-AC-06 | 独立隔离环境 | PASS_WITH_LIMITATIONS |
| FE-AC-07 | baseline及数据库迁移 | PASS |
| FE-AC-08 | 七个隔离身份 | PASS_WITH_LIMITATIONS |
| FE-AC-09 | 完整 Server | PASS |
| FE-AC-10 | 登录、刷新及退出 | PASS |
| FE-AC-11 | 动态菜单及页面权限 | PASS |
| FE-AC-12 | MOBA接入及业务消费 | PASS |
| FE-AC-13 | 分页及筛选 | PASS_WITH_LIMITATIONS |
| FE-AC-14 | 主记录及单桶明细 | PASS_WITH_LIMITATIONS |
| FE-AC-15 | 独立汇总统计 | PASS_WITH_LIMITATIONS |
| FE-AC-16 | 大整数 ID | PASS |
| FE-AC-17 | 时间、空值及零净重 | PASS |
| FE-AC-18 | 原件下载及摘要 | PASS_WITH_LIMITATIONS |
| FE-AC-19 | 项目范围隔离 | PASS_WITH_LIMITATIONS |
| FE-AC-20 | 功能权限 | PASS |
| FE-AC-21 | 跨租户及伪造上下文 | PASS_WITH_LIMITATIONS |
| FE-AC-22 | 无项目及匿名访问 | PASS_WITH_LIMITATIONS |
| FE-AC-23 | 范围及凭据安全 | PASS_WITH_LIMITATIONS |
| FE-AC-24 | 最终归档及 Draft PR | BLOCKED |

归档前独立审核为 9 项 PASS、14 项 PASS_WITH_LIMITATIONS、1 项 BLOCKED。表格保留归档前历史判定。最终独立审核仍待执行。

| 编号 | 限制 |
|---|---|
| FE-LIM-01 | 未由 ChatGPT 独立重新运行完整软件测试 |
| FE-LIM-02 | 完整业务父链及932条官方文件远端 Blob、mode 尚待最终逐项核查 |
| FE-LIM-03 | 隔离实例、运行权限依据归档执行记录，未实时连接实例复验 |
| FE-LIM-04 | HTTP 记录主要为脱敏路径、租户及响应码，部分请求参数、响应正文及断言上下文未完整归档 |
| FE-LIM-05 | 浏览器下载摘要已有记录，但下载原件副本未包含于当前审核包，未独立复算下载文件 |
| FE-LIM-06 | 329个构建产物未提供原始字节，无法独立重复安全扫描及确认 Private Key 格式候选上下文 |
| FE-LIM-07 | 真实外部设备、生产部署、生产数据及规模化负载未验收 |


## FE-AC-24 正式交付执行结果

Codex 交付核验为 **PASS**。私有证据 `28999cebab3d6224f6ba41ec61981c14eaf7604d` 已正式推送及回读。前端恢复入口已归档，[Draft PR #45](https://github.com/weeleng/car_weight/pull/45) 已创建并回读为 Draft，Base 为 `master-jdk17`，Head 为 `engineering/eng-002g-13-frontend`。归档前的 FE-AC-24 BLOCKED 判定属于历史快照，最终 ChatGPT 独立审核和负责人验收仍待完成。
