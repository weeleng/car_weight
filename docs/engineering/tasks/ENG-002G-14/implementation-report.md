# ENG-002G-14 实施报告

## 固定输入与业务功能

目标 `master-jdk17`，固定 Base `fa77e18a882a61ddc8444f6f256fce0513b85255`，Tree `4bb0b8b6ceb65887a8353fe97af9ff281b60042a`。受测 `5d11a9f489013525afe29c02b320f2b56a44e539`，Tree `a8f73aeedd5367a689472da5e241b689f256efc3`。原设计及最终补件在证据提交 `5fb3dd6a71eb4fca8b2acd0beeb35aaf8b564fd6`。

交付项目历史权限、责任主体及来源单元、RFID 绑定历史、车辆历史和设备安装换装。设备模块同事务管理安装与 SourceGrant。称重以可信时间和已提交原件解析，并写入不可变车辆、RFID、责任主体与来源快照。Vue3 沿用正式菜单、权限及登录，提供档案及称重归属查询。

V0004 新增九表并扩展两张称重表。保护旧迁移及旧称重语义，保留 RuoYi 运行结构。历史 MES、前端依赖锁及 V0001～V0003 的 Blob、mode、SHA-256 比对一致。

## 实际验证

- Maven 3.9.12、JDK 21 工具链，编译 release 17。运行 `mvn -pl yudao-server -am -Dtest=SanitationArchiveIntegrationTest,SanitationArchiveSecurityTest,SanitationAttributionIntegrationTest,SanitationRfidConcurrencyTest,TerminalIngressServiceTest,WeighingPersistenceServiceTest,MobaEnvelopeParserTest,MobaWeighingAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test`。G14 10 PASS，三项选择性旧测试按环境条件跳过。实际 Maven 依赖图退出 0。
- Flyway 11.20.3、实际 MySQL 8.4.13，独立验证 base 新库四版本、V0003→V0004 升级、历史 weighing 三版本及历史 lab 两版本。执行显式 baseline、validate、migrate、validate 和重复 migrate，各阶段退出 0，重复应用 0。保持原件、重量、旧迁移 checksum 和旧记录 NULL。核查列、生成列、索引、CHECK、外键及表级权限。
- 真实并发、半开区间、迟到事件、锁等待 50.022 秒回滚、跨租户、跨项目、授权撤销、车牌与类别历史、原件副本及故障注入留存。禁用终端使换装失败时，旧安装和授权完整保留。真实 Outbox 唯一约束故障使业务事务完整回滚。
- 生产库、真实业务数据及凭据均未参与。隔离 MySQL、Redis 和 RabbitMQ 均回环绑定。完整 RuoYi 使用七个测试身份真实登录、权限、刷新和退出。
- 原始 MOBA A/B 具实际固定摘要，完成可靠 INGEST、Relay、MQ 及业务入库。净重 60.000／0.000，确认计量 0。两条原始事件实际再次发布到 RabbitMQ，Broker 确认后 Inbox、Outbox 和重量快照保持。合成 RFID 历史证据独立记录。
- Node 24.24.0、pnpm 10.33.2，`pnpm install --frozen-lockfile`、`pnpm ts:check`、`pnpm build:local` 退出 0。实际生成自动导入声明。Chromium 在回环网络验证七类档案操作、非法 RFID 提示、称重详情和多项目可见性。扫描出一个 vendor 格式模板候选，局部复核未发现密钥体。
- 初次 Runner 目录校验、RabbitMQ 初始化、数据库最小权限、时间戳断言和浏览器脚本诊断均保留。一轮车辆调拨测试在设备卸载后返回 HTTP 400，拒绝的具体内部判定分支未确定。实际台账已核对，随后独占复验为 10 PASS，历史失败不覆盖。
- 真实设备射频、生产联调、额外厂商适配器、正式 ACK 及生产部署不属于本轮验证。

验收编号及证据映射见私有证据 `evidence/ENG-002G-14/acceptance.md`。Git 最终范围、证据回读和 Draft PR 见 DELIVERY.md。


# ENG-002G-14 G14-R01～R04 定向复验

正式指令为 PR #46 评论 7827843313。固定受测提交 `f571b9d98f3c3b3890e88255595a9d8f9c147b2d`，Tree `508dafc55a0efbae25549aceec7b78f0ab1b5993`，父提交 `956b2e7318813c62097d4e0b0e16f633e69b0bb9`。原 PR、原受测与原归档继续作为历史锚点。

| 编号 | 定向结果 | 实际依据 |
|---|---|---|
| R01 | PASS | 真实 Chromium 登录，截取 page/summary 服务响应。主体单独、来源单独、组合、翻页和重置实际核对；第 2 页保持主体筛选，统计计数和重量不受当前页影响。 |
| R02 | PASS | G14 权限写入明确 READ COMMITTED，项目行锁后复核当前权限；审查同类档案和设备写入。每组均由 performance_schema 看到两个独立 MySQL 等待线程。并发撤权返回 0/403，2 名有效管理员降为 1；撤权先提交时写入返回 403，目标档案 0 行。只在修正后的代码上运行断言。 |
| R03 | PASS | 实际 HTTP 比对事件合计 421 kg、主体 A 归属合计 281 kg，组合使用同一条明细。单桶采用明细净重或单桶事件净重，独立双桶按命中明细精确累计，同一事件计数一次。合并计量及含不可归属重量的匹配结果返回 null，记录数仍正常；无匹配为 0。原 MOBA 实测 60.000/0.000，仍保留原件与状态。 |
| R04 | PASS | 原归档的 legacy12-proof.log 为 0 字节，历史成员保留。恢复本地五份原阶段日志，逐份复算。原执行显示 baseline 0、首次应用 0001/0002、重复 applied=0，阶段全退出 0。原隔离实例仅做只读 SQL 历史回查，无重跑。 |

## 命令和结果

- OpenJDK 21、Maven 3.9.12。 `mvn -o -B -ntp -pl yudao-server -am -DskipTests package` 退出 0，编译 release 17。
- `python3 remediation-probe.py` 退出 0。脚本通过隔离 Server 真实 HTTP 和只读锁等待观察进行验证，合成称重夹具写入本任务隔离库。
- `python3 run-tests.py SanitationArchiveSecurityTest SanitationArchiveIntegrationTest SanitationRfidConcurrencyTest` 退出 0，实际 6 项通过、0 跳过。封装命令参数为 `mvn -B -ntp -pl yudao-server -am -Dtest=SanitationArchiveSecurityTest,SanitationArchiveIntegrationTest,SanitationRfidConcurrencyTest -Dsurefire.failIfNoSpecifiedTests=false test`。
- Node 24.24.0、pnpm 10.33.2。 `pnpm ts:check` 与回环配置下的 `pnpm build:local --outDir <隔离目录> --emptyOutDir` 均退出 0。 `node remediation-browser.cjs <隔离目录>` 实际 Chromium 验证退出 0。
- `python3 remediation-moba.py` 退出 0，查询原始样本外部固定 SHA-256、原件 HTTP 及幂等结果。
- 对 R04 原日志检查迁移目标、阶段顺序、5 个退出码，使用隔离容器执行只读 Flyway 历史查询并逐项核对。无需执行 Flyway 写操作。

## 归档及复审

原归档 ZIP 中每份已有成员逐字节校验，新增材料置于 ZIP 内 `remediation/`，不新增附件 D 的 Git 路径。新验收条目对应 AC-07、AC-15、AC-17、AC-38 和 RF-T11。原验收、失败及审核状态均留档。本轮为 Codex 定向结果，继续 REVIEW_PENDING，等待 ChatGPT 独立复审。
