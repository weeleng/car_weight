# ENG-002G-24 证据说明

本任务只使用固定生效授权、原固定设计、当前任务及直接依赖；未重复审核 G12～G23 已关闭任务，未重跑未受影响历史测试。

## 证据入口

私有证据仓库为 `weeleng/car_weight_evidence`；本任务仅新增 `evidence/ENG-002G-24/` 六条路径：`acceptance.md`、`environment.json`、`implementation-manifest.tsv`、`protected-files.tsv`、`validation-evidence.zip`、`SHA256SUMS`。固定受测为 `2e74cb6e90bdda185cffaee9c3abcf8daabd0b9f` / Tree `549dd989faf2142fb3eefa5a5ccbd6fdfa6d89f1`；归档 D1 为 `22b40ac3f8e357000eca9afaec97f0e2923fac0a` / Tree `8f0c2c1f2c5f370ee9ef3c85b5fd7aba11896e62`，最终 D2 为本提交。

私有证据固定于 Commit `3233ab0d41ca8c278e0fd4fcd08acd768ed76339` / Tree `f889d59e512940fe3cb0444d6511368414eb955c`；集中提交相对父提交 `1642c7a` 仅新增六条受限路径，未覆盖固定设计、授权或历史证据。`SHA256SUMS` 自身 SHA-256 为 `d4b0b7ed8198fb35567c32928a88d002417e915616f846079f5a76685fa699d2`。

`validation-evidence.zip`（`746111` 字节，SHA-256 `c30c005b69d908ccdfff3751a716e303386681a034b78040fd358feab17a6fd1`，105 成员）包含：

- `results/`：CP-00 白名单/保护路径、迁移验证、45 项数据库约束、三阶段故障注入、预览状态、权限锁、调拨/点位并发、跨项目/复制冲突、G17 冒烟、220 行历史保护、规模/EXPLAIN、API/浏览器及直接 Spring 验证结果；
- `surefire/`：四个 JUnit XML（共 16/16）；
- `logs/`：最终 Maven/Runner/Vue3 构建、JUnit 失败与通过、Runner 迁移、浏览器失败与通过、首次失败摘要；
- `scripts/` 与 `java/`：不包含凭据的隔离初始化、迁移、接口/权限/并发/故障/保护/规模/浏览器验证脚本及真实 Spring 验证器；
- `screenshots/`：8 张主流程 Edge 截图和 1 张超大整数 ID 截图；
- `members.json`：逐项记录成员路径、原始字节长度与 SHA-256；外层 `SHA256SUMS` 覆盖其余五份外层文件。

## 关键实测

### 授权、迁移与历史

- 实际读取生效授权 `1642c7a`（文件 SHA `f749ba...`）；原设计 `ee50210` 七文件摘要均匹配。固定 Base `a94244` 的 `master-jdk17` 实查一致；任务分支从 Base 创建。
- 全新隔离库 53 张 sanitation 表、13 行历史（baseline+V0001～V0012）；重复 migrate 0。V0011 非空库 47→53 表，原 47 表摘要和 0～11 历史不变，仅应用 V0012；旧 `settlementlab` 拒绝 V0012。
- 52 项约束元数据与 45 项真实负向 SQL 全部核验；错误 scope、非法版本/状态/mask/日期/时间/序号及重复请求/版本/点/日/任务均无残留，正常对照成功。
- V0001～V0011 SHA-256 保持；V0012 与附件 A、菜单种子与附件 E 均字节一致。

### 事务、权限、并发与保护

- 真实 Spring 直接调用 11/11 PASS；领域 Bean 为 AOP 代理，写事务 `READ_COMMITTED` + rollbackFor=Exception，读/预览 `REPEATABLE_READ`，项目锁 MANDATORY。
- 项目锁等待可观察时撤项目成员或撤 `route-manage` 菜单均返回 403、`persistedRowsForRequest=0`；恢复后原请求成功。
- MySQL 临时触发器在任务插入、来源插入、日志插入三阶段失败，三阶段均完整回滚；移除后同 UUID/同内容重试成功，最终触发器残留 0。
- 调拨、来源单元禁用与生成并发均以后到事务观察已提交状态并拒绝写入；逆序车辆输入两批成功；跨项目 G17 任务与复制任务均导致生成 400 且 G24 generation 保持 0。
- 53 张 sanitation 表、220 条既有行确定性摘要前后完全一致；仅允许新增计划/任务/点/日志/六表行变化；INGEST 原件 32 字节与 SHA-256 `3e2b5f148bca078df62b536df0986190b2d076d16808c2d9dc2cbe9088d17c2d` 前后一致并匹配存储字段。

### 规模、SQL 与浏览器

- 101 班次/preview 3 页 50/50/1、COUNT=101、全 READY；100 班次/1000 点生成 1 计划/100 任务/1000 点/100 来源/1 日志，101 班次与 101 点拒绝且无写入。合成规模耗时已在 `scale-verification.json` 固定（预览页 1/2/3：1675.784/1601.687/65.915 ms，生成：4442.734 ms，生成分页 17.657 ms），不外推 SLA。
- 实际 general_log 捕获 6 类 Mapper SQL 并 EXPLAIN：占用 const `uk_g24_gen_day`，任务冲突 range `ix_collection_task_vehicle`，生成分页使用 `ix_g24_gen_source`/主键，预览页使用 `uk_g24_rv_scope`/`ix_g24_sv_route`/点位索引；COUNT 对 v 表 101 行集选择 ALL 约 105 行并保留完整 scope/日期/星期谓词，未做跨项目应用层加载，未据此修改 DDL/索引。
- Microsoft Edge `125.0.2535.67` 完成真实登录、线路创建/升版、班次旧线路绑定/跨日编辑/停用、预览选择、生成草稿、已生成显示、G17 计划列表/来源页和只读权限拒绝；响应与页面均保持 >2^53 ID 字符串。
- JUnit 16/16；最终构建 JDK17/Maven3.8.7、Node v24.24.0/npm11.21.3、Runner/Vue3 均 exit 0。

## 首次失败与复验

详见 `CHECKPOINT.md` 与 ZIP `logs/first-failures.md`。核心包括：规则跨日/控制字符单测失败、`expectedVersion` DTO 类型缺陷、并发窗口夹具错误、车辆调拨/点位接口方法与隔离权限缺口、浏览器车牌 fixture/编辑弹窗竞态、迁移/约束/保护/故障/预览/规模提取/API 边界脚本问题。均已修正或按真实数据库语义复验，未删除失败或降低验收标准。

## 模型与边界

实际会话可观测 `provider=deepseek`、`model alias=deepseek-flash`、`reasoning effort=max`；上游精确 `V4.1-Flash-1214` 后缀不可本机独立观测。证据打包快照 `2026-12-25T13:11:23.852201+00:00`；自 G24 指令进入/最近 turn context `2026-12-25T11:37:48.029000+00:00` 起实际墙钟耗时 `5615.823` 秒（`93.597` 分钟，不代表模型有效推理时间）。Token 增量：input `183265034`、cached_input `182984704`、cache_write_input `0`、output `441396`、reasoning_output `217941`、total `183706430`（cached/reasoning 未重复累计）；费用 `UNKNOWN`，未估算。详情固定于 `environment.json`。未包含数据库/账号口令、认证 Token、API Key、原始 Spring 调试日志或生产数据；继承全部历史限制、未批准技术决定与 BLOCK-001～007。

当前状态保持 `REVIEW_PENDING`，不得自行合并 PR、关闭任务或执行生产迁移/部署。
