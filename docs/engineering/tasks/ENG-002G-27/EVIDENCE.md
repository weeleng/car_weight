# ENG-002G-27 证据索引

## 固定依据

- Base：`79a9e79cd6da6e8c0c0ed283b99e99e764855b5d` / Tree `a33ba2a4aa2c55d2d96e152cc43c286247fe72da`。
- 固定设计：`5a7ad9be848b7450ae3a8af996d760df7d1bf60b` / Tree `ecdc14ea9a82048b2f3dea7302cd4271a8167142`；`SHA256SUMS` 自身 `bcc15c4d2e4142e47f6e6e161daa5a61f3f5c40019007768973862794c4d0115`。
- 生效授权：`cd435dbbf608aa6b2f55a10185a622a035ddbe81` / Tree `69706c99fdedb36e7ed965e8cd67a52cce6ac134`，父 `5a7ad9be848b7450ae3a8af996d760df7d1bf60b`；授权文件 SHA-256 `46c9ea75ede4f16f22b221a3aa095261789293be6c329aeba2b0837757faef9b`。
- 长期规则：`f0ef06380dcbffc7fa97958f10c734c1350ed495`。
- 固定受测 S：`c578ddc6d5c41a86a19ef1a9204de12d419eba5f` / Tree `f8b7de60049c8882961f770d94f830ffeeda2358`；相对 Base 恰好 28 条批准路径。
- 交付 D1：`0b396abbf8cca7be84fd0b2a88a213f38906571d` / Tree `2d6766d149979562ac5b2ba4f582144ea8365d24`；最终 D2 为本提交。S 后只修改本任务四份交付文档。
- 私有实施证据：`weeleng/car_weight_evidence@8f4a3dcfe3b87f08bcd928fa1974030a96743ae5` / Tree `a63af171a3d4f39097f9555c06fd20d7f19e8135`，Parent `cd435dbbf608aa6b2f55a10185a622a035ddbe81`；只新增四路径，未覆盖设计、授权或历史证据。
- `validation-evidence.zip`：`3,945,401` 字节、96 条目（95 内容成员 + `members.json`），SHA-256 `1c3ca58e7ef41ec29a7996c970fa0bba78dcbe1e11ce6bc618b25417430c9336`；`members.json` SHA-256 `b45b01668b2b5c1fd975f48a6738bd711e227d04ebc512e3efca116255fdb7cd`；`SHA256SUMS` 自身 `d3cce1f0241e5ca3bd280f170a327975f46c0afe2dd8e3ac66718fc752224414`。
- Draft PR [#59](https://github.com/weeleng/car_weight/pull/59) 目标 `master-jdk17`，D2 推送后保持 `OPEN`、Draft、未合并，并由远端回读 Head、目标与变更路径。

## 隔离环境与白名单

- 全新隔离容器 `eng27-fresh-607f16ec`，MySQL 8.4.13、UUID `908ee9f8-0269-11f2-b5bc-7aee0b66b331`、TLS 回环、UTC；`report_host=eng002g26-isolated` 继续使用固定 `geofencelab` 目标。
- 实读 106 张库表 = 固定 RuoYi 48 张 + 环卫 57 张 + Flyway 历史 1 张；`flyway_sanitation_schema_history` 为 15 条成功记录（0～14），无 V0015、候选 DDL 或新菜单/权限。
- Runner 实际顺序：baseline exit 0；validate exit 0；migrate `applied=14 target=0014` exit 0；validate exit 0；重复 migrate `applied=0 target=null` exit 0。
- 附件 C 28 路径 = 6 条新增任务文档 + 业务 21A/7M；Base 树 12,546 条，保护 Base 路径 12,539 条。当前 S 相对 Base 恰好 28 条，白名单外零变化，全部 mode `100644`；POM、锁文件、V0001～V0014、Runner、Target、菜单及共享配置零变化。

## 实现与运行证据

- HTTP 入口严格解析 JSON，拒绝重复/未知键、数字 ID、null、非法 UTC、超 24 小时、错误模式/任务字段及未来窗口；半开区间和恰 24 小时正例保留。
- VEHICLE 要求 Q+V+T；TASK 另要求 C；未知/错域围栏或车辆、跨项目、租户忽略与缺权限均无业务 data。任务来源缺 R/S/G 任一时只返回 `NOT_AUTHORIZED` 和空来源，不查询来源存在性。
- 真实 Spring 代理 19 项直调 PASS：无登录、TenantIgnore、错项目、缺 Q/V/T/C、来源脱敏、新请求前撤权均拒绝；无事务、写事务、错误隔离被拒；正常调用在同一 RR 连接上。
- 最终 JUnit 33 项全部 PASS，0 failure/error/skip：模块单元 25 项（device 4、operation 5、GIS 规则 9/服务 7），服务器真实 HTTP/安全/RR 并发 8 项（集成 5、安全 1、一致性 2）。完整 XML 与日志进入私有 ZIP。
- 真实隔离资源上限：128/129 历史为 code 0/400，128/129 版本为 code 0/400；5000/5001 正式点为成功/400，5000/5001 拒绝诊断同为成功/400，所有超限均整请求无 data。
- MySQL EXPLAIN 对历史、版本、轨迹、拒绝四查询分别使用 `uk_version`/`uk_gfv_version`/`ix_vehicle_capture`/`ix_project_receive` 索引，无全表全租户扫描；受控锁等待使轨迹查询出现 `SHARED_READ/PENDING` 表元数据锁。
- 15 秒 Spring 事务超时实测 15.097 秒返回 HTTP 200/CommonResult `code=500,data=null`，请求在锁释放前终止；MySQL `MAX_EXECUTION_TIME(10)` 探针实际返回 ERROR 3024，正式拒绝查询的 3000ms hint 执行完成。
- 成功、拒绝、超限与并发测试前后对隔离域业务事实执行摘要；查询不写轨迹、任务、位置、版本、计量、审核、交付、计费、异常或消息。

## 前端与浏览器证据

- Prettier、TypeScript、ESLint 与新增 Vue 组件 Stylelint 全部 exit 0；默认与回环合成 Vite 构建均 exit 0。最终产物均为 432 文件：默认 9,621,953 字节，合成 9,622,294 字节；新增复核 chunk 33,685 字节。
- 真实 Edge 默认构建 39/39 PASS，合成构建 38/38 PASS；两种构建 page error 与 console error 均为 0。
- 两构建外域请求尝试 0、外部 JS 0、外域业务数据 0；默认构建 WMTS 请求 0。合成构建 56 次 capabilities/瓦片请求全部为 `127.0.0.1:48080` 回环请求。
- 页面实际验证车辆与任务模式、PLANNED/ACTUAL、任务来源、候选/时间轴、多版本勾选、UNKNOWN 不入图、同 run 连线、真实 403 清旧结果、受控迟到响应丢弃、项目切换/退出清理和四类缺权限账号；旧 G26 latest/history/location 与 G25 原地图最小冒烟均 PASS。

## AC-01～24 结果

| AC | 结果 | 实际依据 |
| --- | --- | --- |
| 01 | PASS | 固定 Base/设计/授权实际回读、28 路径/21A7M、保护清单、模型可观测字段与分支无漂移 |
| 02 | PASS | 独立 MySQL 8.4.13/UUID/TLS/UTC、57 环卫表、Flyway 0～14、Runner 0/验证/迁移/幂等 |
| 03 | PASS | 严格 JSON/UTC/ID/窗口单元与真实 HTTP 正反请求 |
| 04 | PASS | 双租户、错项目、Q/V/T/C 组合权限、未知对象与来源脱敏；真实账号 |
| 05 | PASS | 真实 Spring 代理 19 项、同 RR 连接、无/写/错误隔离与撤权后新请求拒绝 |
| 06 | PASS | 历史窗口裁剪、H1/H2/缺口/错 history、完整性拒绝及单元/真实库断言 |
| 07 | PASS | V1/V2/停用/无版本、无采样切换、精确时间和损坏版本序列 |
| 08 | PASS | WGS84/CGCS2000、CRS 不匹配、0/100/101 精度、边界和原坐标不转换 |
| 09 | PASS | ENTER/EXIT、短 run/支撑不足、双侧不同时刻与支撑 ID 可追溯 |
| 10 | PASS | 180000/180001ms、历史/版本/来源/端点边界与断点不跨线 |
| 11 | PASS | 同毫秒等价/冲突、高 Long ID 字符串排序、乱序与计数守恒 |
| 12 | PASS | 可信拒绝屏障、无可信时刻不投影、迟到点重查及拒绝不入源 |
| 13 | PASS | 无点、无版本、缺口、边界/未知、`completeForSnapshot=true` 与不推断 |
| 14 | PASS | 128/129、5000/5001、EXPLAIN、RR 锁、15 秒事务超时与 MySQL 3024 |
| 15 | PASS | 真实任务/版本/车辆、EXPLICIT/ACTUAL/PLANNED、缺时间/错项目拒绝 |
| 16 | PASS | 当前点与固定生成线路/班次分离；缺 R/S/G 不读来源且响应脱敏 |
| 17 | PASS | 真实表锁下 RR 快照不混入并发提交，后续请求可见新提交，跨 API 同事务 |
| 18 | PASS | 成功/拒绝/超限/并发前后隔离业务事实不变，无写路径、事件或消息 |
| 19 | PASS | 真实登录浏览器、车辆/任务/时间口径、服务端结果与 G25/G26 最小冒烟 |
| 20 | PASS | 版本/CRS/UNKNOWN/断点、真实 403、迟到响应、对象/项目/权限/退出清理 |
| 21 | PASS | 默认/合成 Edge 全项、外域 0、合成仅回环 WMTS、控制台/页面错误 0 |
| 22 | PASS | JDK17 package、实际 JUnit/Spring、TypeScript、两种正式构建及受影响回归 |
| 23 | PASS | S 后四文档限制、28 路径/12,539 保护、私有四路径、Commit/Tree/父链及 ZIP/SHA 已在远端独立回读 |
| 24 | PASS | PR #59 目标/OPEN/Draft/未合并及 D1 Head 已实读；D2 推送后再次回读最终 Head 与路径 |

AC-01～24 当前未发现未解决 FAIL 或未解除 STOP。D2 推送后只回读远端 Head/状态，不再修改已固定受测 S 或最终四文档。

## 首次失败、修正与复验

- 服务器测试首轮 8 项全 404：runtime 加载旧 JAR；重新 package 后用嵌套 `sanitation-gis-biz` JAR 确认 G27 class，再跑 8 项通过。
- 首轮真实服务器断言 3 失败：任务固定线路预期误写 29701（实际 29001）、补点/并发夹具逐点随机来源连续性键、元数据锁误筛选 `LOCK_TYPE=TABLE` 而实际等待为 `SHARED_READ`；仅修正测试断言/夹具，不改产品规则，复验通过。
- Spring 直调首轮只失败于验证程序未读取类级 `@Transactional`；修正验证程序注解读取后 19/19 通过。
- 128/129 验证脚本首次 SQL 分隔符错误且未提交任何夹具，修正后四项通过；EXPLAIN 首次因 MySQL batch 换行转义无法 JSON 解析，修正采集转换后四项计划通过。
- 首次 15 秒超时探针仅记录 18 秒采样点；改为结束时间驱动后实测 15.097 秒并保留 ERROR 3024 探针。
- 最终单元复跑沙箱内 Mockito self-attach 被拒；同一命令在受控沙箱外通过，产品未改；失败日志保留。
- 浏览器首轮因 `VITE_BASE_URL=127.0.0.1:48080` 与 48091 预览端口不一致连接拒绝；验证构建改用统一 48080 回环环境后消除，未改 `.env`。
- 浏览器后续暴露版本选择折叠区默认收起，已将上下文区默认展开并重建/复验；项目切换夹具中文名称和候选提示文本断言错误均属验证输入，修正后通过。
- Prettier/Stylelint 首次发现新组件样式格式问题；格式化后重新执行 TypeScript/构建及两构建 Edge 全矩阵均 PASS。

## 限制与继承

LIM-01～04、BLOCK-001～007 及未批准 ADR/DEC 均未解除；不宣称真实地图、真实客户/设备、跨 CRS 转换、生产容量/SLA、自动事件、自动任务推进、停留或违规结论。私有实施证据已仅新增四路径并独立回读，最终 D2 只回填四文档。
