# ENG-002G-25 最终交付说明

当前状态：`REVIEW_PENDING`，等待 ChatGPT 工程主控对 G25-FIND-01 及 RV-03 限定续行进行独立复审。

## 固定锚点

| 项目 | 固定值 |
| --- | --- |
| 业务仓库 | `https://github.com/weeleng/car_weight` |
| 目标分支 | `master-jdk17` |
| 任务分支 | `engineering/eng-002g-25-spatial-map` |
| 固定 Base / Tree | `1c48ac2b82edc9661dcec541a21ceaea6f94b59e` / `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0` |
| 原实施生效授权 / Tree | `b446eb499292407e4848bff9377cc2661330bbf9` / `a894e922c759e09bf4e540f7f2b92541aa759a30` |
| G25-FIND-01 生效授权 / Tree | `7834d0d1f7dfb2b6ea240b0ee671bbad4bcb5215` / `14bc5aab0460a7135b29762f946c478212f69ef1` |
| STOP-02 路径扩展授权 / Tree | `10ad6b1b2301f07ce9a0ad75b51f6626a3e60611` / `6e808bf0fd2c68791881f49dd89ce899d990a160` |
| 固定设计 / Tree | `4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / `ac596a153dafba4497d4df5c7d8ac2d1dc873932` |
| 原固定受测 / Tree（保留） | `a439e15fb4a43837a46205c8aa7d43140611d4ef` / `8c1002c3dee110aae214ef6b9311bd4daab0a3a1` |
| 原最终交付 D2 / Tree（保留） | `3e284649bc1bd36c072a6a1e3338f00024e4d8f0` / `f07349150f1f81c74c88b6074b4749ecfb8a7d46` |
| G25-FIND-01 起点 | `720d572418c6727088be354d69f54fd035d8c367` / Tree `549454317fa6900ab8963512197c9b10ad8262cf` |
| 当前固定受测 / Tree | `cc3da91894e497cf132b23a0c76b10da7aad42be` / `e5dcd339afd211e9db5f56f9d49ca9093c37fb1a` |
| 续行交付 D1 | `d1e2ee484e25c962aaa7874e8a1bcb8ee39f002a` / Tree `40cd8c6889ca30082f09e98dd752435e5d67f2af`；仅四份交付文档变化 |
| 续行最终交付 D2 | 本提交；仅四份交付文档回填续行私有证据与 Draft PR 锚点，业务 Tree 保持固定受测 `e5dcd339afd211e9db5f56f9d49ca9093c37fb1a` |
| 原实施私有证据 | `09df812ac96f6091a3836642caf2ac5f26afe531` / Tree `e10fb4dcf3027ef9c3850eab165fcfe3f8e0d19d` |
| 原 FIND-01 私有证据 | `c0570e978c4fa4e676aef682297aedc1b251ccfc` / Tree `c5b18dc4de90ba75cb1388e708312440d38e1036` |
| 续行私有证据 | `c36872679c2561fa4b2870b6a813beaf54b6a0c8` / Tree `90821879377fd3a09cfd6b688ed6d589b5638b39`（Parent `10ad6b1b2301f07ce9a0ad75b51f6626a3e60611`）；仅新增 `evidence/ENG-002G-25/review-find-01/rv03-continuation/` 四路径 |
| 续行证据摘要 | `SHA256SUMS` 自身 `4db810632dc6905732db1845caa7f6c73c2bc92184c212c6dff17285c6c08b94`；ZIP `1,082,165` 字节、`68` 成员（`67` 内容成员 + `members.json`）、SHA-256 `c080dabb9f707e605ddd044208ffdae781892ac78b768a3acde2aa975f19e385` |
| Draft PR | [#57](https://github.com/weeleng/car_weight/pull/57)，目标 `master-jdk17`，归档时 D1 Head `d1e2ee484e25c962aaa7874e8a1bcb8ee39f002a`，`OPEN`、Draft、未合并、变更路径 42 条；D2 仅回填四份交付文档 |

## 实现范围

1. 新增两张不可变位置版本表及 V0013，`spatiallab` 隔离迁移目标上限 13，保留旧目标、历史迁移、UUID/TLS/UTC、结构核验及拒绝对历史记录的自动修复。
2. 责任主体直接收运位置与服务点独立位置登记、编辑、撤销、追加版本、历史查询、严格 JSON、大整数 ID 字符串、请求幂等、版本 CAS、项目锁后重授权、父主档/子服务点校验及事务回滚。
3. 附件 B 的七个 API：六个 `/sanitation/spatial/location` 接口与一个 `/sanitation/spatial/vehicles`；新增 `sanitation:spatial:query`、`sanitation:spatial:manage` 菜单权限，保留项目成员/管理员/来源域权限及租户隔离。
4. G20 KITCHEN 当前车辆查询仅追加在领域 API/专用 Mapper/服务入口，原 G20 最新、历史、称重位置及历史类别语义不变。
5. 官方 Vue3 专题页：空间档案、人工坐标/MAP_PICK、历史、撤销、当前 KITCHEN 车辆、G24 线路、G17 任务、G16 统计、G21 全类别月报、G18 设施及 G22 异常；WGS84/CGCS2000 独立视图，GCJ02/BD09 仅列表，未知 CRS 不上图。
6. 前端仅新增 `ol@10.6.1` 及 17 个必要传递包；默认关闭底图，隔离验证仅使用回环合成 WMTS；不新增 GIS 服务、数据库、缓存、定时任务、真实商业地图调用、地理编码、路径优化或导航。
7. G25-FIND-01 仅修改三条原 G25 源码路径以修复有效瓦片门控、版权配置与退出/乱序清理；STOP-02 路径扩展后仅修改 `src/plugins/tongji/index.ts` 与 `src/plugins/svgIcon/index.ts`，默认关闭百度统计、禁用 Iconify 远程 fetch，并本地注册实际使用图标。

## AC-01～25 结果

| AC | 结果 | 实际证据摘要 |
| --- | --- | --- |
| AC-01 | PASS | 固定设计/授权摘要、Base/Tree、累计 42 条业务白名单（29A/13M）、12,469 条保护路径、模型可观测字段与 `ol@10.6.1` 闭包核查。 |
| AC-02 | PASS | MySQL 8.4.13 全新隔离库显式 baseline 0→V0013：55 张环卫表、14 条历史；validate/重复 migrate 0；V0001～V0012 原字节保持。 |
| AC-03 | PASS | 原 V0012 非空升级 53→55 表、旧 53 表结构/行数/内容摘要不变；FIND-01 追加非空合成原件 96/211/147 字节、独立与存储 SHA-256、历史 0～12 不变及 V0013 仅应用一次。 |
| AC-04 | PASS | 59 项真实负向约束分别命中目标 MySQL 约束/唯一/FK/CHECK 名称，失败零残留；两表正向登记、撤销、合法 MAP_PICK 成功。 |
| AC-05 | PASS | 真实 HTTP 完成主体初登、编辑、撤销、重新登记四版本；历史倒序、最大版本、快照、主档改名不改历史及版本不可变验证。 |
| AC-06 | PASS | 服务点版本、父子独立、父/对象停用隐藏 effective、混用父子拒绝、撤销无登记/重复撤销拒绝；停用历史可读。 |
| AC-07 | PASS | 严格 JSON、未知/缺失可空字段、重复键、类型、指数、超精度、双零、控制字符、未知 CRS/源组合、版本溢出及大整数 ID 字符串往返均验证，拒绝零写。 |
| AC-08 | PASS | 初始/编辑/撤销重放原结果、旧请求不复活、冲突拒绝；FIND-01 追加主体/服务点保存与撤销在撤权或停用对象后同 UUID 重放均 403、历史/请求快照零变化，恢复后返回原版本。 |
| AC-09 | PASS | 同对象/异版本并发、项目锁等待撤成员/菜单/对象、恢复重试及事务回滚；FIND-01 追加真实项目锁等待中保留成员资格但撤销管理员、锁后直接 Spring 服务拒绝及合法恢复对照。 |
| AC-10 | PASS | 两表 `AFTER INSERT SIGNAL` 真实故障注入后版本与业务零残留，移除后原请求成功；运行账号仅 SELECT/INSERT，UPDATE/DELETE 被 MySQL 拒绝。 |
| AC-11 | PASS | Q/M/域 R/U/项目管理员/同租户异项目/跨租户/普通成员/无登录矩阵；resolve 混合权限整批失败不泄部分结果；只读浏览器无管理按钮、无空间账号零空间请求。 |
| AC-12 | PASS | 实际 general_log 捕获 8 条 Mapper SQL 并 EXPLAIN；租户/项目、最新版本 MAX(version)、COUNT/page 同口径、100 对象解析与 101 拒绝、页大小/高页号硬界均核验；无跨项目应用层全量加载。 |
| AC-13 | PASS | 真实 `/spatial/vehicles` KITCHEN 当前车辆；OTHER、停用、其他项目、跨租户排除；车辆类别变化和项目调拨后查询正确；原 G20 最新仍覆盖原类别范围。 |
| AC-14 | PASS | `TrackQueryService.latestKitchen` 直接 Spring 与 HTTP 独立检查 Q+T；原 G20 history 24h/limit/original 字段保持；无跨模块 Mapper/DO 引用。 |
| AC-15 | PASS | G24 真实 KITCHEN 线路详情/节点顺序及最多 100 节点 resolve；缺失、撤销、停用、跨 CRS 节点断线；G17 任务列表/详情及显式精确键解析通过。 |
| AC-16 | PASS | G16 真实 KITCHEN 统计返回 `10.000`，按原权限和原口径；G21 monthly 仅请求 WEIGHING/TASK/DELIVERY，上下文明确全垃圾类别，不请求 BILLING。 |
| AC-17 | PASS | G18 设施真实项目列表仅列表展示并标坐标体系未确认；G22 按五个来源逐项原权限查询，人工事件详情明确无位置、不推定坐标，无异常事实修改。 |
| AC-18 | PASS | 真实 Vue3 登录及权限矩阵、人工登记/编辑/撤销/历史；FIND-01 有效瓦片加载门控、空白/失败/超时/失效/迟到响应、配置缺失及合法 MAP_PICK 预览保存均实机通过。 |
| AC-19 | PASS | 合成 EPSG:4490 capabilities/tile 轴顺序、原点、两级控制点、tile row/col/z、7 位小数误差 0°、版权标注持续可见及坏 CRS/矩阵/ capabilities/瓦片负向回退通过。 |
| AC-20 | PASS（FIND-01 续行后） | 原实施记录被 FIND-01 复核发现并保留为真实 FAIL：默认构建 53 次外域尝试（2 次外部 JS、51 次 Iconify 抓取），触发 STOP-02。经 `10ad6b1...` 精确路径授权整改后，默认与合成两种构建真实 Edge 各 30/30 PASS，外域尝试/JS/业务数据/上下文请求/页面内调用均为 0；本地 10 个图标集合正常，未知图标无远程回退，WMTS 仅回环，默认不自动启用地图。 |
| AC-21 | PASS | 原实施 Maven/JUnit 与前端验证继承；本轮续行 Prettier、`npm run ts:check`、默认与合成 Vite build 通过；构建体积 +27,310 字节，CSS/HTML 不变；无凭据、无真实轨迹或真实地图 key。 |
| AC-22 | PASS（隔离）/LIM-01～04 NOT_RUN | 默认地图关闭，真实商业底图、真实外部统计、真实客户/设备数据与真实跨 CRS 校核未访问/未授权，保持 `NOT_RUN/NOT_AUTHORIZED`。 |
| AC-23 | PASS | HTTP/并发/SQL/集成及 FIND-01 非空原件验证覆盖 53 张旧环卫表、原件字节和内容摘要不变；G25 仅新增两张位置版本表，主档/权限/车辆类别/调拨夹具变化单独记录。 |
| AC-24 | PASS | 菜单种子/角色授权、真实浏览器、分页/对象上限、SQL/EXPLAIN 授权继承；FIND-01 退出及迟到异步响应清屏、受限账号隔离、本轮续行登录/首页/G25/项目切换/退出与外域边界实机通过；临时服务停止、卷与证据保留。 |
| AC-25 | PASS | 当前固定受测 `cc3da918...`、续行 D1/D2 四文档限制、累计 42 白名单（29A/13M）、12,469 保护路径、V0001～V0013、私有续行证据 `c368726...`、ZIP/SHA 与 Draft PR 在 D2/远端回读固定。 |

## STOP-01～13

原实施未触发未解决 STOP；G25-FIND-01 在 RV-03 中发现真实默认外域边界缺陷，按 **STOP-02** 暂停受影响整改，保留原 53 次 FAIL 记录并请求精确路径扩展。负责人经 `10ad6b1b2301f07ce9a0ad75b51f6626a3e60611` 批准仅修改两条公共前端路径后，RV-03 实际复验通过；当前无未解除 STOP 条件。其余 STOP-01、03～13 未触发。

## 首次失败、实现修复与复验

1. CP-01：首次 MySQL 元数据拒绝 `NOT(longitude=0 AND latitude=0)` 规范化差异；仅在 Runner 对新 G25 CHECK 作精确等价识别，V0013 不改，复验通过。
2. CP-02：`latest` 误对只追加表使用 `FOR UPDATE`，在仅有 SELECT/INSERT 的运行账号返回 500；移除版本表锁定读、保留项目锁/CAS 后通过。
3. CP-02：项目锁后撤成员仍成功，根因是事务内 MyBatis 一级缓存复用锁前 `SELECT UTC_TIMESTAMP(3)`；取得项目锁后清理本地查询缓存再执行真实授权，复验 403 零写。
4. CP-04：前端查询曾把生产者 `servicePointId=null` 序列化为空串，修正为省略；项目切换保留旧名称搜索、G17 默认窗口实际 31 天、`checkPermi` 任一权限误用于全部权限门控等真实问题均已修复并重新构建浏览器复验。
5. G25-FIND-01：补齐有效瓦片/空白/失败/超时/配置失效门控、版权配置判定、迟到异步与退出清理；补齐直接 Spring 撤权/停用重放、真实项目锁等待管理员降权、非空原始字节升级和退出延迟响应清理；所有首次失败与复验在 `c0570e9...` 证据包保留。
6. RV-03 STOP-02：原实施外域请求 53 次被保留为真实 FAIL，不能以拦截或旧记录通过。经批准修改两个继承公共前端后，默认与合成构建均验证外域 0；首次浏览器脚本因折叠子菜单不可见而失败，展开后尝试复验通过，首败日志保留。
7. 其余运行/脚本失败（MySQL bit 输出、WMTS 夹具参数大小写、Playwright 时序/严格匹配、隔离角色漏父菜单、重复合成 fixture 名称、V0012 双十六进制输出等）均保留日志，属于夹具或断言问题，未作为业务 PASS 依据。

原始失败、退出码、断言与复验记录保留在原实施证据、`c0570e9...` FIND-01 证据及本轮续行证据 ZIP `logs/` 中。

## 构建与验证

- 数据库：MySQL `8.4.13`，Flyway `11.20.3`，独立 `sanitation_lab` / `eng002g25-isolated`，TLS、UTC、固定 UUID/历史表；本轮续行未重跑迁移或全量约束矩阵。
- 后端：原实施 JDK `17.0.21.1`、Maven `3.8.7` 的定向 JUnit 13/13、Spring 领域 17/17、HTTP 69/69、并发/锁/故障 11/11、SQL 8 条、集成 14/14 继续继承；G25-FIND-01 与续行未改后端源码，复用原固定受测 `yudao-server.jar`（SHA-256 `f6e8371ef0c80a5f180f0c965a687cd04dd355cf9144dc6ad098d4ebd6e46f6c`），未重跑全量 Maven/JUnit。
- 前端：Node `v24.24.0`、npm `11.21.3`；续行 Prettier 检查、`npm run ts:check`、默认地图关闭构建与回环合成 WMTS 构建均 exit 0。构建体积：默认 `9,509,649 → 9,536,959` 字节、合成 `9,510,050 → 9,537,360` 字节，均 `+27,310` 字节（约 `+0.287%`），CSS/HTML 不变。
- 浏览器：Microsoft Edge `125.0.2535.67`；原实施 29/29、FIND-01 RV-01/02 76/76 与 RV-05 15/15 继承；续行默认与合成构建各 30/30 PASS，外域请求尝试/外部 JS/外域上下文请求/页面内 fetch/XHR 外域调用均为 0；本地 10 个图标集合均渲染，41/41 本地图标解析、未知图标本地终止不重试，项目切换与退出正常。
- 清理：本轮续行 fresh MySQL `eng25-fresh-1610b3b9`、Redis `eng25-redis-88be1db5`、RabbitMQ `eng25-rabbit-30416cdf`、后端 PID `708107`、预览/WMTS PID `708242` 均已停止，端口关闭；隔离卷、日志、失败现场与历史证据保留。
- 模型：实际可观测 `provider=deepseek`、`model=deepseek-flash`、`reasoning effort=max`；精确上游 `DeepSeek-V4.1-Flash-1214` 后缀不可独立观测，限制保留。
- 原实施证据快照（历史）：`2026-12-27T13:04:46.283290Z`，墙钟 `7,229.704` 秒，Token input `387,002,798` / cached `385,499,520` / cache_write `0` / output `618,879` / reasoning `292,225` / total `387,621,677`，费用 `UNKNOWN`。
- 续行证据快照：`2026-12-27T14:28:31.269Z` 至 `2026-12-27T14:46:59.673349Z`，墙钟 `1,108.404` 秒（`18.473` 分钟）；`125` 条 usage：input `96,591,170` / cached_input `96,478,592` / cache_write_input `0` / output `147,052` / reasoning_output `76,823` / total `96,738,222`；费用 `UNKNOWN`，未估算。

## 限制与边界

- 不宣称生产容量、查询 SLA、真实地图可用性、测绘资质或真实跨 CRS 精度；LIM-01～04 保留。
- 费用为 `UNKNOWN`；墙钟耗时与可观测 Token 增量以私有证据快照为准，墙钟不等于模型有效推理时间。
- 继承 G12～G24 已关闭成果、全部历史失败与限制、未批准技术决定及 BLOCK-001～007。
- 不包含生产迁移、生产部署、真实供应商/真实统计服务启用、真实客户/设备数据、G23 扩展或任何合并/关闭动作。

最终状态：`REVIEW_PENDING`。

## 私有证据固定入口

- 原实施证据：`weeleng/car_weight_evidence`，`evidence/ENG-002G-25/`，Commit `09df812ac96f6091a3836642caf2ac5f26afe531`，Tree `e10fb4dcf3027ef9c3850eab165fcfe3f8e0d19d`，Parent `b446eb499292407e4848bff9377cc2661330bbf9`。
- G25-FIND-01 证据：`evidence/ENG-002G-25/review-find-01/`，Commit `c0570e978c4fa4e676aef682297aedc1b251ccfc`，Tree `c5b18dc4de90ba75cb1388e708312440d38e1036`，Parent `7834d0d1f7dfb2b6ea240b0ee671bbad4bcb5215`；原 53 次外域 FAIL 与 RV-01/02/04/05 证据保留。
- 续行证据：`evidence/ENG-002G-25/review-find-01/rv03-continuation/`，Commit `c36872679c2561fa4b2870b6a813beaf54b6a0c8`，Tree `90821879377fd3a09cfd6b688ed6d589b5638b39`，Parent `10ad6b1b2301f07ce9a0ad75b51f6626a3e60611`；仅新增 `acceptance.md`、`environment.json`、`validation-evidence.zip`、`SHA256SUMS` 四路径；`SHA256SUMS` 自身 `4db810632dc6905732db1845caa7f6c73c2bc92184c212c6dff17285c6c08b94`；ZIP `1,082,165` 字节、`68` 成员、SHA-256 `c080dabb9f707e605ddd044208ffdae781892ac78b768a3acde2aa975f19e385`；`members.json` SHA-256 `6fd46c9ce7b455345dfe7a7384324d988a95661dd85dc6e49b028fb551c226f2`。原实施/FIND-01 证据与两份生效授权均未覆盖。
