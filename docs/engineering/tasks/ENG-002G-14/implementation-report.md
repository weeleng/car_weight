# ENG-002G-14 实施报告

## 固定输入与业务功能

目标 `master-jdk17`，固定 Base `fa77e18a882a61ddc8444f6f256fce0513b85255`，Tree `4bb0b8b6ceb65887a8353fe97af9ff281b60042a`。受测 `5d11a9f489013525afe29c02b320f2b56a44e539`，Tree `a8f73aeedd5367a689472da5e241b689f256efc3`。原设计及最终补件在证据提交 `5fb3dd6a71eb4fca8b2acd0beeb35aaf8b564fd6`。

交付项目历史权限、责任主体及来源单元、RFID 绑定历史、车辆历史和设备安装换装。设备模块同事务管理安装与 SourceGrant。称重以可信时间和已提交原件解析，并写入不可变车辆、RFID、责任主体与来源快照。Vue3 沿用正式菜单、权限及登录，提供档案及称重归属查询。

V0004 新增九表并扩展两张称重表。保护旧迁移及旧称重语义，保留 RuoYi 运行结构。历史 MES、前端依赖锁及 V0001～V0003 的 Blob、mode、SHA-256 比对一致。

## 实际验证

- Maven 3.9.12、JDK 21 工具链，编译 release 17。运行 `mvn -pl yudao-server -am -Dtest=SanitationArchiveIntegrationTest,SanitationArchiveSecurityTest,SanitationAttributionIntegrationTest,SanitationRfidConcurrencyTest,TerminalIngressServiceTest,WeighingPersistenceServiceTest,MobaEnvelopeParserTest,MobaWeighingAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test`。G14 10 PASS，三项选择性旧测试按环境条件跳过。实际 Maven 依赖图退出 0。
- Flyway 11.20.3、实际 MySQL 8.4.13，独立验证 base 新库四版本、V0003→V0004 升级、历史 weighing 三版本及历史 lab 两版本。执行显式 baseline、validate、migrate、validate 和重复 migrate，各阶段退出 0，重复应用 0。保持原件、重量、旧迁移 checksum 和旧记录 NULL。核查列、生成列、索引、CHECK、外键及表级权限。
- 真实并发、半开区间、迟到事件、锁等待 50.022 秒回滚、跨租户、跨项目、授权撤销、车牌与类别历史、原件副本及故障注入留存。禁用终端使换装失败时，旧安装和授权完整保留。真实 Outbox 唯一约束故障使业务事务完整回滚。
- PostgreSQL、生产库、真实业务数据及凭据均未参与。隔离 MySQL、Redis 和 RabbitMQ 均回环绑定。完整 RuoYi 使用七个测试身份真实登录、权限、刷新和退出。
- 原始 MOBA A/B 具实际固定摘要，完成可靠 INGEST、Relay、MQ 及业务入库。净重 60.000／0.000，确认计量 0。两条原始事件实际再次发布到 RabbitMQ，Broker 确认后 Inbox、Outbox 和重量快照保持。合成 RFID 历史证据独立记录。
- Node 24.24.0、pnpm 10.33.2，`pnpm install --frozen-lockfile`、`pnpm ts:check`、`pnpm build:local` 退出 0。实际生成自动导入声明。Chromium 在回环网络验证七类档案操作、非法 RFID 提示、称重详情和多项目可见性。扫描出一个 vendor 格式模板候选，局部复核未发现密钥体。
- 初次 Runner 目录校验、RabbitMQ 初始化、数据库最小权限、时间戳断言和浏览器脚本诊断均保留。一轮车辆调拨测试在设备卸载后返回 HTTP 400，拒绝的具体内部判定分支未确定。实际台账已核对，随后独占复验为 10 PASS，历史失败不覆盖。
- 真实设备射频、生产联调、额外厂商适配器、正式 ACK 及生产部署不属于本轮验证。

验收编号及证据映射见私有证据 `evidence/ENG-002G-14/acceptance.md`。Git 最终范围、证据回读和 Draft PR 见 DELIVERY.md。
