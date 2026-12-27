# ENG-002G-26 实施进度

## CP-00 — 完成

- 实际读取固定设计、附件 A～E、`SHA256SUMS`、正式生效授权及长期规则；设计摘要与 `SHA256SUMS` 一致（`4fb1dfad27204f13877c40ebe6aaff9b16397d4711cb2874402a0cf4b99f32b1`），授权文件 SHA-256 `34baf28a33e734c5b37c3c5edf172fc027536cffdad94c610d9942b0a46eef11`。
- 业务 Base `952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8` / Tree `ca2368f2966837e893e63a1c68ae3b2439fc0e42`；创建唯一任务分支 `engineering/eng-002g-26-geofence`。
- 确定性白名单核查 44 条（35A/9M），9M mode/Blob 匹配、35A Base 不存在；Base 树 12,511 条、保护 Base 路径 12,502 条。
- 实际会话日志显示 provider `deepseek`、model alias `deepseek-flash`、effort `max`；精确上游 `1214` 后缀不可独立观测。

## CP-01 — 完成

- V0014 与附件 A 逐字节一致，G26 菜单种子与附件 E 逐字节一致；`geofencelab` 上限 14，旧目标上限不变。
- Fresh MySQL 8.4.13：baseline 0、validate、migrate、validate、重复 migrate 全部退出 0；57 张环卫表、15 条迁移历史。
- 非空 V0013 升级：55→57 表、14→15 历史；既有 55 表结构/行数/确定性内容摘要不变，仅新增两张空围栏表。
- 旧 `spatiallab`/`routelab` 拒绝 V0014；错误 marker、错误历史表、非回环 URL、缺少 V0014 等负向输入均退出 2；菜单父/ID/路径/权限预检及四行回读通过，零自动角色授权。
- 首次升级夹具误用 V0013 不允许的 `source_provider=PROJECT_DOCUMENT`，真实触发 MySQL 3819 `ck_splv_position`；事务零残留，修正为合法值后 PASS，失败保留。

## CP-02 — 完成

- 两表 DO/Mapper、严格几何与规则、区域版本服务、项目锁后重授权、幂等摘要、精确 `BigInteger` 叉积/闭包判交/半开射线、UUID 与版本 CAS、不可变追加事务已实现。
- 新服务与 Mapper 仅按 tenant/project/scope 查询；应用账号对两表仅获得 SELECT/INSERT，UPDATE/DELETE 实测返回 MySQL 1142。
- 新增 22 项 GIS 单元测试与 3 项 base API 测试全部 PASS；Maven JDK21 编译/打包通过。
- 真实 HTTP/数据库验证通过：两类型/重叠/跨项目同 code、V1→V2→V3→V4→换 CRS V5、历史/当前查询、重放冲突、非法输入零写、V1/V2 时间边界、空历史、游标绑定、自交/重复/跨 5 度/85 度与严格十进制拒绝。

## CP-03 — 完成

- 完成 `SpatialLocationReadApi`/Impl、`TrackVehicleApi.currentById`、`TrackVehicleMapper.currentById` 与 `TrackQueryService.latestVehicle`，保持 G20/G25 旧语义和跨模块公开 API 边界。
- 真实 HTTP 核验覆盖当前/历史/G25 对象位置、WGS84/CGCS2000 分离、GCJ02 不兼容、FRESH/STALE/无位置/精度不足、撤销/未登记/停用对象、跨项目/跨租户拒绝、版本有效期、严格游标与 G20 当前查询回归。
- 真实 Spring 直调 15 项 PASS：无登录/缺 Q/M/V/T/S/P/SP、普通成员、锁等待期间真实降权、锁后拒绝、通过既有项目成员服务恢复管理员后原请求成功；事务注解读写隔离检查 PASS。
- 6 项服务器测试（集成 2、权限 1、并发 3）全部 PASS；并发覆盖同 UUID、不同 UUID 同 code、同 expectedVersion 竞争。

## CP-04 — 完成

- 新增严格 API、区域管理/编辑/历史/核验 Vue3 页面；`SpatialMap.vue` 仅增加可选同 CRS 区域多边形与核验点层，保留原默认/合成地图网络门控。
- 浏览器跨版本竞态：修复 `GeofenceVerify.vue` 在新区域历史返回前沿用 version 1 的问题；区域切换立即绑定列表最新 version，并分离版本读取与核验请求代号，丢弃迟到响应。
- Prettier 与 `npm run ts:check` PASS；默认地图关闭和回环合成 WMTS 两种 Vite 构建 PASS。
- 真实 Edge `125.0.2535.67`：两种构建各 15/15 PASS，均 0 外域请求尝试/0 外部 JS/0 外域上下文/0 page error/0 console error；合成构建仅向 `localhost:48081` 发 13 次 WMTS 请求，版权标注可见。

## 最终边界

固定受测 S、D1、D2、私有证据及 Draft PR 的实际锚点由四份受测后可更新文档记录。全部历史限制、LIM-01～04 和 BLOCK-001～007 继续有效；不宣称真实底图、跨 CRS 转换、真实客户/设备或自动围栏事件。

## G26-FIND-01 / G26-FIND-02 限定整改 — 完成

### RV-01 — 最新定位版本时间

- `GeofenceVerifyService.latest()` 同时校验 `queriedAt` 与最新点的 `capturedAt` 位于选定版本 `[effectiveFrom,effectiveTo)`；缺失/非法/未来时间按附件 B 保持 `NO_VALID_POSITION` 或 `INVALID_SOURCE_POINT`，版本时间不匹配为 `UNKNOWN / AREA_VERSION_NOT_EFFECTIVE`。
- 新增修订边界、精确起点/终点、未来点、缺失和非法时间、STALE、无定位及停用区域单元断言；真实 HTTP 证明修订前 FRESH 点对 V2 返回 `AREA_VERSION_NOT_EFFECTIVE`，刷新为当前定位后返回 `INSIDE`。

### RV-02 / RV-03 — 权限、上下文与浏览器边界

- G26 页面使用本地 `hasAllPermissions()` 逐项求交集，不修改公共 `checkPermi`/`hasPermi`：轨迹为 Q+V+T，对象位置为 Q+V+S+P，服务点为 Q+V+S+P+SP；车辆列表保持 S+T 独立门控。
- 区域、版本、模式、对象、车辆、时间窗口、项目与权限变化均使用递增请求代号和清理函数；迟到响应、权限拒绝、列表失败、退出不会回填旧结果或旧地图层。
- 默认构建真实 Edge 最终 39/39 PASS；合成 WMTS 构建最终 40/40 PASS。两者外域请求尝试、外部脚本、外域业务数据和 page/console error 均为 0；默认 WMTS 请求 0，合成仅 6 次同源回环 WMTS 请求。
- 合成复验首次发现既有默认地图视域把 CGCS2000 区域与点落在可视范围外；按白名单授权在 `SpatialMap.vue` 增加仅对新 G26 area/verification 图层生效的 extent 适配，默认 G25 无新 props 行为不变，复验后同 CRS 多边形与点均可见。

### RV-04 — 迁移与事务

- 独立卷副本验证错误实例 UUID、错误环境、伪造 Flyway 历史、G26 表目录结构漂移均被 Runner 拒绝；正式 Runner 在隔离 MySQL 8.0.28 空库中于任何 DDL 前拒绝该非批准版本，前后 `sanitation_*` 表数量均为 0。
- 在既有合法隔离区域上注入追加版本 `AFTER INSERT` 信号失败后，真实 API 返回系统异常；主档 1 行、版本 1 行、行内容 SHA-256 均不变，失败版本未提交，临时触发器已清除。

### RV-05 — 空间核验

- 真实隔离 HTTP/数据库验证 CGCS2000 同 CRS 正向 `INSIDE`、GCJ02 `UNSUPPORTED_CRS`、WGS84/CGCS2000 `CRS_MISMATCH`。
- 验证同一车辆跨项目调拨前后历史归属：项目 26101 与 26102 各自只返回本项目采样，跨项目资产查询被拒，固定归属不被当前项目改写。
- 验证版本有效起点、邻接毫秒边界、同采集时刻不同 eventId 的稳定分页与重复第二页、迟到点补充后的重新查询；对全部 `sanitation_*` 表执行计数/校验和前后快照，核验零业务事实变化。

### 最终定向测试

- 模块定向 JUnit：27 项，0 failure/error/skip。
- 最终服务器定向方法：5 项真实隔离集成 + 1 项真实权限，均 PASS；首次编译/夹具/时钟/夹具状态错误及复验均保留。
- Prettier、`npm run ts:check`、默认与合成正式构建均 PASS；最终整改受测与交付锚点由 CHECKPOINT、EVIDENCE、DELIVERY 和恢复入口在 R1-D1/R1-D2 回填。
