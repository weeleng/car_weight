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
