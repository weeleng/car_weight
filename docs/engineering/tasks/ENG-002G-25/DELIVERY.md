# ENG-002G-25 最终交付说明

当前状态：`REVIEW_PENDING`，等待 ChatGPT 工程主控限定独立复审。

## 固定锚点

| 项目 | 固定值 |
| --- | --- |
| 业务仓库 | `https://github.com/weeleng/car_weight` |
| 目标分支 | `master-jdk17` |
| 任务分支 | `engineering/eng-002g-25-spatial-map` |
| 固定 Base / Tree | `1c48ac2b82edc9661dcec541a21ceaea6f94b59e` / `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0` |
| 生效授权 / Tree | `b446eb499292407e4848bff9377cc2661330bbf9` / `a894e922c759e09bf4e540f7f2b92541aa759a30` |
| 原固定设计 / Tree | `4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / `ac596a153dafba4497d4df5c7d8ac2d1dc873932` |
| 固定受测 / Tree | `a439e15fb4a43837a46205c8aa7d43140611d4ef` / `8c1002c3dee110aae214ef6b9311bd4daab0a3a1` |
| 归档时交付 D1 | 本提交；相对固定受测仅四份交付文档变化 |
| 私有证据 Commit / Tree | `09df812ac96f6091a3836642caf2ac5f26afe531` / `e10fb4dcf3027ef9c3850eab165fcfe3f8e0d19d`（Parent `b446eb499292407e4848bff9377cc2661330bbf9`） |
| 私有证据摘要 | `SHA256SUMS` 自身 `c9a6e65409820ee7751bdcb3f8bb21d7aefbfcecd0c81f65d1f8349e25a4568e`；ZIP `1,493,960` 字节、`159` 成员、SHA-256 `f987a0c94006a34df6344100e9a37578e40e1a023c7ce4ce124164fb2c174029` |
| Draft PR | [#57](https://github.com/weeleng/car_weight/pull/57)，目标 `master-jdk17`，归档时 D1 Head `6fca90b2569d79cc3f2a51011d317fe8fe2deff2`，`OPEN`、Draft、未合并 |
| 最终交付 D2 | 本提交；仅四份交付文档回填私有证据与 PR 锚点，业务 Tree 保持固定受测 `8c1002c3dee110aae214ef6b9311bd4daab0a3a1` |

## 实现范围

1. 新增两张不可变位置版本表及 V0013，`spatiallab` 隔离迁移目标上限 13，保留旧目标、历史迁移、UUID/TLS/UTC、结构核验及拒绝对历史记录的自动修复。
2. 责任主体直接收运位置与服务点独立位置登记、编辑、撤销、追加版本、历史查询、严格 JSON、大整数 ID 字符串、请求幂等、版本 CAS、项目锁后重授权、父主档/子服务点校验及事务回滚。
3. 附件 B 的七个 API：六个 `/sanitation/spatial/location` 接口与一个 `/sanitation/spatial/vehicles`；新增 `sanitation:spatial:query`、`sanitation:spatial:manage` 菜单权限，保留项目成员/管理员/来源域权限及租户隔离。
4. G20 KITCHEN 当前车辆查询仅追加在领域 API/专用 Mapper/服务入口，原 G20 最新、历史、称重位置及历史类别语义不变。
5. 官方 Vue3 专题页：空间档案、人工坐标/MAP_PICK、历史、撤销、当前 KITCHEN 车辆、G24 线路、G17 任务、G16 统计、G21 全类别月报、G18 设施及 G22 异常；WGS84/CGCS2000 独立视图，GCJ02/BD09 仅列表，未知 CRS 不上图。
6. 前端仅新增 `ol@10.6.1` 及 17 个必要传递包；默认关闭底图，隔离验证仅使用回环合成 WMTS；不新增 GIS 服务、数据库、缓存、定时任务、真实商业地图调用、地理编码、路径优化或导航。

## AC-01～25 结果

| AC | 结果 | 实际证据摘要 |
| --- | --- | --- |
| AC-01 | PASS | 实际读取生效授权及文件 SHA-256、设计六内容文件和 SHA256SUMS；Base/Tree、40 条白名单（29A/11M）、12,471 条保护路径、模型可观测字段与 `ol@10.6.1` 闭包核查。 |
| AC-02 | PASS | MySQL 8.4.13 全新隔离库显式 baseline 0→V0013：55 张环卫表、14 条历史；validate/重复 migrate 0；V0001～V0012 原字节保持。 |
| AC-03 | PASS | V0012 非空库 53→55 表、0～12 历史保持、旧 53 表结构/行数/内容摘要不变；旧 `routelab` 拒绝 V0013（exit 2）。 |
| AC-04 | PASS | 59 项真实负向约束分别命中目标 MySQL 约束/唯一/FK/CHECK 名称，失败零残留；两表正向登记、撤销、合法 MAP_PICK 成功。 |
| AC-05 | PASS | 真实 HTTP 完成主体初登、编辑、撤销、重新登记四版本；历史倒序、最大版本、快照、主档改名不改历史及版本不可变验证。 |
| AC-06 | PASS | 服务点版本、父子独立、父/对象停用隐藏 effective、混用父子拒绝、撤销无登记/重复撤销拒绝；停用历史可读。 |
| AC-07 | PASS | 严格 JSON、未知/缺失可空字段、重复键、类型、指数、超精度、双零、控制字符、未知 CRS/源组合、版本溢出及 `9007199254740993`/`...997` 精确字符串往返均验证，拒绝零写。 |
| AC-08 | PASS | 初始/编辑/撤销重放原结果、旧请求不复活、actor/action/object/content 冲突拒绝；同 UUID 不同表独立命名空间，真实数据库零异常增量。 |
| AC-09 | PASS | 同对象同 UUID 并发仅一行、不同 UUID 同 expectedVersion 仅一成功、不同对象无死锁；项目锁等待时撤成员/菜单/停用对象均 403 零写，恢复后原请求成功；直接 Spring 服务入口同样通过。 |
| AC-10 | PASS | 两表 `AFTER INSERT SIGNAL` 真实故障注入后版本与业务零残留，移除后原请求成功；运行账号仅 SELECT/INSERT，UPDATE/DELETE 被 MySQL 拒绝。 |
| AC-11 | PASS | Q/M/域 R/U/项目管理员/同租户异项目/跨租户/普通成员/无登录矩阵；resolve 混合权限整批失败不泄部分结果；只读浏览器无管理按钮、无空间账号零空间请求。 |
| AC-12 | PASS | 实际 general_log 捕获 8 条 Mapper SQL并 EXPLAIN；租户/项目、最新版本 MAX(version)、COUNT/page 同口径、100 对象解析与 101 拒绝、100 页大小/高页号硬界均核验；无跨项目应用层全量加载。 |
| AC-13 | PASS | 真实 `/spatial/vehicles` KITCHEN 当前车辆；OTHER、停用、其他项目、跨租户排除；车辆类别变化和项目调拨后查询正确；原 G20 最新仍覆盖原类别范围。 |
| AC-14 | PASS | `TrackQueryService.latestKitchen` 直接 Spring 与 HTTP 独立检查 Q+T；原 G20 history 24h/limit/original 字段保持；无跨模块 Mapper/DO 引用。 |
| AC-15 | PASS | G24 真实 KITCHEN 线路详情/节点顺序及最多 100 节点 resolve；缺失、撤销、停用、跨 CRS 节点断线；G17 任务列表/详情及显式精确键解析通过。 |
| AC-16 | PASS | G16 真实 KITCHEN 统计返回 `10.000`，主体/服务点按原权限和原口径；G21 monthly 仅请求 WEIGHING/TASK/DELIVERY，上下文明确全垃圾类别，不请求 BILLING。 |
| AC-17 | PASS | G18 设施真实项目列表仅列表展示并标坐标体系未确认；G22 按五个来源逐项原权限查询，人工事件详情明确无位置、不推定坐标，无异常事实修改。 |
| AC-18 | PASS | 真实 Vue3 登录管理员/只读/无空间权限；人工登记、编辑、撤销、历史；MAP_PICK 服务端默认关闭拒绝、隔离启用后仅合成 WMTS 有效像素预览确认保存。 |
| AC-19 | PASS | 合成 EPSG:4490 capabilities/tile 轴顺序、原点、矩阵分辨率、同源目的地实测；坏 capabilities 返回后禁 MAP_PICK、无 tile 请求，回退示意/列表。 |
| AC-20 | PASS | WGS84/CGCS2000 独立，GCJ02/BD09 仅列表，未知/无位置不上图；线路断线、轨迹按时间断点断开、项目切换清空选中/详情/旧结果；WMTS 仅回环，外部既有基线请求不含业务数据。 |
| AC-21 | PASS | Prettier、`npm run ts:check`、默认与合成 Vite build 成功；锁文件仅新增 ol 10.6.1 及 17 个闭包包；Maven JDK17 定向测试/package 成功；无凭据、真实轨迹或地图 key。 |
| AC-22 | PASS（隔离）/LIM-01～02 NOT_RUN | 默认地图关闭，真实商业底图与真实客户/设备服务未访问、未授权，真实跨 CRS 校核/叠合未执行并记 `NOT_RUN/NOT_AUTHORIZED`；合成 WMTS 隔离功能通过。 |
| AC-23 | PASS | HTTP/并发/SQL/集成验证在 G25 写前后比较 53 张旧环卫表结构与内容 SHA-256 全部一致；只新增两张位置版本表；主档/权限/车辆类别/调拨夹具变化单独记录。 |
| AC-24 | PASS | 附件 E 菜单仅 3 行、父 341000 存在且零自动角色授权；真实浏览器、分页/对象上限、SQL/EXPLAIN；本轮临时预览/后端/Redis/RabbitMQ/两个 MySQL 8.4 容器全部停止，隔离卷与证据保留。 |
| AC-25 | PASS | 固定受测、D1/D2 四文档限制、40 白名单、12,471 保护路径、V0001～V0012、私有证据六路径、ZIP/SHA 与 Draft PR 在 D2/远端回读固定。 |

## STOP-01～13

未触发任何未解决 STOP 条件。所有发现均为隔离验证脚本/夹具问题或白名单内实现问题，已保留首次失败并按原契约复验；没有降低权限、计量、数据完整性、事务、地图或归档标准。

## 首次失败、实现修复与复验

1. CP-01：首次 MySQL 元数据拒绝 `NOT(longitude=0 AND latitude=0)` 规范化差异；仅在 Runner 对新 G25 CHECK 作精确等价识别，V0013 不改，复验通过。
2. CP-02：`latest` 误对只追加表使用 `FOR UPDATE`，在仅有 SELECT/INSERT 的运行账号返回 500；移除版本表锁定读、保留项目锁/CAS 后通过。
3. CP-02：项目锁后撤成员仍成功，根因是事务内 MyBatis 一级缓存复用锁前 `SELECT UTC_TIMESTAMP(3)`；取得项目锁后清理本地查询缓存再执行真实授权，复验 403 零写。
4. CP-04：前端查询曾把生产者 `servicePointId=null` 序列化为空串，修正为省略；项目切换保留旧名称搜索、G17 默认窗口实际 31 天、`checkPermi` 任一权限误用于全部权限门控等真实前端问题均已修复并重新构建浏览器复验。
5. 其余运行/脚本失败（MySQL bit 输出、WMTS 夹具参数大小写、Playwright 时序/严格匹配、隔离角色漏父菜单、重复合成 fixture 名称）均保留日志，属于夹具或断言问题；未作为业务 PASS 依据。

完整首次失败、退出码、断言与复验记录在私有证据 `acceptance.md` 和 ZIP `logs/`。

## 构建与验证

- 数据库：MySQL `8.4.13`，Flyway `11.20.3`，独立 `sanitation_lab` / `eng002g25-isolated`，TLS、UTC、固定 UUID/历史表。
- 后端：JDK `17.0.21.1`，Maven `3.8.7`；定向 JUnit 13/13、Spring 领域 17/17、HTTP 69/69、并发/锁/故障 11/11、SQL 8 条、集成 14/14 全部通过。
- 前端：Node `v24.24.0`，npm `11.21.3`；Prettier、TypeScript、默认构建和合成 WMTS 构建通过。
- 浏览器：Microsoft Edge（Playwright channel）真实登录/真实后端/真实隔离数据库；最终 29/29 检查、0 page error，14 条 WMTS 请求全部回环。
- 临时运行清理：Vue/WMTS 预览、Spring 后端、Redis、RabbitMQ 及 `eng25-fresh-1610b3b9`、`eng25-upgrade-5549da25` 两个 MySQL 8.4 容器均已停止；隔离卷、日志和失败现场保留。
- 实际模型：`provider=deepseek`、`model=deepseek-flash`、`reasoning effort=max`；精确上游 `DeepSeek-V4.1-Flash-1214` 后缀不可本机独立观测，限制保留。
- 证据快照：`2026-12-27T13:04:46.283290Z`；从 G25 首次指令观察 `2026-12-27T11:04:16.579000Z` 起墙钟 `7,229.704` 秒（`120.495` 分钟）；可观测 Token 增量 input `387,002,798`、cached_input `385,499,520`、cache_write_input `0`、output `618,879`、reasoning_output `292,225`、total `387,621,677`；费用 `UNKNOWN`，未估算。

## 限制与边界

- 不宣称生产容量、查询 SLA、真实地图可用性、测绘资质或真实跨 CRS 精度；LIM-01～04 保留。
- 费用为 `UNKNOWN`；墙钟耗时与可观测 Token 增量以私有证据快照为准，墙钟不等于模型有效推理时间。
- 继承 G12～G24 已关闭成果、全部历史失败与限制、未批准技术决定及 BLOCK-001～007。
- 不包含生产迁移、生产部署、真实供应商启用、真实客户/设备数据、G23 扩展或任何合并/关闭动作。

最终状态：`REVIEW_PENDING`。

## 私有证据固定入口

私有仓库 `weeleng/car_weight_evidence`：`evidence/ENG-002G-25/`，Commit `09df812ac96f6091a3836642caf2ac5f26afe531`，Tree `e10fb4dcf3027ef9c3850eab165fcfe3f8e0d19d`，Parent `b446eb499292407e4848bff9377cc2661330bbf9`。仅新增 `acceptance.md`、`environment.json`、`implementation-manifest.tsv`、`protected-files.tsv`、`validation-evidence.zip`、`SHA256SUMS` 六条路径；`SHA256SUMS` 覆盖其余五文件，ZIP `members.json` 逐项固定 158 个内容成员的路径、字节数和 SHA-256。
