# ENG-002G-25 检查点

## CP-00 固定基线、授权及直接依赖（PASS）

核查日期：2026-12-27（Asia/Shanghai）。

| 项目 | 实际结果 |
| --- | --- |
| 当前实际模型 | 当前会话 `session_meta.model_provider=deepseek`，最新 `turn_context.model=deepseek-flash`、`effort=max`；上游精确 `V4.1-Flash-1214` 后缀不可本机独立观测，未触发 STOP-01。 |
| 业务基线 | 远端 `master-jdk17` = `1c48ac2b82edc9661dcec541a21ceaea6f94b59e`，Tree `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0`；工作区在此前干净。 |
| 任务分支 | 由固定 Base 创建 `engineering/eng-002g-25-spatial-map`；远端分支和旧 PR 均不存在。 |
| 原实施生效授权 | `car_weight_evidence@b446eb499292407e4848bff9377cc2661330bbf9` / Tree `a894e922c759e09bf4e540f7f2b92541aa759a30`；授权文件 SHA-256 `8b70dd0558f0431204d8a1899c3722403439a9974f7cecd09c2eaacf0575b9fb`。 |
| 固定设计 | `car_weight_evidence@4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / Tree `ac596a153dafba4497d4df5c7d8ac2d1dc873932`；六内容文件摘要全部匹配 `SHA256SUMS`，其自身 SHA-256 为 `08d7ea335e98371e845eff69ec6bf1291cead91bd4e7371388f82b243daba411`。 |
| 原实施白名单 | 附件 C 业务 40 条（29A / 11M）、私有证据 6A；29 条 A 在 Base 均不存在，11 条 M 的 path/mode/Base Blob 全部匹配。 |
| 迁移/菜单 | 附件 A V0013 SHA-256 `5f204003e914122b506a2d64bd66badd2f7c54f0b12848f4caec3efc8d191432`；附件 E 菜单 `a63136e03ef97ca7c105eb160743012ccf6ce0acff335875041795684c96b19b`。 |
| 工具链 | OpenJDK `17.0.21.1`、Maven `3.8.7`、Node `v24.24.0`、pnpm `10.33.2`；本地有 `mysql:8.4`、`redis:7.4-alpine`、RabbitMQ 镜像。 |
| 前端依赖 | npm registry 实查 `ol@10.6.1`，许可证 BSD-2-Clause，integrity `sha512-xp174YOwPeLj7c7/8TCIEHQ4d41tgTDDhdv6SqNdySsql5/MaFJEJkjlsYcvOPt7xA6vrum/QG4UdJ0iCGT1cg==`；直接依赖 `pbf@4.0.1`、`rbush`、`earcut`、`geotiff`、`@types/rbush`。尚未写入锁文件。 |
| 隔离边界 | 共享开发库与生产库未写入；SPATIAL 验证将使用独立 MySQL 8.4、`spatiallab`/`ENG002G25_*`/`eng002g25-isolated` 与受控合成数据。 |

CP-00 未触发 STOP-01～13，直接进入 CP-01。

## CP-01 V0013、Runner 与隔离迁移（PASS）

- V0013 `db/migration/sanitation/V0013__sanitation_spatial_location.sql` 已按固定设计提交原字节写入，SHA-256 `5f204003e914122b506a2d64bd66badd2f7c54f0b12848f4caec3efc8d191432`；菜单种子按附件 E 原字节写入，SHA-256 `a63136e03ef97ca7c105eb160743012ccf6ce0acff335875041795684c96b19b`。
- `Target` 新增 `spatiallab`，使用 `ENG002G25_*` 与 `eng002g25-isolated`，版本上限 13；`Runner` 新增 V0013 序列、结构核验、历史版本 13 支持及两表 `source_provider`、`request_id`、`request_sha256` ASCII 二进制校验，旧目标上限与守卫保持。
- 全新 MySQL 8.4.13 隔离库：显式 baseline 0、validate、migrate、validate、重复 migrate；最终 55 张环卫表、14 条历史（baseline 与 V0001～V0013），重复 migrate `applied=0`。
- V0012 非空升级隔离库：升级前 53 张环卫表、13 条历史、19 张非空合成事实表；升级后仅新增两表，原 53 表逐表行数、内容摘要与结构摘要全部一致，历史 0～12 保持不变，新增 V0013 历史；切换 `routelab` 回读时明确拒绝 V0013（退出码 2）。
- 两表完成 59 项真实负向 INSERT：FK、版本/请求唯一、identity、text、position、MAP_PICK 限制及撤销限制均命中目标约束名与 MySQL 错误码，失败后零残留；两表均完成正向登记、撤销及合法 MAP_PICK 插入。运行用户 `lab_web_run` 仅具备新表 SELECT/INSERT，实际 UPDATE/DELETE 被数据库拒绝且行数不变。
- 隔离菜单：在独立验证库按既有批准顺序注入 G14～G24 历史菜单以建立固定父 `341000`，再执行附件 E；三行精确匹配、父 `341000` 存在、无自动角色授权。
- 首次失败与复验：首次 `spatiallab` migrate 在 catalog-after-migrate 被拒绝，原因是 MySQL 将 `NOT (longitude=0 AND latitude=0)` 规范化为等价 `longitude<>0 OR latitude<>0`；仅在两个 G25 position CHECK 增加精确等价规范化后，同一隔离库 validate 与幂等 migrate 通过。约束/菜单临时脚本的 Python 参数、bit 输出与语法问题均保留失败日志并依次复验，未修改业务验收口径或 V0013。
- CP-01 未触发 STOP-02、STOP-03 或 STOP-11，直接进入 CP-02。

## CP-02 空间档案、接口与事务（PASS）

- 完成 `SpatialLocationService`、`SpatialLocationRules`、`SpatialLocationPermissions`、两个不可变位置版本 Mapper/DO、六个 `/sanitation/spatial/location` 路由及 `SpatialVehicleController` 的前置实现；写事务采用 `READ_COMMITTED` + `rollbackFor=Exception`，读事务采用 `REPEATABLE_READ`。
- 验证结果：Maven 定向 JUnit `SpatialLocationRulesTest` 4、`SpatialLocationServiceTest` 5、`SpatialTrackQueryTest` 4，共 13/13 PASS；真实隔离 HTTP 69/69 PASS；同对象/同版本/异对象并发、项目锁等待期间成员/菜单/对象撤权、两表 AFTER INSERT 故障回滚及运行账号 SELECT/INSERT 权限边界共 11/11 PASS；直接 Spring CGLIB 代理调用 17/17 PASS。
- 已保留并修正的首次失败：
  - 新版本表 `latest` 查询误用 `FOR UPDATE` 导致只有 SELECT/INSERT 权限的运行账号返回 500；项目行锁已串行化写，移除版本表锁定读并复验通过。
  - 项目锁等待期间撤成员后仍成功，根因是同一 `READ_COMMITTED` 事务内 MyBatis 一级缓存复用锁前 `SELECT UTC_TIMESTAMP(3)`；取得项目锁后清理本地查询缓存再进行锁后真实授权，复验拒绝且零写。
- 53 张旧环卫表在成功业务写前后逐表行数/内容 SHA-256 一致；版本表仅追加，未出现 UPDATE/DELETE 应用路径。

## CP-03 车辆与既有运营接口联动（PASS）

- 新增 `TrackVehicleApi.currentKitchen`、专用 Mapper count/current SQL 和 `TrackQueryService.latestKitchen`，服务层独立检查 `sanitation:spatial:query` 与 `sanitation:track:query`；原 G20 `latest`/history/weighing-location 保持原契约。
- 真实集成验证 14/14 PASS：KITCHEN 当前车辆、OTHER/停用车辆排除、类别变更和项目调拨后的查询、原 G20 全类别入口、G24 KITCHEN 线路与精确 resolve、G17 任务、G16 KITCHEN 统计、G21 月报、G18 设施不上图、G22 异常不推定坐标、G20 称重位置。
- 真实 Mapper SQL 捕获 8 条，COUNT/page/resolve/vehicles 均含租户与项目过滤，最新版本使用 `MAX(version)` 子查询；小表 `ALL` 扫描事实按设计记录，不宣称生产容量或 SLA。

## CP-04 Vue3 专题页及浏览器验证（PASS）

- 新增空间 API 客户端、`mapConfig.ts`、`spatialModel.ts`、OpenLayers 地图、映射/示意降级、位置登记/编辑/撤销/历史及多业务图层页面；仅依赖新增 `ol@10.6.1` 及必要闭包。
- 默认配置关闭底图；真实商业地图禁止访问；仅回环合成 WMTS 在隔离配置下启用。WGS84 与 CGCS2000 独立渲染，GCJ02/BD09/未知 CRS/无位置只保留列表；MAP_PICK 仅在能力校验与有效像素点击并确认后提交。
- 验证结果：Prettier 检查、`npm run ts:check`、默认 `npm run build:local` 与合成 WMTS 构建均通过；真实 Edge/真实登录/真实后端/真实数据库浏览器 29/29 PASS，包含项目切换清屏、只读账号无写按钮、无空间权限账号零空间请求及坏 capabilities 回退。
- 原 CP-04 首次失败与修复：`servicePointId=null` 查询参数被序列化为空串，API 客户端已对生产者省略该字段；共享默认日期范围由 31 天改为 30 天以满足既有 G17 `<31` 天契约；项目切换保留名称搜索条件已修复；多权限判定由 `checkPermi` 的任一语义改为全部满足。
- 原 CP-04 历史记录中发现的外域请求清单（既有应用 Iconify/Baidu 统计）在原任务被记录为“不含业务数据”，但该结论已被 G25-FIND-01 复核为 AC-20 默认零外域边界缺陷，完整首次 FAIL 记录保留在私有证据。

## G25-FIND-01 限定整改与补验（PASS，含已解决的 STOP-02）

- 原固定受测 `a439e15fb4a43837a46205c8aa7d43140611d4ef` / Tree `8c1002c3dee110aae214ef6b9311bd4daab0a3a1` 和原最终交付 D2 `3e284649bc1bd36c072a6a1e3338f00024e4d8f0` / Tree `f07349150f1f81c74c88b6074b4749ecfb8a7d46` 未被重写；作为 G25-FIND-01 起点的整改提交为 `720d572418c6727088be354d69f54fd035d8c367` / Tree `549454317fa6900ab8963512197c9b10ad8262cf`。
- G25-FIND-01 生效授权：`car_weight_evidence@7834d0d1f7dfb2b6ea240b0ee671bbad4bcb5215` / Tree `14bc5aab0460a7135b29762f946c478212f69ef1`；RV-01、RV-02、RV-04、RV-05 实际 PASS；RV-03 初始实际 FAIL：默认构建捕获 53 次外域请求尝试（2 次外部 `hm.js` 与 51 次 Iconify 抓取），按 STOP-02 保留现场。
- STOP-02 路径扩展授权：`car_weight_evidence@10ad6b1b2301f07ce9a0ad75b51f6626a3e60611` / Tree `6e808bf0fd2c68791881f49dd89ce899d990a160`；仅批准修改 `yudao-ui/yudao-ui-admin-vue3/src/plugins/tongji/index.ts` 和 `yudao-ui/yudao-ui-admin-vue3/src/plugins/svgIcon/index.ts`。
- RV-03 续行结果：`tongji/index.ts` 默认完全停用百度统计注入和 pageview 上报，显式忽略既有 `VITE_APP_BAIDU_CODE`；`svgIcon/index.ts` 仅注册 10 个集合中的 41 个必要图标定义与 3 个图标别名映射（对应父图标已包含，保留集合 `info` 的许可元数据），并在应用挂载前通过 `@iconify/vue@5.0.1` 的 `_api.setAPIModule`/`_api.setFetch` 禁用远程查询与 fetch。
- 真实 Edge 定向验证：默认地图关闭构建和回环合成 WMTS 构建各 30/30 PASS；登录初始化、登录后首页、G25 专题、项目切换、退出全流程外域请求尝试 0、外部 JS 0、外域上下文中继请求 0、页面内 fetch/XHR 外域调用 0；10 个本地图标集合正常渲染，未知菜单图标保持空 SVG 且无远程回退；默认构建不自动启用地图，合成构建仅在用户切换 CGCS 后向 `localhost:48080` 请求合成 WMTS。
- 构建产物体积：默认构建 9,509,649 → 9,536,959 字节（+27,310，+0.287%）；合成构建 9,510,050 → 9,537,360 字节（+27,310，+0.287%）；CSS/HTML 均无变化。
- 累计业务白名单 42 条（29A/13M）；Base 保护路径 12,469 条不变；V0001～V0012 原字节与 V0013 附件 A 原字节保持；原 720d 与 D2 不改写。

## 续行 CP-FINAL 固定受测与交付（D1/D2）

- 续行固定实际受测 Commit：`cc3da91894e497cf132b23a0c76b10da7aad42be`。
- 续行固定实际受测 Tree：`e5dcd339afd211e9db5f56f9d49ca9093c37fb1a`，父提交为上轮受测 `720d572418c6727088be354d69f54fd035d8c367`。
- 受测后仅允许 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份交付文档变化；业务代码、测试、V0013、菜单种子、POM、前端和依赖保持受测 Blob。
- 累计业务白名单 42 条（29A/13M）；相对固定 Base 的 12,469 条保护路径 mode/Blob 全部一致；V0001～V0012 与附件 A/E 原字节保持；720d→cc3da 仅两条获批 `M` 路径。
- 续行交付 D1：`d1e2ee484e25c962aaa7874e8a1bcb8ee39f002a` / Tree `40cd8c6889ca30082f09e98dd752435e5d67f2af`；仅四份交付文档变化，业务 Tree 保持 `e5dcd339afd211e9db5f56f9d49ca9093c37fb1a`。
- 续行最终交付 D2：本提交；仅四份交付文档回填实际续行证据与 Draft PR 锚点，业务 Tree 保持固定受测 `e5dcd339afd211e9db5f56f9d49ca9093c37fb1a`。
- 续行私有证据 Commit `c36872679c2561fa4b2870b6a813beaf54b6a0c8` / Tree `90821879377fd3a09cfd6b688ed6d589b5638b39`，Parent `10ad6b1b2301f07ce9a0ad75b51f6626a3e60611`，仅新增 `evidence/ENG-002G-25/review-find-01/rv03-continuation/` 四路径；`SHA256SUMS` 自身 SHA-256 `4db810632dc6905732db1845caa7f6c73c2bc92184c212c6dff17285c6c08b94`；ZIP `1,082,165` 字节、`68` 成员、SHA-256 `c080dabb9f707e605ddd044208ffdae781892ac78b768a3acde2aa975f19e385`。
- Draft PR #57：`https://github.com/weeleng/car_weight/pull/57`，目标 `master-jdk17`，归档时 D1 Head `d1e2ee484e25c962aaa7874e8a1bcb8ee39f002a`，状态 `OPEN`、Draft、未合并、变更路径 42 条；D2 仅回填四份交付文档。
- 本轮续行临时服务已停止：fresh MySQL `eng25-fresh-1610b3b9`、Redis `eng25-redis-88be1db5`、RabbitMQ `eng25-rabbit-30416cdf`、后端 PID `708107` 与预览/WMTS PID `708242`；所有端口已关闭，数据卷、日志、失败现场与证据保留，既有 `eng25-upgrade` 及历史 FIND-01 容器未被本轮启动或改写。
- 原 D2、原 FIND-01 证据 `c0570e978c4fa4e676aef682297aedc1b251ccfc` 与本轮续行证据均保留；最终状态保持 `REVIEW_PENDING`。
