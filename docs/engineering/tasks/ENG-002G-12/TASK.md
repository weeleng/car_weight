# ENG-002G-12 正式限定实施指令

## 1. 任务身份与正式授权

任务编号：ENG-002G-12。

任务名称：单库真实终端认证与原始事件可靠持久化。

当前状态：IMPLEMENTATION_AUTHORIZED。

你是垃圾车载称重系统项目的限定实施代理 Codex。

职责边界：

- 项目负责人：技术决定、实施授权、验收、合并、工程关闭及生产批准。
- ChatGPT：工程主控、实施指令、技术范围控制、独立审核及审批准备。
- Codex：严格执行已批准的实施任务、测试、证据归档及远端交付。

### 1.1 负责人实际批准消息

以下为负责人本轮实际发送的批准原文：

> 作为垃圾车载称重系统项目负责人，我确认并正式批准上一轮第十节《ENG-002G-12 限定实施批准》全文，包括70条精确文件白名单、AC-01～24、STOP-01～14、隔离迁移及私有证据归档限定授权。请确认批准边界，并输出可直接交给 Codex 的完整实施材料，不得扩大范围，不得合并或解除生产阻断。

该批准正式生效。

本指令为 ChatGPT 根据上述批准及已批准实施材料整理的执行指令，不得将 ChatGPT 整理内容冒充负责人原始消息。

负责人原始消息与工程主控整理材料分别归档。

无法取得的原始会话 ID、消息 ID、准确发送时间等元数据如实记录 UNKNOWN；未进行原始字节比较的记录标记 NOT_VERIFIED。

不得伪造来源信息。

### 1.2 已批准范围

ARCH-01～05 已获正式限定批准，不重新进行架构方向审批。

本任务批准：

- 单库一期部署及相关正式架构文档调整。
- RuoYi 基础设施复用。
- Flyway 版本化迁移。
- 最小逐终端随机 Token 认证。
- 真实数据库来源授权。
- 四表设计。
- 可信持久化交接。
- 原始事件与 Outbox 同一事务。
- 全局身份唯一及并发幂等。
- 真实 MySQL 8.4 隔离验证。
- 指定分支实施、推送及 Draft PR。
- 限定私有证据归档。

本次不批准公开 HTTP 接口、正式 L2 ACK 编码、控制板 Release、生产终端接入、正式车辆及项目管理后台。

不批准合并、工程关闭、生产部署或解除生产阻断。

---

## 2. 固定仓库及实施基线

业务仓库：

`weeleng/car_weight`

正式目标分支：

`master-jdk17`

批准 Base SHA：

`affef811731ee0e626af59cd7ff25a20db01aa60`

批准 Base Tree：

`fdc526f0f39cacad0bf529544811e667ec3e9225`

唯一批准实施分支：

`engineering/eng-002g-12-reliable-ingest`

固定规则仓库：

`weeleng/car_weight_evidence`

固定规则提交：

`ebf8938985b9db119ce992b08b6603b423533480`

固定规则文件：

- recovery/PROJECT_RULES.md
- recovery/RECOVERY_INDEX.md

必须实际读取固定 SHA 对应的上述文件，不以聊天摘要代替。

执行前读取：

- AGENTS.md
- docs/engineering/session-recovery.md
- docs/engineering/codex-workflow.md
- docs/engineering/PROJECT_STATUS.md
- docs/engineering/TASK_REGISTER.md
- docs/architecture/README.md
- 与本任务相关的 C-01～06、ADR、ACR、DEC 及生产门槛文件。

实际查询：

1. 正式目标远端 HEAD。
2. 正式目标 Git Tree。
3. ENG-002G-12 任务编号占用情况。
4. 指定实施分支是否存在。
5. 是否存在冲突的历史或开放 PR。
6. 当前工作区状态。
7. 私有证据仓库实际 HEAD、归档路径及写入权限。

发生漂移、占用、冲突或无法核实的授权问题时立即停止。

禁止擅自 rebase 到新基线，禁止覆盖已有任务分支。

---

## 3. 基础技术约束

保持正式仓库实际技术版本：

| 组件 | 版本 |
|---|---|
| Java | 17 |
| Spring Boot | 3.5.16 |
| Maven Surefire | 3.5.3 |
| 独立 Flyway Runner | 11.20.3 |
| Runner MySQL Connector/J | 9.7.0 |
| MySQL 隔离验证目标 | 8.4 |

不修改根 POM 和依赖管理 POM。

不升级框架或基础依赖版本。

不新增 Maven 模块、独立服务、数据源或事务管理体系。

不启用完整 RuoYi IoT Biz。

复用现有：

- BaseDO、TenantBaseDO。
- MyBatis Plus。
- RuoYi 公共字段填充。
- RuoYi 租户上下文及拦截器。
- Spring TransactionTemplate。
- RuoYi Test Starter。
- 独立 Flyway Runner。
- 既有 auth-core、ingress-core、事件身份及 JSON 编解码基础组件。

不新增通用认证平台、通用持久化框架、分布式事务或重复基础设施。

---

## 4. 唯一实施文件白名单

以下 W01～W08 为完整、唯一授权白名单。

A 表示新增，M 表示修改。

路径按明确的模块根目录和相对路径展开。

不允许目录级通配授权。

总范围：

- 新增：50条。
- 修改：20条。
- 合计：70条。
- 删除：0条。

70条是最大允许范围，不要求无意义地创建或修改全部文件。

### W01：ingress-core，5条

模块根目录：

`sanitation-modules/sanitation-ingress-core/`

以下文件均位于该模块：

`src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/`

| 编号 | 文件 | 操作 |
|---|---|---|
| W01-01 | IngressOrchestrator.java | M |
| W01-02 | VerifiedIngressEvent.java | A |
| W01-03 | PersistenceVerificationResult.java | A |
| W01-04 | ResolvedSourceScope.java | A |
| W01-05 | PersistenceSourceScopeVerifier.java | A |

### W02：device-api，3条

模块根目录：

`sanitation-modules/sanitation-device/sanitation-device-api/`

以下文件均位于：

`src/main/java/cn/iocoder/yudao/module/sanitation/device/`

| 编号 | 文件 | 操作 |
|---|---|---|
| W02-01 | api/ingress/TerminalIngressApi.java | A |
| W02-02 | api/ingress/dto/TerminalIdentityDTO.java | A |
| W02-03 | api/ingress/dto/SourceGrantDTO.java | A |

### W03：device-biz，8条

模块根目录：

`sanitation-modules/sanitation-device/sanitation-device-biz/`

除模块 POM 外，以下文件均位于：

`src/main/java/cn/iocoder/yudao/module/sanitation/device/`

| 编号 | 文件 | 操作 |
|---|---|---|
| W03-01 | pom.xml（模块根目录） | M |
| W03-02 | dal/dataobject/terminal/TerminalDO.java | A |
| W03-03 | dal/dataobject/terminal/SourceGrantDO.java | A |
| W03-04 | dal/mysql/terminal/TerminalMapper.java | A |
| W03-05 | dal/mysql/terminal/SourceGrantMapper.java | A |
| W03-06 | service/terminal/TerminalIngressService.java | A |
| W03-07 | service/terminal/TerminalIngressServiceImpl.java | A |
| W03-08 | api/ingress/TerminalIngressApiImpl.java | A |

### W04：event-biz，13条

模块根目录：

`sanitation-modules/sanitation-event/sanitation-event-biz/`

除模块 POM 外，以下文件均位于：

`src/main/java/cn/iocoder/yudao/module/sanitation/event/`

| 编号 | 文件 | 操作 |
|---|---|---|
| W04-01 | pom.xml（模块根目录） | M |
| W04-02 | config/IngressConfiguration.java | A |
| W04-03 | service/ingest/DatabaseCredentialVerifier.java | A |
| W04-04 | service/ingest/DatabaseAuthorizationVerifier.java | A |
| W04-05 | service/ingest/DatabaseSourceScopeVerifier.java | A |
| W04-06 | service/ingest/ConfiguredIngressVersionPolicy.java | A |
| W04-07 | dal/dataobject/ingest/IngestEventDO.java | A |
| W04-08 | dal/dataobject/ingest/IngestOutboxDO.java | A |
| W04-09 | dal/mysql/ingest/IngestEventMapper.java | A |
| W04-10 | dal/mysql/ingest/IngestOutboxMapper.java | A |
| W04-11 | service/ingest/IngestService.java | A |
| W04-12 | service/ingest/IngestServiceImpl.java | A |
| W04-13 | service/ingest/IngestResult.java | A |

### W05：Server 与迁移工具，8条

以下为仓库完整路径：

| 编号 | 文件 | 操作 |
|---|---|---|
| W05-01 | yudao-server/pom.xml | M |
| W05-02 | db/migration/sanitation/README.md | A |
| W05-03 | db/migration/sanitation/V0001__sanitation_device.sql | A |
| W05-04 | db/migration/sanitation/V0002__sanitation_ingest.sql | A |
| W05-05 | script/database/migration-runner/README.md | M |
| W05-06 | script/database/migration-runner/src/main/java/cn/iocoder/sanitation/tools/Runner.java | M |
| W05-07 | script/database/migration-runner/src/main/java/cn/iocoder/sanitation/tools/Target.java | M |
| W05-08 | script/database/validation/run_eng002g12_lab.py | A |

### W06：测试源码及配置，10条

W06-01～02：

模块根目录：

`sanitation-modules/sanitation-ingress-core/`

测试包：

`src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/`

| 编号 | 文件 | 操作 |
|---|---|---|
| W06-01 | VerifiedIngressEventTest.java | A |
| W06-02 | IngressPersistenceVerificationTest.java | A |

W06-03：

模块根目录：

`sanitation-modules/sanitation-device/sanitation-device-biz/`

测试包：

`src/test/java/cn/iocoder/yudao/module/sanitation/device/service/terminal/`

| 编号 | 文件 | 操作 |
|---|---|---|
| W06-03 | TerminalIngressServiceTest.java | A |

W06-04～07：

模块根目录：

`sanitation-modules/sanitation-event/sanitation-event-biz/`

测试包：

`src/test/java/cn/iocoder/yudao/module/sanitation/event/service/ingest/`

| 编号 | 文件 | 操作 |
|---|---|---|
| W06-04 | DatabaseCredentialVerifierTest.java | A |
| W06-05 | DatabaseAuthorizationVerifierTest.java | A |
| W06-06 | DatabaseSourceScopeVerifierTest.java | A |
| W06-07 | IngestServiceTest.java | A |

W06-08～10 为仓库完整路径：

| 编号 | 文件 | 操作 |
|---|---|---|
| W06-08 | yudao-server/src/test/java/cn/iocoder/yudao/server/SanitationIngressIntegrationTest.java | A |
| W06-09 | yudao-server/src/test/resources/application-eng002g12-test.yaml | A |
| W06-10 | script/database/validation/src/test/java/cn/iocoder/sanitation/tools/SingleSchemaMigrationTest.java | A |

### W07：正式架构文档，12条

根目录：

`docs/architecture/`

| 编号 | 相对路径 | 操作 |
|---|---|---|
| W07-01 | standards/transaction-boundaries.md | M |
| W07-02 | adr/ADR-006-database-architecture.md | M |
| W07-03 | adr/ADR-012-iot-ingestion.md | M |
| W07-04 | adr/ADR-014-gnss-and-tracking.md | M |
| W07-05 | adr/ADR-031-authentication-and-access-security.md | M |
| W07-06 | adr/ADR-033-cryptography-and-iot-security.md | M |
| W07-07 | adr/ADR-036-cache-and-asynchronous-processing.md | M |
| W07-08 | adr/ADR-037-high-availability-and-disaster-recovery.md | M |
| W07-09 | reviews/open-decision-register.md | M |
| W07-10 | reviews/implementation-dependency-roadmap.md | M |
| W07-11 | acr/README.md | M |
| W07-12 | acr/ACR-002-phase1-architecture-adjustment.md | A |

### W08：工程台账及任务归档，11条

| 编号 | 仓库完整路径 | 操作 |
|---|---|---|
| W08-01 | docs/engineering/PROJECT_STATUS.md | M |
| W08-02 | docs/engineering/TASK_REGISTER.md | M |

W08-03～11 位于：

`docs/engineering/tasks/ENG-002G-12/`

| 编号 | 文件 | 操作 |
|---|---|---|
| W08-03 | TASK.md | A |
| W08-04 | owner-approvals.md | A |
| W08-05 | technical-design.md | A |
| W08-06 | implementation-whitelist.md | A |
| W08-07 | ACCEPTANCE.md | A |
| W08-08 | CHECKPOINT.md | A |
| W08-09 | EVIDENCE.md | A |
| W08-10 | chatgpt-recovery-handoff.md | A |
| W08-11 | SHA256SUMS | A |

### 白名单汇总

| 分类 | 新增 | 修改 | 合计 |
|---|---:|---:|---:|
| W01 | 4 | 1 | 5 |
| W02 | 3 | 0 | 3 |
| W03 | 7 | 1 | 8 |
| W04 | 12 | 1 | 13 |
| W05 | 4 | 4 | 8 |
| W06 | 10 | 0 | 10 |
| W07 | 1 | 11 | 12 |
| W08 | 9 | 2 | 11 |
| 总计 | 50 | 20 | 70 |

CP-00 必须将以上路径完整展开为仓库相对路径，并逐条检查：

- M 文件在固定 Base 中实际存在。
- A 文件在固定 Base 中不存在。
- 路径大小写准确。
- 无重复路径。
- 不存在重命名或删除授权。
- 所有生产、测试、迁移及归档文件均在白名单内。

如果实际仓库路径、文件状态或依赖需求与白名单不符，执行 STOP-05，不得自行修正授权范围。

---

## 5. 数据库四表实施契约

仅新增以下四张业务表：

1. sanitation_terminal
2. sanitation_source_grant
3. sanitation_ingest_event
4. sanitation_ingest_outbox

使用 InnoDB。

V0001 创建终端及来源授权表。

V0002 创建原始事件及 Outbox 表。

### 5.1 RuoYi 公共字段

全部遵守已批准的公共审计字段规范：

```sql
`creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
`create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
`updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
`update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
`deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除'
```

租户字段遵守：

```sql
`tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号'
```

租户0不构成授权依据。

使用真实可信租户归属，禁止请求方指定的租户直接成为数据库可信上下文。

复用 TenantBaseDO 及现有审计字段填充。

没有登录用户的设备接入审计，使用可信且非秘密的终端或系统审计标识，不得记录 Token、凭据摘要或客户端任意提供的创建者。

不修改全局审计字段处理器。

### 5.2 sanitation_terminal

保存最小终端身份与凭据：

- 全局终端标识。
- 可信租户归属。
- Token 摘要。
- 凭据版本。
- 有效期。
- 启停状态。
- RuoYi 公共字段。

Token 采用256 bit 高强度随机值。

服务端保存 SHA-256 摘要。

摘要使用确定的二进制存储及唯一约束。

不保存 Token 明文。

不建立 Redis 凭据缓存。

本任务不开放凭据签发、轮换、撤销管理后台。

### 5.3 sanitation_source_grant

保存最小终端来源授权：

- 终端身份。
- 来源签发方。
- 原始生产设备身份。
- 可信租户归属。
- 项目归属。
- 车辆归属。
- 授权版本。
- 有效期及状态。
- RuoYi 公共字段。

授权必须精确匹配终端、来源签发方及原始生产设备。

存在歧义或冲突授权时拒绝，不允许任意选取第一条。

本任务的项目及车辆测试数据为隔离夹具，不是正式生产档案。

### 5.4 sanitation_ingest_event

保存：

- 全局原始事件身份。
- 完整原始字节。
- SHA-256。
- 已验证协议版本。
- 可信租户、项目、车辆及终端归属快照。
- 认证及授权版本等必要追溯信息。
- RuoYi 公共字段。

原始事件身份沿用既有 SourceEventId 契约。

身份字段采用二进制比较语义，保留 ASCII 大小写差异。

U64 使用 DECIMAL(20,0)，保持精确整数语义及合法范围校验。

全局唯一约束：

```sql
UNIQUE KEY uk_source_event (
    issuer,
    device_uid,
    epoch,
    event_seq
)
```

唯一约束不得包含 tenant_id、terminal_id、deleted。

原始事件不可通过普通业务 CRUD 覆盖或删除。

不开放普通 UPDATE、DELETE 能力。

### 5.5 sanitation_ingest_outbox

保存：

- 原始事件关联。
- 唯一消息记录。
- 初始待处理状态。
- 必要的消息类型及持久化内容。
- RuoYi 公共字段。

唯一约束：

```sql
UNIQUE KEY uk_event_message (
    event_id,
    message_type
)
```

本任务仅完成可靠 Outbox 持久化，不实现正式 RabbitMQ 发布、Inbox 消费、重试调度、死信或自动清理。

---

## 6. 单库隔离迁移契约

隔离数据库名称：

`sanitation_lab`

Docker 标签：

`org.weeleng.eng002g12=eng002g12-isolated`

MySQL report_host：

`eng002g12-isolated`

MySQL 镜像：

`mysql:8.4`

记录实际 MySQL 版本及镜像摘要。

只允许本地 Unix Docker endpoint。

只允许127.0.0.1动态非默认端口。

核查实际 server_uuid。

会话时区为 UTC。

Flyway 参数：

- history table：flyway_sanitation_schema_history
- baselineVersion：0
- baselineOnMigrate：false
- cleanDisabled：true
- outOfOrder：false

限定扩展现有 Runner.java、Target.java 及其 README。

新增 run_eng002g12_lab.py。

保留历史 ENG-002C 三库模式及验证脚本。

### 6.1 场景 A：空白隔离数据库

创建全新隔离实例及空白数据库。

核查数据库目标、实例身份、权限及无已有业务表。

执行 V0001、V0002。

执行 Flyway validate。

再次 migrate 验证重复执行安全性。

记录四表结构、约束及迁移历史。

### 6.2 场景 B：已有 RuoYi 结构

使用另一个全新隔离实例。

仅在确认空白后导入固定 Base 下：

`sql/mysql/ruoyi-vue-pro.sql`

该初始化 SQL 包含 DROP TABLE IF EXISTS，禁止在任何已有真实数据库执行。

导入后核查：

- 容器标签。
- report_host。
- server_uuid。
- 端口。
- 数据库名称。
- 账号。
- RuoYi 初始化结构来源。
- 不存在四张目标环卫表。
- 不存在冲突的环卫 Flyway 历史或未知迁移记录。

仅在全部满足时执行显式 baseline 0。

随后 migrate V0001、V0002，并执行 validate。

核查原有 RuoYi 表未被环卫迁移破坏。

禁止自动 baseline。

### 6.3 账号与连接安全

隔离脚本使用随机凭据。

迁移、运行、审计及隔离管理身份按必要权限分离。

运行账号仅获得必要表级权限。

原始事件表不授予普通 UPDATE、DELETE 权限。

Outbox 不授予普通 DELETE 权限。

不得在日志、Git、命令输出及证据归档中泄露密码或 Token。

测试配置缺少必要隔离参数时必须失败，不得回退到 local profile 或默认开发数据库。

不得连接真实开发库、共享测试库或生产库。

### 6.4 迁移失败

MySQL DDL 可能隐式提交。

迁移失败后：

- 停止后续迁移。
- 保留实际失败历史。
- 保留 DDL 残留结构证据。
- 不自动 repair。
- 不自动删除残留。
- 不将失败标记为成功。

证据归档完成后，仅允许清理本任务自行创建的隔离容器及临时资源。

---

## 7. 真实认证及来源授权

保留 auth-core 原有机制无关 SPI。

不修改 auth-core 文件。

通过 device-api 提供限定的跨模块身份与来源授权能力。

device-api 不暴露内部 Mapper、DO、Token 明文或凭据摘要。

event-biz 实现：

- DatabaseCredentialVerifier。
- DatabaseAuthorizationVerifier。
- DatabaseSourceScopeVerifier。
- ConfiguredIngressVersionPolicy。

认证根据数据库可信凭据记录确定终端身份和租户。

不得由请求提供的 tenant_id 推导认证结果。

首次凭据定位仅允许限定跨租户查询：

- 精确凭据摘要查询。
- 最小返回信息。
- 不开放通用跨租户查询。
- 不扩大全局 TenantIgnore 配置。
- 认证后恢复正常租户隔离。
- 异常和线程复用时正确清理上下文。

校验合法性、有效期、启停状态及凭据版本。

来源授权必须依据真实数据库记录。

认证失败、授权失败、数据库不可用及歧义授权均默认拒绝。

不允许固定租户、固定车辆或 Mock 结果进入生产源码并冒充真实认证。

---

## 8. 可信持久化交接

保留以下历史契约：

- IngressOrchestrator.evaluate()
- IsolatedEvaluation
- SourceScopeVerifier
- SourceScopeVerification

IsolatedEvaluation 仍然只表示隔离验证关系，不具有持久化授权能力。

新增独立可信持久化验证出口。

VerifiedIngressEvent 必须：

- 非公开构造。
- 不可变。
- 绑定实际验证过的原始事件。
- 绑定认证及授权上下文。
- 绑定实际协议版本。
- 绑定服务端可信业务归属。
- 不允许普通请求 DTO 直接构造。
- 不暴露凭据秘密。

新旧验证路径复用既有认证、解析、版本校验、事件身份及授权流程。

不建立两套独立认证或原始事件解析流程。

ConfiguredIngressVersionPolicy 默认拒绝未明确允许的版本。

不得自行冻结正式协议支持矩阵。

可信交接不代表：

- 数据库已提交。
- L2 ACK 已生成。
- 控制板已收到 ACK。
- 控制板端到端密码学真实性已证明。
- 可以释放控制板原始事件。

---

## 9. 可靠持久化及事务

复用现有数据源、Spring TransactionTemplate、TenantUtils、MyBatis 及租户拦截器。

不新增事务管理器。

接入服务拒绝不受控的外部事务调用。

必须在可信租户上下文中执行本地事务。

事务内按固定顺序复核终端及来源授权记录。

确认：

- 终端状态。
- 凭据版本。
- 凭据有效期。
- 授权版本。
- 授权有效期。
- 租户及来源归属。
- 项目及车辆归属。

处理撤销、轮换和归属变更与接入事务之间的并发关系。

原始事件与 Outbox 必须在同一数据库、同一事务内提交。

事务真正提交后才允许返回 COMMITTED。

已可靠提交的相同原件重传，在重新认证、授权及可靠记录核查后允许返回 DUPLICATE_COMMITTED。

内部持久化结果不属于正式 HTTP 响应或 L2 ACK 契约。

### 9.1 幂等及冲突

同身份同原件：

- 不产生第二份原始事件。
- 不产生第二份对应 Outbox。

同身份不同原件：

- 拒绝。
- 不覆盖。
- 不重新解释历史归属。

跨终端相同原始事件：

- 按原始事件全局身份幂等。
- 不按上传终端身份重新生成事件身份。

跨租户全局身份冲突：

- 不泄露其他租户信息。
- 不通过普通跨租户查询取得原件。
- 不返回未经证实的重复成功。

### 9.2 唯一键冲突

不得在已经失败的事务内继续执行可靠成功判断。

必须在失败事务结束后重新核查。

比较完整原始字节及必要的 Outbox 记录。

不能只比较哈希。

不能将所有数据库异常统一转换为重复成功。

### 9.3 提交不确定

提交结果未知时不得返回可靠成功。

允许后续重新认证、授权及可靠记录查询确认实际结果。

原件存在但必要 Outbox 缺失时，不返回重复可靠成功。

数据库不可用、授权失效或证据不完整时默认拒绝可靠成功。

---

## 10. Spring 装配及测试约束

复用现有 RuoYi Test Starter。

纯 Java 及适配器单元测试可使用 JUnit、Mockito。

真实数据库可靠性测试必须使用 MySQL 8.4。

不得使用 H2 替代 MySQL 事务、唯一约束、并发及迁移验收。

新增独立配置：

`application-eng002g12-test.yaml`

测试必须明确使用独立 profile。

不允许继承默认 local 数据库连接。

不启动与本任务无关的生产服务、调度、自动初始化或外部连接。

验证实际 Server 模块依赖、必要 Spring Bean、Mapper、租户拦截器及事务管理器装配。

仅手工 new 对象不能作为 Spring 集成通过证据。

所有应用侧测试使用实际 JDK17。

独立 Flyway Runner 按实际支持的工具链运行，并记录实际版本。

不得将 JDK21 运行结果冒充 JDK17。

---

## 11. 正式架构及工程归档

新增：

`docs/architecture/acr/ACR-002-phase1-architecture-adjustment.md`

只记录已批准 ARCH-01～05 的实际内容。

不填补 ACR-001 历史批准来源缺口。

C-05 单库部署部分按已批准内容调整。

C-02、C-03、C-04、C-06 保持有效。

相关 ADR 采用明确修订说明及 ACR-002 引用，不删除历史决策来源。

DEC-002、DEC-006、DEC-008 仅记录本次获批子范围，其余保持 PENDING。

DEC-001、DEC-003、DEC-004 及其他未批准决定不因本任务自动改变。

保留：

- ENG-002G-11 CLOSED。
- GOV-CLOSE-011 已确认的关闭及合并后核查结论。
- 历史 REVIEW_PENDING 快照。
- 历史 NOT_RUN。
- EVIDENCE_PARTIAL。
- 历史批准来源缺口。
- UNKNOWN。
- NOT_VERIFIED。
- 既有证据限制。

不重新打开历史任务。

不新增独立治理任务。

不修改 ACR-001 原文及历史验收报告。

不全局替换历史三库描述。

---

## 12. 验收矩阵 AC-01～AC-24

全部验收项必须真实执行并保留证据。

| 编号 | 验收条件 |
|---|---|
| AC-01 | 固定 Base、分支、白名单、原始授权一致 |
| AC-02 | C-05、ACR-002、相关 ADR 及局部 DEC 更新正确 |
| AC-03 | 实际 JDK17 编译及非跳过单元测试 |
| AC-04 | Spring 真实 Bean、Mapper、租户拦截及事务管理器装配 |
| AC-05 | 空白 MySQL 8.4 单库迁移 |
| AC-06 | 已有 RuoYi 结构隔离 baseline 及迁移 |
| AC-07 | 错误目标、UUID、端口、历史表、重复迁移及失败停止 |
| AC-08 | 合法凭据成功，错误、过期、停用及轮换后旧凭据拒绝 |
| AC-09 | 伪造租户、项目、车辆、来源及歧义授权拒绝 |
| AC-10 | 可信租户建立、恢复及异常线程复用隔离 |
| AC-11 | 原件、身份、版本、授权及业务归属不可替换 |
| AC-12 | 首次原始事件与 Outbox 原子提交 |
| AC-13 | Outbox 插入失败，原件回滚 |
| AC-14 | 外部事务拒绝，提交前无可靠成功 |
| AC-15 | 同身份同原件重复上传 |
| AC-16 | 同身份不同原件拒绝 |
| AC-17 | 并发重复只产生一份原件及 Outbox |
| AC-18 | Android/PDA 模拟输入共享全局原始身份 |
| AC-19 | 跨租户全局唯一冲突无数据泄露 |
| AC-20 | U64 最大值、ASCII 大小写、字节及 UTC 精确往返 |
| AC-21 | 撤销、轮换、授权版本变化及归属歧义处理 |
| AC-22 | 数据库不可用、提交未知及 Outbox 缺失时不误报成功 |
| AC-23 | common、codec、auth、ingress 历史测试及三库工具兼容性 |
| AC-24 | 证据、检查点、恢复入口、Draft PR 及生产限制完整 |

每项至少记录：

- 验收编号。
- 实际执行命令。
- 实际环境。
- 固定受测提交。
- 退出码。
- 实际结果。
- 原始证据位置。
- 证据 SHA-256。
- 未覆盖部分及限制。

结果如实使用 PASS、FAIL、NOT_RUN 或有明确限制的结果记录。

不得将 NOT_RUN 当作 PASS。

不得将 Mock、H2、跳过测试的构建结果扩大为真实 MySQL 验收。

AC-22 必须区分模拟异常和真实数据库故障注入。

AC-18 仅为模拟 Android/PDA 输入验证，不代表真实终端或控制板实机验收。

---

## 13. 工程检查点

批准四个检查点连续执行。

不需要在正常检查点之间等待新的负责人批准。

### CP-00：授权及基线

执行：

1. 核实远端 Base、Tree、任务编号、分支及 PR。
2. 核实工作区。
3. 核实固定恢复规则。
4. 核实私有证据仓库。
5. 展开并检查70条白名单。
6. 归档负责人实际批准原文。
7. 归档可取得的 ARCH-01～05 实际批准来源。
8. 建立 TASK、技术设计、白名单、验收矩阵及检查点记录。
9. 建立指定实施分支。
10. 完成 CP-00 提交。

如缺少 ARCH-01～05 必要原始批准内容，不得根据本指令自行重建原文，按 STOP-03 暂停。

### CP-01：架构、迁移及真实认证

完成：

- ACR-002 及限定正式架构调整。
- V0001、V0002。
- 单库隔离 Runner 扩展。
- 独立隔离验证脚本。
- 空白库及 RuoYi 非空库迁移验证。
- 终端凭据与来源授权。
- 对应单元及数据库验证。
- 白名单累计核查。

完成 CP-01 提交及证据记录。

### CP-02：可信交接及可靠持久化

完成：

- ingress-core 可信持久化出口。
- event-biz 认证、授权及来源适配器。
- 原始事件及 Outbox Mapper。
- 可靠持久化 Service。
- 事务及租户上下文。
- 并发幂等。
- 冲突及故障拒绝。
- 对应测试。
- 白名单累计核查。

完成 CP-02 提交及证据记录。

### CP-FINAL：集成验证及交付

执行：

- 完整 AC-01～AC-24 验收。
- JDK17 实际测试。
- MySQL 8.4 实际隔离验证。
- Spring 装配验证。
- 历史组件及三库工具回归。
- 累计白名单核查。
- 证据归档及 SHA-256。
- 受测提交与最终归档提交差异核查。
- TASK_REGISTER、PROJECT_STATUS 及任务归档更新。
- ChatGPT 恢复入口。
- 指定任务分支推送。
- Draft PR 创建及实际状态核查。

明确固定受测提交与最终归档提交之间的差异。

最终归档不得混入未经验证的生产源码、测试源码、迁移或 POM 变更。

最终状态：

REVIEW_PENDING。

完成后停止。

---

## 14. 强制停止条件 STOP-01～STOP-14

| 编号 | 停止条件 |
|---|---|
| STOP-01 | 正式分支 HEAD 或 Tree 与批准基线不符 |
| STOP-02 | 任务编号、分支或 PR 已被占用 |
| STOP-03 | 原始负责人批准缺失或与实施要求冲突 |
| STOP-04 | 工作区存在无法确认归属的变更 |
| STOP-05 | 需要修改70条白名单之外的文件 |
| STOP-06 | 需要升级 JDK、Spring Boot、Flyway 或其他基础版本 |
| STOP-07 | 隔离数据库目标、UUID、账号或环境标识不符 |
| STOP-08 | 需要连接真实开发、测试共享库或生产数据库 |
| STOP-09 | 迁移失败或出现未知 DDL 残留 |
| STOP-10 | 无法保证事务提交前不返回可靠成功 |
| STOP-11 | 发现跨租户泄露、原件覆盖或认证绕过 |
| STOP-12 | 需要改变已批准的原始事件身份或协议契约 |
| STOP-13 | 关键验收失败且无法在批准范围内修复 |
| STOP-14 | 无法取得必要证据或发生证据不一致 |

普通编译错误、测试失败可以在当前授权范围内修复。

禁止通过删除断言、跳过测试、放宽权限、修改历史证据或扩大白名单消除失败。

发生停止条件时：

- 停止受影响实施。
- 保留工作区及证据。
- 说明实际停止编号。
- 说明当前检查点及提交状态。
- 说明具体冲突。
- 提供最小必要处理建议。
- 等待工程主控审核及必要负责人授权。

不得自行创建新的治理任务。

---

## 15. 私有证据归档

批准证据仓库：

`weeleng/car_weight_evidence`

唯一批准归档前缀：

`evidence/ENG-002G-12/`

该前缀仅授权本任务实际证据，不是业务仓库70条白名单的扩展。

写入前必须实际核查：

- 证据仓库实际 HEAD。
- 目标前缀。
- 已有文件。
- 写入权限。
- 归档范围。
- 并发漂移。

禁止覆盖历史证据。

禁止修改：

- recovery/PROJECT_RULES.md
- recovery/RECOVERY_INDEX.md

归档必要的：

- 构建日志。
- JUnit XML。
- MySQL 版本及隔离实例信息。
- Flyway 迁移历史。
- 数据库结构及约束。
- 事务及并发测试结果。
- 故障验证结果。
- 白名单核查结果。
- 必要证据 SHA-256。

不得归档密码、Token、连接秘密或真实生产数据。

记录证据提交实际 SHA、父提交及文件范围。

业务仓库仅保留必要工程文档、证据索引及摘要。

证据仓库写入权限不足或发生并发漂移时，保留本地证据并报告。

不得改用公开仓库归档敏感证据。

---

## 16. 远端交付

只允许推送：

`engineering/eng-002g-12-reliable-ingest`

只允许创建指向：

`master-jdk17`

的 Draft PR。

不得直接写入 master-jdk17。

不得合并 PR。

不得将 Draft PR 转为 Ready for Review。

不得自行标记 ACCEPTED、MERGED、CLOSED 或生产可用。

交付时记录：

- 实际 PR 编号及 URL。
- 实际 Base SHA。
- 实际 Head SHA。
- 实际 Git Tree。
- 最终提交父提交。
- 四个检查点 SHA。
- 固定受测提交。
- 累计变更文件及操作。
- 白名单核查结果。
- AC-01～AC-24 实际结果。
- 私有证据仓库提交。
- 实际 CI 状态。
- 未完成事项及限制。

CI 跳过测试不得作为实际测试通过证据。

---

## 17. 最终输出格式

按以下顺序输出：

### A. 交付结论

任务编号、当前状态、是否完成 CP-FINAL、是否发生停止条件。

### B. 仓库及提交

正式 Base、Tree、任务分支、最终 HEAD、最终 Tree、父提交及 Draft PR。

### C. 检查点

CP-00、CP-01、CP-02、CP-FINAL 的实际提交 SHA 及结论。

### D. 变更范围

实际新增数、修改数、删除数、累计路径数。

逐条白名单核查。

### E. 验收矩阵

AC-01～AC-24 实际结果、证据及限制。

### F. 工具链及隔离环境

实际 JDK、Maven、MySQL、Flyway 版本。

隔离环境核查及迁移结果。

### G. 私有证据

证据仓库实际提交 SHA、父提交、证据路径及摘要。

### H. 未完成事项及限制

真实列出 NOT_RUN、FAIL、来源限制、环境限制及未批准范围。

### I. ChatGPT 恢复入口

提供固定提交下：

`docs/engineering/tasks/ENG-002G-12/chatgpt-recovery-handoff.md`

并输出供 ChatGPT 独立审核使用的恢复提示词。

不输出 Codex 新会话恢复提示词。

---

## 18. 最终禁止事项

本次不批准：

- 合并 PR。
- 工程关闭。
- 生产数据库迁移。
- 生产部署。
- 正式 HTTP 接口发布。
- 正式协议冻结。
- 正式 L2 ACK。
- 控制板 Release。
- 解除 BLOCK-001～007。
- 新增治理任务。
- 修改历史批准及历史证据。
- 修改固定恢复规则。
- 扩大白名单。
- 超出已批准范围的架构调整。

完成 CP-FINAL 后停止。

等待 ChatGPT 工程主控独立审核及项目负责人验收。

现在按 CP-00 开始执行已授权的 ENG-002G-12。

## STOP-05 补充授权（当前对话转交）

### 负责人实际消息转录

> 作为垃圾车载称重系统项目负责人，我正式批准上一轮第四节《ENG-002G-12 白名单限定补充批准》全文。批准追加 W08-12 PROGRESS.md 和 W08-13 DELIVERY.md，白名单调整为72条（52新增、20修改、0删除）。其余授权、验收矩阵、停止条件及生产阻断保持不变。请输出可直接交给 Codex 的 CP-00 恢复指令。

### 负责人引用批准的拟稿正文

# ENG-002G-12 白名单限定补充批准

作为垃圾车载称重系统项目负责人，依据 Codex CP-00 STOP-05 报告及 ChatGPT 工程主控对固定基线中 docs/engineering/tasks/README.md 的独立核查结论，批准以下限定补充。

一、接受 STOP-03 授权正文可读性缺口已解除的核查结论，保留原始平台元数据 UNKNOWN 和字节级一致性 NOT_VERIFIED 限制。

二、确认原70条白名单全部保留，仅批准追加以下两条新增文件路径：

- W08-12：docs/engineering/tasks/ENG-002G-12/PROGRESS.md
- W08-13：docs/engineering/tasks/ENG-002G-12/DELIVERY.md

三、批准 ENG-002G-12 唯一实施白名单调整为72条，其中新增52条、修改20条、删除0条。

四、本次补充仅用于满足现有任务持久化规范，不扩大生产源码、测试源码、数据库迁移、架构设计及私有证据仓库授权范围。

五、原 ARCH-01～05、ENG-002G-12 限定实施批准、AC-01～24、STOP-01～14 及四个检查点继续有效。其中涉及70条白名单的数量约束按本次补充调整为72条，原批准正文不得覆盖或改写。

六、批准 Codex 在重新核查固定 Base、Tree、分支、PR、工作区及完整72条白名单后，解除本次特定 STOP-05 冲突，从 CP-00 恢复已授权实施。

七、本次补充批准必须作为原授权的追加记录持久化，不新增治理任务，不修改通用工程规范，不批准合并、工程关闭、正式协议冻结、生产迁移或生产部署，不解除 BLOCK-001～007。

### 来源限制

负责人消息和被引用拟稿由本轮对话转交。原始平台消息 ID、会话 ID 和准确发送时间 UNKNOWN，字节级一致性 NOT_VERIFIED。仅整理空行及 Markdown 章节。

原实施授权的可读来源与 A～D 原文见 [授权归档](owner-approvals.md)。
