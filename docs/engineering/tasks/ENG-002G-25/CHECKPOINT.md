# ENG-002G-25 检查点

## CP-00 固定基线、授权及直接依赖（PASS）

核查日期：2026-12-27（Asia/Shanghai）。

| 项目 | 实际结果 |
| --- | --- |
| 当前实际模型 | 当前会话 `session_meta.model_provider=deepseek`，最新 `turn_context.model=deepseek-flash`、`effort=max`；上游精确 `V4.1-Flash-1214` 后缀不可本机独立观测，未触发 STOP-01。 |
| 业务基线 | 远端 `master-jdk17` = `1c48ac2b82edc9661dcec541a21ceaea6f94b59e`，Tree `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0`；工作区在此前干净。 |
| 任务分支 | 由固定 Base 创建 `engineering/eng-002g-25-spatial-map`；远端分支和旧 PR 均不存在。 |
| 生效授权 | `car_weight_evidence@b446eb499292407e4848bff9377cc2661330bbf9` / Tree `a894e922c759e09bf4e540f7f2b92541aa759a30`；授权文件 SHA-256 `8b70dd0558f0431204d8a1899c3722403439a9974f7cecd09c2eaacf0575b9fb`。 |
| 固定设计 | `car_weight_evidence@4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / Tree `ac596a153dafba4497d4df5c7d8ac2d1dc873932`；六内容文件摘要全部匹配 `SHA256SUMS`，其自身 SHA-256 为 `08d7ea335e98371e845eff69ec6bf1291cead91bd4e7371388f82b243daba411`。 |
| 精确白名单 | 附件 C 业务 40 条（29A / 11M）、私有证据 6A；29 条 A 在 Base 均不存在，11 条 M 的 path/mode/Base Blob 全部匹配。 |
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
- 已保留并修正的页面问题：`servicePointId=null` 查询参数被序列化为空串，API 客户端已对生产者省略该字段；共享默认日期范围由 31 天改为 30 天以满足既有 G17 `<31` 天契约；项目切换保留名称搜索条件已修复；多权限判定由 `checkPermi` 的任一语义改为全部满足。
- 浏览器外部请求清单中的既有应用（图标/Baidu 统计）请求不含项目、坐标、业务对象或 WMTS 参数；G25 地图/业务未向外部供应商上传业务数据。

## CP-FINAL 固定受测与交付（D1/D2）

- 固定实际受测 Commit：`a439e15fb4a43837a46205c8aa7d43140611d4ef`。
- 固定实际受测 Tree：`8c1002c3dee110aae214ef6b9311bd4daab0a3a1`。
- 受测后仅允许 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份交付文档变化；业务代码、测试、V0013、菜单种子、POM、前端和依赖保持受测 Blob。
- 业务白名单 40 条（29A/11M）；相对固定 Base 的 12,471 条保护路径 mode/Blob 全部一致；V0001～V0012 与附件 A/E 原字节保持。
- 私有实施证据 Commit `09df812ac96f6091a3836642caf2ac5f26afe531` / Tree `e10fb4dcf3027ef9c3850eab165fcfe3f8e0d19d`，Parent `b446eb499292407e4848bff9377cc2661330bbf9`，仅新增 `evidence/ENG-002G-25/` 六条批准路径；SHA256SUMS 自身 SHA-256 `c9a6e65409820ee7751bdcb3f8bb21d7aefbfcecd0c81f65d1f8349e25a4568e`；ZIP `1,493,960` 字节、`159` 成员、SHA-256 `f987a0c94006a34df6344100e9a37578e40e1a023c7ce4ce124164fb2c174029`。
- Draft PR #57：`https://github.com/weeleng/car_weight/pull/57`，目标 `master-jdk17`，归档时 D1 Head `6fca90b2569d79cc3f2a51011d317fe8fe2deff2`，状态 `OPEN`、Draft、未合并；D2 只回填四份交付文档并保持业务 Tree 不变。
- 临时预览服务、后端、Redis、RabbitMQ、两份 MySQL 8.4 隔离容器全部已停止，隔离卷、日志、失败现场与证据保留；未触碰其他任务服务。
- 未触发 STOP-01～13；LIM-01～04 与 BLOCK-001～007 继续有效；最终状态保持 `REVIEW_PENDING`。
