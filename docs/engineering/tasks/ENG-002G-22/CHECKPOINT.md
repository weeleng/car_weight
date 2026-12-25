# ENG-002G-22 检查点

## CP-00 固定基线及直接依赖检查（PASS）

核查日期：2026-12-24（Asia/Shanghai）。

| 项目 | 实际结果 |
| --- | --- |
| 当前会话实际模型 | `session_meta.model_provider=deepseek`；G22 `turn_context`（`2026-12-24T14:33:33.450Z`）为 `model=deepseek-flash`、`effort=max`；G22 后续 token 记录模型均为 `deepseek-flash`；`config.toml` 与模型目录显示 `deepseek-flash` 支持 `max`。上游精确版本后缀 `V4.1-Flash-1214` 无法本机独立观测，如实记录；未触发 STOP-08，未记录凭据。 |
| 业务远端基线 | `origin/master-jdk17` = `8127be05baa5651cda584f64fae85cc79de19e20`，Tree `b6af0c479aa70abb0537072a27430469d81731ff`；任务分支启动时不存在。 |
| 设计归档 | Commit `731aea5b5f210bb49c8600a549dee177272a797c`，Tree `f474ccc1a9a7277023680d248965b74f61a05d4c`，Parent `a516b031a0f1930d50be3988e5329d6e1a0c51c8`；设计目录七份材料 `SHA256SUMS` 全部 OK。 |
| 固定摘要 | `SHA256SUMS` 文件 SHA-256 `d7501921923ea172bdcacef9d26fbd53c635f8edc85144ad4e63ae9ffc365004`；`ATTACHMENT-A-V0010.sql` SHA-256 `45d8ceaa423095e72ae52d76d0265dec7b1bb8319b776b57a041575dbafb39de`。 |
| 白名单 | 业务 34 条（29A/5M），私有证据 6A。29 条 A 在固定 Base 不存在；5 条 M 的 path/mode/Base Blob 全部一致。 |
| 保护路径 | 固定 Base 中白名单外全部 12,376 条路径生成 path/mode/blob 清单，供 CP-FINAL 逐项核查。 |
| 菜单/路由 | 候选菜单 `341210～341216` 在 Base 全部 SQL/seed 无命中；父菜单 `341000` 已由 G14 seed 定义。前端动态路由 `import.meta.glob` 已覆盖 `views/sanitation/**/*`，组件路径可按设计解析。 |
| 模块与依赖 | `yudao-server` 已装配 `sanitation-event-biz` 与 `sanitation-operation-biz`；`event-biz` 现有 tenant/web/security 依赖链，新增 `sanitation-operation-api` 与 `sanitation-base-api` 即可满足公开接口依赖，不新增模块、数据源或循环依赖。 |
| 公开接口/锁 | `sanitation-operation-api`、`sanitation-base-api` 可用；`ProjectAccessApi.lockProject(projectId)` 已存在且强制 MANDATORY 事务，锁项目后重检项目授权，适用于异常创建/转换。 |
| 来源规则 | 已核对 G15 `WeighingReviewMapper` 公开 SQL 常量、G17 任务/点位（`planned_end`、`work_date`、`version`、`result_status`、`result_at`）、G18 最新有效交付修订与 `DeliveryRules.exceeds` 精确比较；不新增阈值或计量算法。 |
| 迁移 Runner | 当前 Runner 支持 `lab/weighing/base/review/collection/delivery/billing/tracklab`，V0001～V0009；`Target` 需新增 `exceptionlab`（`ENG002G22_`/`eng002g22-isolated`，上限 10），Runner 需接受 V0010 并按目标版本上限/结构检查。离线 Maven 构建成功。 |
| 工具链 | JDK 17.0.21.1（运行）与 JDK 21.0.13.1（编译可用）；Maven 3.8.7；Node v24.24.0；pnpm 10.33.2；Vue3 依赖目录存在。 |
| 隔离环境 | Docker 本地已有 `mysql:8.4`、`redis:7.4-alpine`、`rabbitmq` 镜像；尚未创建 G22 容器。共享开发配置 `/home/jimmy/.config/car_weight/application-local.yaml` 权限 `0600`；共享开发库与生产库未写入。 |

CP-00 未触发 STOP-01～12。批准任务分支已从固定 Base 创建：`engineering/eng-002g-22-exception`。

下一步：进入 CP-01，按附件 A 逐字节新增 V0010、扩展 Runner/exceptionlab、实现 operation 领域来源 API 与 event 异常核心。

## CP-01 后端核心业务与迁移（PASS）

- 固定 `V0010__sanitation_operation_exception.sql` 已逐字节落盘，实际 SHA-256 `45d8ceaa423095e72ae52d76d0265dec7b1bb8319b776b57a041575dbafb39de` 与附件 A 一致；V0001～V0009 未修改。
- `exceptionlab` 使用 `ENG002G22_*`、`eng002g22-isolated` 和版本上限 10；Runner 精确接受 V0001～V0010，保持既有目标上限及结构/历史校验，并为 V0010 增加两表、列、索引、约束和 MySQL 8.4 CHECK 表示形式校验。
- 隔离 MySQL 8.4.13 空库完成显式 baseline 0 → validate → migrate → validate → 重复 migrate（applied=0）；已验证 V0009 库保留原 9 条历史及旧数据并仅升级到 V0010，旧 `tracklab` 目标仍拒绝越上限。结果固定于 `/tmp/eng002g22-input/out/upgrade-verification.json`。
- 已实现公开只读领域接口 `OperationExceptionSourceApi` 与 Spring `MANDATORY` 只读实现，覆盖 WEIGHING、TASK、TASK_POINT、DELIVERY，复用 G15 称重审核公开条件、G17 任务/点位口径与 G18 最新有效交付修订及精确阈值比较；源快照为固定顺序 UTF-8/LF JSON 并计算 SHA-256。
- 已实现两张异常表领域 DO/Mapper、状态机、活动事件唯一防重、请求幂等、项目锁及锁后重授权、追加式日志同事务、失败完整回滚、租户/项目/来源联合校验与六个真实 HTTP 接口。
- 模块单元测试最终 10/10 PASS：`OperationExceptionRulesTest` 5/5、`OperationExceptionSourceApiTest` 5/5。

CP-01 首次问题与复验：

1. 隔离环境试配领域权限时，两笔失败发生在建表前授予领域表权限（`ERROR 1146`）。记录保留在 `/tmp/eng002g22-input/logs/failure-01-grant-before-v0010.json`、`failure-02-domain-grant-before-migration.json`；调整为先真实迁移再授权后成功。
2. Runner 首次迁移已应用 V0010，但 MySQL 8.4 将 CHECK 字符串规范化为 `_utf8mb4\'...\'`，Runner 因表示形式差异退出 2。补齐仅针对字符集引入符与转义引号的规范处理，数值、列、操作符、值与顺序校验未弱化；随后 validate、重复 migrate 及 V0009 升级均通过。首次失败输出被后续同路径成功日志覆盖，保留实际观察结果而不伪造原日志。
3. operation 模块首次编译因 SQL 注解参数非编译期常量失败；改为编译期常量拼接后 `sanitation-operation-biz`、`sanitation-event-biz`、`yudao-server` 定向编译与打包通过。
4. 单元测试首次运行受沙箱内 Mockito self-attach 限制；改为显式 Stub 并修正两处测试字段编译错误后，最终 10/10 PASS。

## CP-02 业务接口与 Vue3 页面（PASS）

- 六个固定接口、两张真实菜单及菜单权限 seed `341210～341216` 已完成；未修改既有角色或生产装配。
- 已新增 Vue3 API、异常待办页、异常事件管理页和详情/处置组件；页面强制项目、单来源类型和左闭右开日期窗口（最多 31 天），实现真实筛选/分页、已有活动事件入口、候选登记、人工登记、状态操作、追加日志、原业务来源标识及权限门控。
- `pnpm ts:check` PASS；`pnpm build:local` PASS（3611 modules transformed）。
- 真实 Windows Microsoft Edge 联调 PASS：两动态菜单、真实登录、候选 8 条与规模项目 10,000 条分页、已有活动事件入口、WEIGHING 候选登记、`START → NOTE → RESOLVE → CLOSE` 历史 5 条、人工登记与 `DISMISS`、状态筛选、无项目客户端错误提示、受限账号 UI 隐藏及浏览器上下文内真实 403。产物位于 `/tmp/eng002g22-input/browser/`（4 张截图、授权/受限网络记录及 `browser-summary.json`）。
- 浏览器验证首次 4 次失败均为自动化驱动问题：表单项祖先链定位、完整来源文案精确匹配、框架无默认 header 关闭按钮、人工来源编号/摘要重复文本触发严格模式；逐项修正测试驱动后成功，未修改业务验收口径。

## CP-03 集中测试及实际联调（PASS）

- 真实服务与隔离库（MySQL 8.4.13、独立 Redis 7.4、RabbitMQ、JDK 17.0.21.1）启动成功；共享开发库与生产库未连接或写入。
- `SanitationExceptionIntegrationTest`：6/6 PASS（候选精确性、上海自然日边界、最新审核/交付修订、来源快照、活动事件防重、状态机、幂等、输入拒绝）。
- `SanitationExceptionSecurityTest`：4/4 PASS（模块/来源双向权限、WEIGHING/DELIVERY 组合权限、创建/处置/关闭分离、同租户跨项目、跨租户、ID 猜测、项目及角色撤权后拒绝和恢复）。
- `SanitationExceptionConsistencyTest`：7/7 PASS（真实并发唯一性、同请求并发幂等、同版本并发仅一成功、日志插入故障使主表/状态完整回滚并可同请求安全重试、项目锁后项目/动作/来源三类重授权、车辆调拨及事件关闭不修改源事实与快照、规模查询与真实 EXPLAIN）。
- AC-16 独立真实 Spring 验证：14/14 领域用例 PASS，实际 `OperationExceptionSourceApiImpl$$SpringCGLIB` 代理、真实 `SecurityFrameworkServiceImpl`/`PermissionApiImpl`、外层 `REPEATABLE_READ/readOnly` 与 `READ_COMMITTED/write` 均被数据库确认；无事务调用被 `MANDATORY` 拒绝。
- AC-18：42 张既有 sanitation 业务表均有非空合成事实，候选查询、来源登记/处置、人工事件处置及原领域查询前后计数与完整内容摘要一致；`sanitation_ingest_event.raw_payload` 87 字节及 SHA-256 `e4adb10c7874c1ddf98cdedd7cbe104024834a3a0890c8fc6908307a890a0872` 前后一致且匹配原 `payload_sha256`。
- AC-20：隔离项目 `13225` 含 10,000 称重、1,000 任务、1,000 交付来源与 1,000 异常事件；真实接口实测耗时（毫秒）称重 142、任务 22、交付 35、事件 20，均按项目与 `LIMIT` 有界返回。MySQL 对 10,000 称重查询选用 `ix_received_time`；3 个约 1,000 行来源表确有候选索引但优化器选择约 1,000 行项目范围扫描，已如实记录实际 EXPLAIN，不宣称生产容量或 SLA。
- 原有称重审核、收运任务、交付记录查询真实正向冒烟均成功，INGEST/Outbox/Inbox 原件和所有原业务事实保持不变；未新增费用、定位、自动扫描、通知、附件或外部系统写入。

CP-03 首次失败、修复及复验：

1. Integration attempt-01：3/6 失败，实际根因为隔离运行账号缺少 MySQL `FOR UPDATE` 所需 `UPDATE` 权限；恢复 `sanitation_project` 与异常日志表锁读权限后 attempt-02 仅剩 2 个测试断言语义问题（内部 `data` 重复解包、非法跃迁误期望 400），修正测试后 attempt-03 6/6 PASS。日志：`junit-integration-attempt-01/02/03.log`。
2. Security attempt-01：3/4 失败（测试将仅关闭账号的合法 `DISMISS` 误判为拒绝、跨租户请求头使用了错误租户、重复解包）；attempt-02 又发现将人工事件误要求来源权限；修正测试驱动后 attempt-03 4/4 PASS。日志：`junit-security-attempt-01/02/03.log`。
3. Consistency attempt-01：2 失败 1 错误（EXPLAIN 断言、调拨事件误用项目 13221、隔离 MySQL 二进制日志拒绝触发函数）；启用仅限隔离容器的 `log_bin_trust_function_creators`、补齐项目参数和真实表格 EXPLAIN 读取后，attempt-02/03 暴露测试断言/逗号索引解析问题，attempt-04 7/7 PASS。日志：`junit-consistency-attempt-01/02/03/04.log`。
4. 真实 Spring 领域验证首次因本地 fat-jar 解压目录参数错误未编译，修正路径后 14/14 PASS；编译失败日志见 `g22-domain-verifier-javac.log`，通过结果见 `out/g22-domain-auth.json`。
5. 根工程全量离线 `mvn -o -DskipTests package` 因本地缓存缺少与本任务无关的 BOM 元数据提前失败；按授权边界改用 `mvn -o -pl yudao-server -am -DskipTests package`，44 个必需 reactor 模块全部 BUILD SUCCESS。

截至 CP-03，未触发 STOP-01～12；以上失败均已保留并在授权范围内完成隔离纠正或测试驱动修正。下一步固定实际受测 Commit/Tree 并执行 CP-FINAL。

## CP-FINAL 固定受测、证据与最终交付（REVIEW_PENDING）

- 固定受测 Commit `bb4d7f2b356135a281702bd2c09c873ed8f57ac1`，Tree `41d31ff64eed56d7de466aa3eb9e4ca33eda9083`。固定受测后只修改 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份文档，业务代码 Tree 不变。
- 私有证据 Commit `ee95eb146edba5fe4b859dc9023620b780940868`，Tree `a335d25afdc33ea361add874241269173ba40d84`；六条限定路径集中归档于 `evidence/ENG-002G-22/`。`SHA256SUMS` SHA-256 `4b528368f23af736cf1fc06700d1cdee3d58c7dce27f0ad3e1cc3860103b92c4`，ZIP SHA-256 `bc9dc1976eb7220ac19e84cf9c15532df17f08facf7aa2a9850bd50e82d429ae`，ZIP 成员 `82`。
- 34 条业务白名单最终 34/34 存在；固定受测时为 31 条（其余 3 条为受测后新增交付文档），受测后仅 4 份文档变化；12,376 条保护路径 mode/Blob 全部一致，V0001～V0009 共 9 份原字节未变。
- AC-01～22 逐项 PASS，详见 [DELIVERY.md](DELIVERY.md) 与 [EVIDENCE.md](EVIDENCE.md)；STOP-01～12 无未关闭触发项，STOP-09 的历史失败均保留并复验关闭。
- Draft PR [#54](https://github.com/weeleng/car_weight/pull/54) 保持 Draft、目标 `master-jdk17`；未合并、未关闭、未部署生产。
- 模型、耗时、Token 与费用记录见 [EVIDENCE.md](EVIDENCE.md) 及私有证据 `environment.json`；固定恢复入口为 [chatgpt-recovery-handoff.md](chatgpt-recovery-handoff.md)。

最终状态：`REVIEW_PENDING`，等待 ChatGPT 工程主控独立审核。
