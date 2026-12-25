# ENG-002G-24 检查点

## CP-00 固定基线及直接依赖检查（PASS）

核查日期：2026-12-25（Asia/Shanghai）。

| 项目 | 实际结果 |
| --- | --- |
| 当前会话实际模型 | `session_meta.model_provider=deepseek`；CP-00 turn context 为 `model=deepseek-flash`、`effort=max`。上游精确 `V4.1-Flash-1214` 后缀无法本机独立观测，按批准方式保留限制；未触发 STOP-08，未记录凭据。 |
| 业务远端基线 | 远端 `master-jdk17` = `a94244b56b8fa53a4f11392ce3376eeb73f9e56d`，Tree `fecc5a0e2cd6a9fa179108e4a1b0809863852a51`；由该固定 Base 创建 `engineering/eng-002g-24-route-schedule`。 |
| 生效授权 | `OWNER-IMPLEMENTATION-AUTHORIZATION.md` 固定于 `1642c7a971746124dd076206e82467960a8a1fc7`，Tree `6e542dec232edcf9d94ff2934b239178ed35f0f9`，文件 SHA-256 `f749ba118b49d1be39d011ee0b6b096973f188e08484d18b0fb7efc20053a321`；实际读取并确认批准状态为 `IMPLEMENTATION_AUTHORIZED`。 |
| 固定设计 | 原技术设计提交 `ee50210ff3f8ffaf16775b571065802773031540`，Tree `f34af5b0fbe49393151121ba45ac2666b1b2a8c2`；七份设计文件与 `SHA256SUMS`（自身 SHA-256 `08d0d6e8...`）全部匹配。设计中的历史 `IMPLEMENTATION_NOT_AUTHORIZED` 未被误判为当前状态。 |
| 白名单 | 业务 43 条（39A / 4M），私有证据 6A。39 条 A 在 Base 均不存在；4 条 M 的 path/mode/Base Blob 均匹配。 |
| 保护路径 | 固定 Base 白名单外 12,439 条路径生成 path/mode/blob 清单，用于固定受测及最终交付核查。 |
| 菜单/依赖 | 候选菜单 `341230～341238` 与组件/权限/路径无冲突；父菜单 `341000` 存在。复用现有 Operation/Event/Base/Device API、G17 服务/锁/日志、RuoYi 安全及 Vue3 组件；无 POM 或新增依赖。 |
| 隔离环境 | 专用 `routelab` / `ENG002G24_*` / `eng002g24-isolated`，隔离 MySQL 8.4.13、独立 Redis/RabbitMQ；共享开发库和生产库未连接或写入。 |

CP-00 未触发 STOP-01～13，直接进入 CP-01。

## CP-01 数据库及核心业务（PASS）

- `V0012__sanitation_collection_route_schedule.sql` 与附件 A 字节一致，SHA-256 `ab9cd7b6bc251fb7dc8e8dfb8d2522d87e9ae17c89c99cb7d181f4e8fbb430a3`；菜单种子与附件 E 字节一致，SHA-256 `f54a75f28df8cb5344cb4fe94c8e2dfdf146f5abab14b2a78cd0fe9c5d4da649`。V0001～V0011 原字节未变。
- `Target`/`Runner` 仅新增 `routelab`（上限 12）、V0012 脚本、六表结构校验及新 `request_id`/`request_sha256`/`point_key` ASCII 二进制校验；lab/weighing/base/review/collection/delivery/billing/tracklab/exceptionlab/settlementlab 原上限与校验保持。
- 隔离 MySQL 8.4.13 全新库：显式 baseline 0 → V0001～V0012 共 12 条 SQL → validate → 重复 migrate `applied=0`；最终 53 张 sanitation 表、13 行历史（baseline + 12）。
- V0011 非空升级库：升级前 47 表、12 行历史、19 张非空原表；切换 `eng002g24-isolated` 后仅应用 V0012，旧 47 表行数与完整内容摘要全部不变，历史 0～11 不变，新增六表与一条 V0012 历史；旧 `settlementlab` 以退出码 2 拒绝 V0012 历史。
- 六张新表共 52 项元数据约束；45 项真实负向 SQL 覆盖错误 scope/租户/项目 FK、非法状态/版本/启用/删除/actor/mask/日期/时间/序号及重复版本/请求/点/日/任务，全部取得预期 MySQL 目标约束/索引或列域拒绝，拒绝后无残留；六个正常对照均成功。
- 已实现六表 DO/Mapper、线路/班次不可变版本、根 current_version CAS、确定性请求摘要及幂等重放、项目锁后重授权、车辆升序锁、按日预览、原子生成草稿、G17 `PLAN_GENERATE` 同事务日志及追加式来源；未修改 G17 历史表/API 实现或既有金额/计量口径。

CP-01 首次问题与复验：

1. 升级夹具首次缺少 `sanitation_service_point.point_type` 必填值；修正隔离合成夹具后升级保护通过，事务未留下部分数据。
2. 约束验证脚本首次清理条件误给 `sanitation_vehicle` 加 `project_id`、一次重复请求夹具未复用同一 requestId，且 `week_mask=128` 实际先被 `tinyint` 范围以 MySQL 1264 拒绝而不会到达 CHECK；修正夹具并按真实数据库语义记录。最终 45/45 真实负向验证通过，未将语法/列数错误当作 PASS。

## CP-02 业务接口及 Vue3 页面（PASS）

- 实现附件 B 的 16 个 HTTP 路由（3 个 Controller）：线路 page/get/versions/create/update/set-enabled；班次 page/get/versions/create/update/set-enabled；生成 preview/generate/page/get。
- DTO 严格拒绝未知字段及错误 JSON 数值/字符串类型；ID 响应均为字符串，日期输出 `YYYY-MM-DD`，UTC 时刻输出带 `Z` 的 ISO-8601；请求摘要不暴露内部哈希、租户或凭据。
- 服务入口均再次执行租户、项目成员、管理员、查询/管理/生成/原 plan/dispatch/query 权限；写路径均为 `READ_COMMITTED + rollbackFor=Exception`，读/预览列表为 `REPEATABLE_READ`，无真实事务时失败关闭。
- 实现 `templates.ts`、`route.vue`、`RouteVersionDialog.vue`、`schedule.vue`、`ScheduleVersionDialog.vue`、`generation.vue` 六个前端路径；复用项目/车辆/责任主体/来源单元现有选档、分页、弹窗、权限指令和 G17 计划列表。
- `npm run ts:check` 与 `npm run build:local` 均退出 0；Prettier 对六个新增前端文件检查通过。

CP-02 首次问题与复验：

1. 真实 HTTP 首次调用线路升版时 `expectedVersion` 因 DTO 声明为字符串而返回 400；合同使用整数版本，修正三个写命令 DTO 与规则后重建并复验通过。
2. 浏览器首次在班次车辆下拉失败：隔离车辆实际车牌为 `G24-TV41/G24-TV42`，fixture 错写为 `G24-TV24141/G24-TV24142`；修正 fixture 后继续验证。
3. 浏览器随后发现编辑线路时弹窗在异步详情返回前即显示，早期输入被详情回填覆盖，导致提交旧名称；将线路与班次编辑弹窗改为完成详情/选档加载后再显示，重建前端并复验版本更新正确。
4. 隔离合成账号初始密码超过框架 4～16 位校验；轮换为 12 位本地随机值；只读角色补齐父菜单后才由真实 `get-permission-info` 返回查询权限。上述均为隔离夹具问题，未降低生产校验。

## CP-03 集中测试及实际联调（PASS）

- JUnit 四个文件共 16/16 PASS：`CollectionTemplateRulesTest` 6/6、`SanitationCollectionTemplateIntegrationTest` 5/5、`SanitationCollectionGenerationConcurrencyTest` 3/3、`SanitationCollectionTemplateSecurityTest` 2/2；保留首次失败与会话/日志复验记录。
- 真实 Spring 应用上下文直接调用真实 CGLIB 领域 Bean：11/11 PASS；`routeService`、`scheduleService`、`generationService`、`projectAccessService` 均为 AOP 代理，写事务均为 `READ_COMMITTED`、rollbackFor=Exception，项目锁为 MANDATORY。缺权限、非成员、普通成员写、跨项目/租户、缺 dispatch 的直接调用均 403，无持久化。
- 项目锁真实等待：直接服务请求等待 `sanitation_project` 锁时撤项目成员，锁后 403 且同 UUID 无写入；先撤权后调用同样 403；恢复后原请求成功。另经真实 RuoYi 菜单 API 在锁等待期间移除 `route-manage`，锁后 403、`persistedRowsForRequest=0`，恢复后原请求成功。
- 三阶段真实故障注入（隔离 MySQL 临时触发器，任务插入、生成来源插入、日志插入）均使事务完整回滚；移除触发器后同一 UUID/原内容重试成功，最终无残留触发器。
- 真实 G24 集成：线路/班次历史不可变、旧 enabled 线路版本显式绑定、停用/启用快照刷新、跨日窗口、同批时间冲突、跨项目手工任务和 G17 复制任务冲突、取消任务/取消计划不释放生成占位、G17 发布/执行/完成与生成来源保持，均通过。
- 预览状态实测：READY、TIME_CONFLICT、ROUTE_DISABLED_OR_INVALID、VEHICLE_UNAVAILABLE_OR_WRONG_CATEGORY、POINT_UNAVAILABLE、锁等待期间版本变化后的 STALE/DATE_OR_VERSION_CHANGED 均符合契约；连续预览不写 G24/G17 表。
- 调拨/来源单元禁用与生成并发：真实 API 竞争后生成在已提交变更之后拒绝写入，后续请求观察新状态；隔离车辆调拨与来源单元恢复成功。G17 手工任务并发与两批逆序车辆锁顺序测试通过。
- 非空历史保护：53 张 sanitation 表、220 条既有行的确定性摘要前后全部一致；仅允许的生成/计划/任务/点/日志表出现新增行；`sanitation_ingest_event.raw_payload` 32 字节、计算/存储 SHA-256 `3e2b5f148bca078df62b536df0986190b2d076d16808c2d9dc2cbe9088d17c2d` 前后一致。
- 规模与 SQL：101 个班次（10 车辆、不冲突 5 分钟窗、10 点/线路）真实预览 3 页 `50/50/1`、COUNT=101，全部 READY；100 班次/1000 点生成一次提交成功，计划 1、任务 100、任务点 1000、来源 100、PLAN_GENERATE 日志 1；101 班次与单线路 101 点均拒绝且零写入。合成规模实测耗时（毫秒）：预览第 1/2/3 页 1675.784/1601.687/65.915，100×1000 生成 4442.734，生成分页 17.657；不外推生产 SLA。
- 实际 general_log 捕获 6 类完整 Mapper SQL 并 EXPLAIN：生成占用使用 `uk_g24_gen_day` 的 const 1 行，任务冲突使用 `ix_collection_task_vehicle` range 约 11 行，生成分页使用 `ix_g24_gen_source`/主键，预览页使用 `uk_g24_rv_scope`/`ix_g24_sv_route`/主键及点位索引；预览 COUNT 在 101 班次小规模集上对版本表 `v` 选择 ALL、约 105 行，同时仍保留 `tenant_id/project_id/deleted/日期/星期` 条件，未出现跨项目应用层全量加载；客观记录小规模优化器选择，未据此修改 DDL/索引。
- 受影响 G17 冒烟：生成计划可由原 G17 `/plan/copy` 复制出 1 任务/2 点，生成来源条数不变；原计划/任务台账可读，未新增称重/账单/执行事实。
- 浏览器：Microsoft Edge `125.0.2535.67` 真实登录创建线路、升版、用旧线路版本创建班次、编辑跨日班次、停用班次、跨日预览/选中/生成、显示已生成并通过原计划进入 G17 列表、生成来源页查询均通过；只读账号无写/生成按钮，直接预览 API 返回业务码 403 且无数据。共 11 组真实请求响应、8 张主流程截图、1 张超大 ID 截图；`9007199254740993` 在 API 响应和页面保持精确字符串。
- 构建：JDK `17.0.21.1`、Maven `3.8.7`、Node `v24.24.0`、npm `11.21.3`；最终 Maven/Runner/Vue3 构建均退出 0。

CP-03 首次失败、修复与复验：

1. 规则单测首次 2 项失败：`window(9999-12-31, offset=1)` 的本地跨日未按本地日期拒绝，以及 `strip` 前未拒绝控制字符；修正本地日期域和控制字符校验后 6/6 PASS。
2. 集成测试首次 3 项失败：`expectedVersion` DTO 类型偏差为实际接口缺陷，另有一处手工任务比较基线取早；修正 DTO/测试后 5/5 PASS。
3. 并发首次失败是测试窗口写成相邻而不重叠，两个请求均合法成功；对齐真实重叠窗口后 3/3 PASS。
4. 真实 Spring 领域验证首次编译类型错误、随后 `INNODB_TRX` 视图未返回等待行但 `performance_schema.data_locks` 已实际显示 `sanitation_project|RECORD|X|WAITING`；改为以实际 data_locks 等待加请求阻塞时序为证据后 11/11 PASS。
5. 故障注入脚本首次触发器复合语法错误、第二次 Python 字符串语法错误；修正后三阶段全部完整回滚并同 UUID 重试成功。
6. 预览状态脚本首次在所有请求完成后因 Python 线程池方法名错误未落盘；修正后六种状态（含锁等待期间版本 STALE）全部 PASS。
7. 调拨/点位并发脚本首次用 GET/PUT 方法名不符（405），随后隔离运行账号缺少 `sanitation_vehicle_history` UPDATE/INSERT 和 `sanitation_service_point` UPDATE 权限返回 500；补齐最小隔离 DML 权限并使用正确 POST 后 PASS。
8. 跨项目/复制冲突脚本首次“生成前计数”误用错误租户 ID，修正为真实 tenant 后跨项目与复制任务均 400 拒绝且 G24 生成行保持 0。
9. 保护验证脚本首次 mysqldump 输出二进制 UTF-8 解码失败；改为直接读取原始字节后 220 条旧行全部一致。
10. 规模 SQL 提取首次仅匹配 1/6（MySQL general_log 规范化运算符空格）；保留 `scale-verification-attempt01.json`，按实际日志原文修正提取后六类 SQL/EXPLAIN 完整，核心规模操作首次即通过。
11. API 边界脚本首次把纯数字 requestId 调用 `.upper()`，并未真正测试大写 UUID；删除误建临时线路并改用含十六进制字母的大写 UUID 后 10/10 PASS。
12. 浏览器历经车辆车牌 fixture 错误、编辑弹窗异步回填竞态、截图加载动画时序；先后修正 fixture 与真实前端竞态、重建/格式化前端，最终 attempts 05/06 与超大 ID 浏览器复验通过。

## CP-FINAL 固定受测、私有证据及最终交付

- 固定实际受测 Commit：`2e74cb6e90bdda185cffaee9c3abcf8daabd0b9f`；Tree：`549dd989faf2142fb3eefa5a5ccbd6fdfa6d89f1`。
- 归档时交付 D1：`22b40ac3f8e357000eca9afaec97f0e2923fac0a`；Tree：`8f0c2c1f2c5f370ee9ef3c85b5fd7aba11896e62`。D1 相对固定受测仅修改/新增 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份交付文档。
- 私有证据 Commit：`3233ab0d41ca8c278e0fd4fcd08acd768ed76339`；Tree：`f889d59e512940fe3cb0444d6511368414eb955c`。相对父提交 `1642c7a971746124dd076206e82467960a8a1fc7` 仅在 `evidence/ENG-002G-24/` 新增批准的六条路径；原 G12～G23 证据、固定设计与授权文件未覆盖。
- 私有证据 `SHA256SUMS` 自身 SHA-256：`d4b0b7ed8198fb35567c32928a88d002417e915616f846079f5a76685fa699d2`。`validation-evidence.zip`：`746111` 字节，SHA-256 `c30c005b69d908ccdfff3751a716e303386681a034b78040fd358feab17a6fd1`，共 `105` 成员（`104` 内容成员 + `members.json`）；所有成员长度与哈希逐项匹配。
- Draft PR [#56](https://github.com/weeleng/car_weight/pull/56)：目标 `master-jdk17`，D1 Head `22b40ac3f8e357000eca9afaec97f0e2923fac0a`，状态 `OPEN`、Draft、未合并，变更 43 条批准路径。
- 最终交付 D2 为本提交，相对固定受测仍仅四份交付文档变化；D2 不伪造自引用提交 SHA，固定远端链接由推送后的 D2 Commit 回读。
- 业务、测试、V0012、Vue、POM、保护路径及固定受测代码 Blob 保持不变；V0001～V0011 原字节保持；最终状态保持 `REVIEW_PENDING`。
