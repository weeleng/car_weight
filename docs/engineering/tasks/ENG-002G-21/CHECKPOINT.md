# ENG-002G-21 检查点

## CP-00 实施准备（PASS）

核查日期：2026-12-24（Asia/Shanghai）。任务分支 `engineering/eng-002g-21-analysis` 已从固定 Base 创建。

| 项目 | 实际结果 |
| --- | --- |
| 业务远端目标 | `origin/master-jdk17` = `49718e6d54d84f81063923cfb7afef22b028f948` |
| 固定 Base Tree | `bebdb532fdaa1a20f0111f59bbf21b23b4953d3d`（实际一致） |
| 任务远端分支 | 启动时 `refs/heads/engineering/eng-002g-21-analysis` 不存在 |
| 固定设计归档 | Commit `d9bb060fa8eac0637deb722fac061f5e4078f2c8`；Tree `5083a1de0a7bc654efebfb94151b0a005417f5b1`（实际一致） |
| 固定材料摘要 | `SHA256SUMS` 四项全部 OK |
| 白名单 | 34 条：业务 28（26A / 2M）、私有证据 6（6A）；两个 M 路径的 Base Blob 和 mode 均一致，26 个 A 路径在 Base 不存在 |
| 菜单 | 候选 ID `341200/341201/341202` 在 Base 全部 SQL/seed 无命中；父菜单 `341000` 已由 G14 seed 定义 |
| 权限 | 既有权限拼写核实：`sanitation:weighing:query`、`sanitation:statistics:export`、`sanitation:collection:query`、`sanitation:delivery:query`、`sanitation:weighing-review:query`、`sanitation:delivery:export`、`sanitation:billing:query`、`sanitation:billing:export`；`sanitation:analysis:query/export` 尚未存在 |
| 模块与依赖 | `sanitation-analysis-biz` 已在 Reactor，尚未被 `yudao-server` 装配；计划仅增加 operation-api、billing-api、base-api 与现有 RuoYi web/security/tenant/excel/test 依赖，无新数据源/循环/DDL |
| 既有业务入口 | 称重 `/sanitation-archives/weighing`；任务 `/sanitation-archives/collection-task`；交付 `/sanitation-archives/delivery-ledger`；账单 `/sanitation-archives/billing-ledger`。既有页面未读取本页项目/月份参数，前端将明确提示跳转后重新筛选 |
| 保护迁移 | V0001～V0009 原 SHA-256 已记录；本轮不修改任何历史迁移 |
| 模型运行配置 | 运行时记录：`model=deepseek-flash`、`model_provider=deepseek`、`model_reasoning_effort=max`；配置目录显示 `DeepSeek-Flash` 且支持 `max`，运行时会话元数据与配置一致。最新正式指令指定 `DeepSeek-V4.1-Flash-1214 Max`，固定设计 §6/§7 文本为 `DeepSeek-V4-Pro Max`；本地可核实配置为上述别名且推理强度为 `max`，无法独立观测上游版本后缀，不记录凭据。 |
| 工具链 | 运行时 JDK 17.0.21.1；编译环境同时可用 JDK 21；Maven 3.8.7；Node v24.24.0；pnpm 10.33.2 |
| 隔离环境 | 本机可用独立 `mysql:8.4`、`redis:7.4-alpine`、`rabbitmq` 镜像；CP-03 仅在隔离容器/测试库写入，不写共享开发库或生产库 |

CP-00 未触发 STOP-01～10。固定设计 §6/§7 文本中的模型名称为 DeepSeek-V4-Pro，而本次负责人正式集中实施指令明确指定 DeepSeek-V4.1-Flash-1214 Max；按最新正式授权执行并结合本地实际生效的 `deepseek-flash` + `max` 配置记录，不记录任何密钥。

下一步：进入 CP-01，按附件 A 实现领域只读聚合 API、统计窗口与权限预检。

## CP-01 后端核心业务能力（PASS）

- 已启用 `sanitation-analysis-biz` 并在 `yudao-server` 装配；分析模块仅依赖 `operation-api`、`billing-api`、`base-api` 及现有 RuoYi web/security/tenant/Excel/test 依赖，无新数据源、消息、缓存、定时任务或 DDL。
- `operation-api/biz` 新增只读 `AnalysisOperationApi`、SQL/聚合 Mapper 与实现：称重复用既有 `CollectionStatisticsService/StatisticsQuery/StatisticsSql`，并补充已知/未知重量覆盖计数；任务按 `work_date` 全月聚合任务状态与 active 点位结果；交付按批次 `work_date` 全月及当前接受修订 `business_time` 窗口分口径聚合，设施按 `facility_id + 批次 facility_name_snapshot` 分组并限 500 组。
- `billing-api/biz` 新增只读 `AnalysisBillingApi`，以 `BillingBillMapper.totals` 原金额语义和 `service_month` 聚合确认原始/补充/调整、草稿与作废计数；不 JOIN bill lines，非空金额不一致显式失败。
- `AnalysisService` 使用单事务 `REPEATABLE_READ` 只读代理，领域 API 强制 `MANDATORY`；月份按 `Asia/Shanghai` 转 UTC 半开窗口，捕获一次 `now` 并计算 `min(月末, now)` 截止；未来月、非法/重复板块、非法项目均拒绝。
- 权限已按板块集中预检并由领域 API 独立校验；TASK 导出仅新增 `sanitation:analysis:export`，其余板块按批准组合校验来源查询/导出权限。

## CP-02 业务接口、页面及 Excel（PASS）

- `/sanitation/analysis/monthly` 与 `/sanitation/analysis/export` 提供四个授权板块；`AnalysisVO` 返回精确字符串并保留 null/0 区别；未选板块不返回。
- Vue3 单页复用 RuoYi 项目选择、权限、请求、ECharts 与下载，支持项目/年月/板块选择、四板块概览及图表、查询时点与口径提示、变更项目清空、过期响应忽略、受限板块不显示且不查询、业务页跳转及“既有页面不自动预选”提示。
- `AnalysisExcel` 复用 `ExcelUtils.write`，先完成全部聚合并校验后写入缓冲响应；固定列为项目/年月/查询时间/section/metric/dimension/value/unit/timeBasis。日趋势与设施分组各一行并保留精确 JSON 文本值，使 500 设施组 + 31 日 + 固定指标不超过 1000 行；超限完整拒绝。不可信设施/类别文本按公式注入规则处理，合法负金额保持文本符号。
- 菜单候选 `341200/341201/341202` 已按固定 seed 落地，不自动授权角色。前端类型检查与 Vite 生产构建通过（仅有既有大块提示）。

## CP-03 集中测试及真实联调（PASS）

- 隔离环境：全新 MySQL 8.4.13 容器，真实 Flyway baseline 0 → validate → migrate 9 条 → validate → 重复 migrate 0；RuoYi 48 张基础表未变化，42 张环卫表由 V0001～V0009 建立。Redis 复用已批准隔离实例的独立 DB 13，RabbitMQ 使用独立 vhost `eng002g21-isolated`；共享开发库与生产库未写入。
- 后端：Maven JDK21 使用 `release 17` 打包成功；最终 JUnit 用真实 JDK17 运行 **16 项，0 失败、0 错误、0 跳过**（`AnalysisRulesTest` 6、Integration 3、Security 3、Consistency 4）。真实 HTTP 覆盖 G16 称重对照、G19 账单对照、未知/零/部分已知、父子防重复、任务/点位、交付 cohort/修订/作废/拒绝、跨月、权限矩阵、撤权、导出无半文件及单请求快照。
- 首次执行真实联调出现 3 个真实问题并已复验：空月趋势测试误判（历史空月应返回完整空日桶）；一致性夹具缺少项目 13204 任务；隔离 Web 账号缺少 `FOR UPDATE`/逻辑删除所需的项目 UPDATE 与 `system_role_menu` UPDATE 权限。逐项修正夹具/测试/隔离权限后复跑通过，保留失败记录。
- 综合脚本通过：501 设施分组与混合请求完整 400 拒绝、501 类别导出超过 1000 行完整 400 拒绝且无 XLSX 字节；账单空金额在隔离库显式 500 且恢复 schema 后空月为 0.00；规则替换不重算确认账单；底层称重审核变化不改历史交付快照；空白任务月比例均为 null。
- 规模：10,000 条合成称重记录跨两个项目/月份（另含 2,000 任务/点位、1,000 批次/交付、1,000 账单），四板块查询中位耗时 0.65 秒；performance_schema 统计 12 次核心事实聚合查询、单个摘要最多 3 次，无逐行查询；代表 SQL EXPLAIN 使用项目/时间/主键索引，不将合成规模外推生产容量。
- Excel：真实下载 109 行（含表头），无公式节点，负调整 `-5.25` 与已确认应收 `165.50` 为文本单元格，设施 `=SUM(1,1)` 维度处理为 `4102|'=SUM(1,1)`。
- 浏览器：Windows Microsoft Edge 125.0.2535.67 真实登录、项目/月份选择、四板块、图表、跳转、项目切换清除、延迟响应忽略、受限板块隐藏/不查询、无分析权限不发请求均通过；仅同源 `/admin-api` 请求。
- 保护事实：20 张核心表（称重/审核、任务/点位、批次/交付/对账、合同/账单/行、轨迹等）在全部验证前后摘要一致；V0001～V0009 原字节不变。

## CP-FINAL 交付（REVIEW_PENDING）

固定受测提交 `a72898a007f821416f1eaabb575da956beb88631`，Tree `5bbfd1c7cfc3c522e4775f18bd662b4407dd8a12`。固定受测后仅更新 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份文档；本次 CP-FINAL 文档更新提交即最终交付提交，推送后由远端任务分支 head 及 Draft PR #53 head 固定，相对固定受测提交仍只有上述四份文档差异。

- 私有证据：[evidence/ENG-002G-21](https://github.com/weeleng/car_weight_evidence/tree/1911ca8aee2490f0a400e6584098fa988b5c75e7/evidence/ENG-002G-21)，证据 Commit `1911ca8aee2490f0a400e6584098fa988b5c75e7`，Tree `a14ff2f3bf1f1afcb1a44c10d615a563f2b4fa33`，六条限定路径齐全。
- 证据摘要：外层 `SHA256SUMS` 文件 SHA-256 `135c51c8008b00542d4773d735f064b64c2b2e5022c5e3d11d78f0627f538031`；`validation-evidence.zip` 为 672,479 字节、SHA-256 `a4ef06d85fd14bbb3898d667617f59d0908de84c7071cd74463119c5dcf97839`，共 44 个成员（43 个内容成员 + `members.json`），成员长度与摘要逐项校验通过；外层 `implementation-manifest.tsv` 28 条（26A/2M），`protected-files.tsv` 12,353 条。
- 验收与保留记录：AC-01～22 全部 PASS；STOP-01～08、STOP-10 未触发，STOP-09 出现真实失败后已复验关闭，详见证据内 `acceptance.md`。JUnit 16/16 通过（0 失败/0 错误/0 跳过）；20 张核心事实表前后摘要一致；V0001～V0009 原字节不变。迁移 classpath、空月趋势预期、夹具缺任务、隔离账号权限、校验脚本恢复及浏览器选择器失败均保留历史记录并真实复验。
- 开发计量：证据打包快照实测开发约 51.2 分钟；累计 Token 为 139,603,473（input 139,156,631、cached_input 138,619,648、output 446,842、reasoning_output 275,170；后续编排轮次未计入）；费用 `UNKNOWN`，未估算。实际配置 provider=`deepseek`、model=`deepseek-flash`、effort=`max`；模型文字差异已如实记录，未触发 STOP-08。
- [Draft PR #53](https://github.com/weeleng/car_weight/pull/53) 已创建并回读：base `master-jdk17`、head `engineering/eng-002g-21-analysis`、draft=true、merged=false、changed_files=28。证据归档时点 CI 未运行；后续结果以远端实际回读为准。
- 最终状态：`REVIEW_PENDING`。等待 ChatGPT 工程主控独立审核及负责人验收，不自动合并、关闭或部署生产；G12～G20 历史限制与 BLOCK-001～007 继续继承。
