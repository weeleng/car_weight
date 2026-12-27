# ENG-002G-26 证据索引

## 固定依据

- Base：`952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8` / Tree `ca2368f2966837e893e63a1c68ae3b2439fc0e42`。
- 固定设计：`b65cffb9efa45e9c98438fd485a18ba5c0152b0b` / Tree `cb3cff66a2e483491d88671f9f8bda3fca6993bb`；`SHA256SUMS` 自身 `4fb1dfad27204f13877c40ebe6aaff9b16397d4711cb2874402a0cf4b99f32b1`。
- 生效授权：`8c3fbae3ae29c13a2915a376fa0f2e6040f1e067` / Tree `fcbb48b1840e6c08937754ef3ec36b8d3a093845`，文件 SHA-256 `34baf28a33e734c5b37c3c5edf172fc027536cffdad94c610d9942b0a46eef11`。
- V0014 SHA-256 `15ba23cff79317cae0b56897f24352ce0a2cc9ba3dd079e86cc67b81e4ab2768`；菜单种子 SHA-256 `cbec023bab91b7afa00b8b2e405a0672b1a43fcdd2a6b56d1dada9e05dd39b72`；两者与附件原字节一致。
- 固定受测 S：`552342f563adf1d71a22e4a6d1f2a9327e65b07f` / Tree `6c0a118f19e235cad04885c01663b6c8a9d0f7e4`；相对 Base 44 条白名单；受测后只有四份交付文档可由 D1/D2 更新。
- 交付 D1：`ff802026334eec30bf2be4e517403b12ca75fe5a` / Tree `3828f5fda46e4cdb2f1c66426fb364324c2fefb3`；仅四份交付文档变化。
- 私有实施证据：`da0450bdab587e8e7d5606281a37606f89a670da` / Tree `905978fa1b046748de4c8f922de020fefb4ac605`，Parent `8c3fbae3ae29c13a2915a376fa0f2e6040f1e067`；仅新增 `acceptance.md`、`environment.json`、`validation-evidence.zip`、`SHA256SUMS` 四条路径。
- `validation-evidence.zip`：`1,644,959` 字节、85 条目（84 内容成员 + `members.json`），SHA-256 `eba4a5ad163b7cd1a56405e506dbf0b25f4a5fab3a20aafc36617eba05d0246d`；`members.json` SHA-256 `83577291ab065777ae4bb5500405d11601a7ed32aa89488242a7afe69aaa6b35`；`SHA256SUMS` 自身 `4953e27fe475efff5e7f08bf0c21a219bb0ff3f351d8b9ad070be777670f6f1a`。
- Draft PR：#58，目标 `master-jdk17`，D1 时实际回读 `OPEN`、Draft、未合并、44 条变更路径；D2 推送后实际 Head 为 D2。

## 实际验证

- CP-01：fresh MySQL 8.4.13 57 张环卫表、15 条历史；V0013 非空升级 55→57 表，既有 55 表结构/行数/内容摘要不变；旧目标上限与四类 Runner 负向输入拒绝（退出 2）；菜单四行及零角色授权回读。
- 定向 JUnit：25 项模块单元测试 + 6 项服务器集成/权限/并发测试，全部实际 PASS，0 failure/error/skip；完整 XML 报告在私有证据包。
- 后端真实脚本：AC-04～20 所属接口/版本/几何/CRS/车辆/对象/重放/事务/历史保护分组全部 PASS；额外脚本覆盖停用版本、跨项目/跨租户车辆与对象、精度不足、游标跨作用域、未来/24 小时边界及 G20 latest 回归。
- Spring 直调：15 项 PASS，包含 controller 之外的无登录、缺 Q/M/V/T/S/P/SP、普通成员、真实项目锁等待期间成员降权、锁后拒绝和通过既有成员服务恢复后原请求成功；事务注解全部符合 READ_COMMITTED/REPEATABLE_READ 与 readOnly 配置。
- 不可变性：`lab_web_run` 对 `sanitation_geofence`/`sanitation_geofence_version` 的 UPDATE/DELETE 均返回 MySQL 1142，前后事实一致；触发器注入版本 INSERT 失败后主档/版本零残留。
- 前端：Prettier PASS、TypeScript PASS；默认和合成 Vite 构建 PASS；真实 Edge `125.0.2535.67` 两构建各 15/15 PASS，外域请求尝试 0、外部 JS 0、外域上下文 0、page/console error 0；合成 WMTS 13 次请求全部到 `localhost:48081`，版权标注可见。

## AC-01～26 候选结论（CP-FINAL 文档定稿时复核）

AC-01～AC-24 的实际隔离验证均为 PASS；AC-25 的 44 条白名单、12,502 条保护路径、S/D1 四文档限制、私有证据四路径与 ZIP/SHA 回读均为 PASS；AC-26 的 Draft PR #58 目标、状态、未合并与最终 `REVIEW_PENDING` 回读均为 PASS。

## 首次失败与复验

- CP-01 合成 V0013 夹具首次违反 `ck_splv_position`（3819，`PROJECT_DOCUMENT` 非法）；事务回滚为零，改用 `OTHER` 后通过。
- 定向测试首轮遇到沙箱禁用 Mockito self-attach、`GeofenceServiceTest` 重复顶点夹具和冲突 action 夹具；保留日志后修正夹具并在受控权限下复验通过。
- 服务器集成测试首轮把 code 作为 name 过滤并遇到过期合成定位；修正为唯一区域名并刷新隔离合成轨迹时间后复验通过。
- 浏览器默认构建首次因 `.env.local` 的 `VITE_BASE_URL=48080` 与 G26 预览端口不一致而连接拒绝；通过进程环境覆盖为 `48081`，未修改 `.env`。
- 浏览器项目切换夹具缺少 `26102` 成员关系；补充隔离合成成员后通过。
- 合成浏览器首次因临时 WMTS 夹具的 `ScaleDenominator` 与矩阵不一致未创建画布；按精确地理矩阵公式修正临时夹具后通过。
- 浏览器 UI 修订后暴露 `GeofenceVerify.vue` 在版本历史返回前沿用了 v1 的竞态；这是本轮获批文件内的前端缺陷，修复为立即绑定列表最新版本并分离请求代号，重建默认/合成产物后两构建各 15/15 PASS。
- Spring 直调首次在事务外调用 `MANDATORY` 的 `TrackVehicleApi.currentById`，按契约包入真实只读事务后通过；产品未改。
- 应用账号不可变检查首次使用错误监听/连接方式（root/socket），改为真实 `lab_web_run` TCP+SSL 后确认四次命令均 MySQL 1142。

## 限制与继承

LIM-01～04、BLOCK-001～007、真实商业地图/真实客户设备/真实跨 CRS 转换和生产边界均未解除；本轮不宣称自动围栏事件、线路偏离、停留分析或生产容量/SLA。

私有证据包四路径已由 Commit `da0450bdab587e8e7d5606281a37606f89a670da` 固定并独立回读；业务仓库 D2 只回填四份交付文档。
