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

## G27-FIND-01 限定整改证据 — R1

### 授权、范围与继承

- 固定整改授权 `weeleng/car_weight_evidence@d4020c3056f36fb0d332c70e20463d17057b8007` / Tree `46bdba7fc7fd34f3fbd57a8cb2a0147516dacf95` / Parent `8f4a3dcfe3b87f08bcd928fa1974030a96743ae5`；授权文件 SHA-256 `aa5498f720104ae41cb319d42bab6a41c0bad02df992bbce6a5ebd3fe92285c2`。
- 原 D2、原 S/D1/D2、原私有证据 Commit `8f4a3dcfe3b87f08bcd928fa1974030a96743ae5` 与原 ZIP SHA-256 `1c3ca58e7ef41ec29a7996c970fa0bba78dcbe1e11ce6bc618b25417430c9336` 未修改。原 33 项 JUnit、19 项 Spring 直调、原默认/合成浏览器与迁移证据按固定旧成员继承，原因：R1 不改后端生产代码、迁移、依赖或旧页面。
- R1-S `349b551c9be5a6f2fd5f16620356b55e76d8590e` / Tree `8bf3adbf19c227eeb86941ca1e6e6a32414bb57b` 相对原 D2 只改 3 条批准路径：`GeofenceExecutionReview.vue`、`SanitationExecutionReviewIntegrationTest.java`、`SanitationExecutionReviewSecurityTest.java`。原 D2 其余全部路径、mode 与 Blob 不变；累计相对 Base 仍为原 28 路径、21A/7M，Base 保护路径仍 12,539 条。

### RV-01：FIND-01A 前端整改及真实浏览器

- `GeofenceExecutionReview.vue` 增加可观测 R/S/G 权限键监控；任一变化立即清空 response、候选、时间轴、地图、任务来源与错误并废止复核代次。模式、权限、项目、区域、任务、日期范围等变化分别废止 task/vehicle 请求代次并校验辅助请求 scope；不恢复旧列表。
- 复核请求保存不可变请求 scope，接收前精确核对当前活动代次与当前 UI scope；响应逐项核对 `mode/projectId/vehicleId/geofenceId/from/to/timeBasis`，TASK 另核对 `task.taskId/taskVersion/projectId/vehicleId`，VEHICLE 强制 `task=null`。不匹配时只保留失败空态，不回填旧坐标、候选、来源或错误。
- 真实 Edge 默认与回环合成构建均 **57/57 PASS**。覆盖 13 个完整 response scope 不匹配反例（8 VEHICLE、5 TASK）、迟到成功/失败、R/S/G 可观测变化与恢复、真实撤权后的 `NOT_AUTHORIZED`、Q/V/T/C 真实 403/data=null、任务与车辆辅助列表在模式/权限/项目/区域/查询条件变化后的迟到丢弃、任务选择切换、真实 403 空态、跨项目与退出清理。
- 两构建外域请求尝试、外部 JS、外域业务数据均为 0；默认 WMTS 0，合成 92 次请求全部到 `127.0.0.1:48080`；页面与控制台错误均为 0。实际角色菜单变化经隔离控制端点写入、Redis 缓存清理并回读；浏览器使用真实 `/system/auth/get-permission-info` 更新可观测权限。

### RV-02～06：真实隔离数据库与 HTTP

- RV-02：安全测试把所有拒绝强化为精确 403 且 `data=null`，加入普通项目成员正例、不存在围栏/车辆及无历史车辆。真实历史夹具覆盖同项目 H1/H2、有效边界前 1ms/恰边界、归属间隙、后续项目 B 归属、本域错误 historyId 的 `HISTORY_UNRESOLVED` 与空 source；项目 A 查询只返回 A 历史，项目 B 只能由 B 授权身份读取，仅 A 身份访问 B 为 403。浏览器手工输入已调拨历史车辆 27599 后仍可复核 A 历史并得到候选。
- RV-03：真实版本夹具覆盖 V1→V2 修订→停用→重新启用、启用前与版本边界、同几何切换及停用 UNKNOWN；真实 EXIT 两侧各两个时刻、单侧短 run 无候选、合法来源键切换产生 `SOURCE_CHANGED` 断点且候选为 0。页面显示停用/未知及历史版本，地图只画服务端选中版本、同 CRS、非 UNKNOWN 数据；独立 run 连线不跨断点。
- RV-04：真实拒绝夹具覆盖 capturedAt 位于窗口内、receivedAt 晚于 `to` 的可信拒绝，包含候选两侧之间及与正式采集同刻；两者均阻断候选。INVALID_TIME/INVALID_PAYLOAD 不进入时间轴；SCOPE_MISMATCH/UNRESOLVED_HISTORY 只聚合为通用 `REJECTED_DIAGNOSTIC`；跨项目、跨租户及无授权历史时刻的拒绝均不出现，响应不含拒绝 eventId、坐标、设备或 grant。
- RV-05：真实任务测试补足 ACTUAL 实际时间不完整、运行/取消任务 ACTUAL 拒绝、计划/实际窗口不等、任务版本/车辆不符的 400/data=null，以及错域任务 403/data=null。使用原 G24 路由创建、班次创建、生成契约建立任务，再经合法 route/schedule 更新和 `/task/update` 调整当前点；G27 仍返回原生成 routeVersionId/name/point 顺序与 scheduleVersionId/name，当前任务 v2、当前点单独变化且不改变固定来源。
- RV-06：在 57 张环卫表上对合法、真实 403、真实 400、真实 5001 超限请求执行前后行数、CHECKSUM 及列/索引/约束摘要比较，结果完全一致；5001 点夹具准备位于 before 快照之前并独立记录，查询造成的副作用为零。权限角色 `lab_web_run` 在 G24 合成准备期间仅临时获得指定锁表 UPDATE，测试结束已撤销并回读无 project/vehicle UPDATE 权限。

### RV-07：工具链、构建与失败复验

- 最终服务器定向运行：`SanitationExecutionReviewIntegrationTest` 12 项、`SanitationExecutionReviewSecurityTest` 1 项与原 `SanitationExecutionReviewConsistencyTest` 2 项全部 PASS，共 15 项，0 failure/error/skip。原始 Surefire XML 与日志进入追加 ZIP。
- Prettier、TypeScript、ESLint、New Component Stylelint 均 exit 0；默认构建 432 文件 `9,624,030` 字节，合成构建 432 文件 `9,624,371` 字节；构建后再次完成两构建真实 Edge 57/57 复验。
- 首次服务器失败保留三份日志：短 run 断言误计三个单点 run 且 G24 临时写夹具缺项目锁权限；第二次缺车辆锁权限；第三次把合成任务工作日期放未来，触发 G27 未来窗口拒绝而非目标 ACTUAL 断言。逐次仅修正测试夹具/断言或隔离临时权限，未改后端生产代码，最终通过。
- 首次浏览器失败保留：来源断点文本未等待渲染、真实 403 的全局 toast/组件空态文案断言、重复原因定位器及合成权限延迟响应实际返回 403 的错误期待；修正验证脚本后两构建 57/57。隔离状态脚本首次误接 `system_menu.tenant_id`，修正后确认角色基线、只读权限、夹具计数与 57 表均恢复。

### AC 继承与补验结论

- 本轮强化 AC-04、06、07、09、10、12、15、16、18、19、20；对应 RV 均为 PASS。AC-21、22 由默认/合成 57/57 浏览器及构建 PASS 补强。
- 原 AC-01、02、03、05、08、11、13、14、17 的固定证据继续继承；本轮后端生产源码、迁移、依赖、算法和事务代码未变，无继承冲突。
- AC-23：追加私有证据 Commit `7d8219227c8d4a0d2f1f6f438bb68a9707e6d72c` / Tree `e3d5fdcc07e754a42bc52c7182bee003886db578` / Parent `d4020c3056f36fb0d332c70e20463d17057b8007`，远端重新克隆独立回读为 4A/0M/0D，仅新增 `evidence/ENG-002G-27/find-01/` 四路径。ZIP `3,430,156` 字节、69 条目（68 内容成员 + `members.json`），SHA-256 `d9e3c964968eec59d15a196660e02b49cfa38980ac70d238f2a3c9219e4e7b15`；`members.json` SHA-256 `a0b7296dcf9562ee53d4f620e280dabdb7effe8ba0335a875c76ff380ad2df40`。
- AC-23 外层摘要：`acceptance.md` `3462951ef3b5a4902825d610eec17c7f03c63dd682a0552bfef990724f9017ed`；`environment.json` `22ec6ff606fb22fd375587cc6cb606b610af379a8db76cf15a0820989159437d`；`validation-evidence.zip` `d9e3c964968eec59d15a196660e02b49cfa38980ac70d238f2a3c9219e4e7b15`；`SHA256SUMS` 自身 `3a0d1b24be6b80bf0b8079457c62cbd99a4f29fd6427616825d50507a3da5532`。
- AC-24：R1-D2 推送后 PR #59 保持目标 `master-jdk17`、`OPEN`、Draft、未合并，实际 Head 更新为 R1-D2；累计相对 Base 仍为 28 路径、21A/7M，R1 增量 7M，原 D2 其他 12,560 路径不变。
- STOP-01～12：本轮未触发。全部历史限制、LIM-01～04、BLOCK-001～007 与未批准 ADR/DEC 保持有效。

## G27-FIND-01 RV-05 剩余证据限定补验 — RV05-D1

### 授权、受测锚点与范围

- 固定补验授权 `weeleng/car_weight_evidence@55fa250d13f92e734222dbf6062d3c123c0146e4` / Tree `e80a2eb5c9cbe9c65586a603e5a47c40de8e95d7` / Parent `7d8219227c8d4a0d2f1f6f438bb68a9707e6d72c`；授权文件 SHA-256 `d7c89a3ec21372a24cb19dc4ad3ba62da68a233cb795ba86aba777ba5a6c1d75`。
- 本轮唯一业务起点为 R1-D2 `7dccb90bbbd282c77b8ec4bc4326e131ebfca758` / Tree `a252b8e731a38af1e91823296a6751ff2d13ec9e`；固定受测 RV05-S `882a3f7cef8e3203b86935aa76afa53e74c75f78` / Tree `9d5fee9ae8e0a7413fceb068de84d07952aa22a3`，父为 R1-D2，仅修改 `SanitationExecutionReviewIntegrationTest.java`（1M）。
- 仅补强 `taskOriginStaysFixedWhileTemplatesAndCurrentTaskPointsAdvance()`；原方法中的 ACTUAL 时间不完整、取消任务等既有断言均保留，未修改生产源码、其他测试、迁移、POM、依赖、配置或菜单。原 Base 保护 12,539 路径与 R1-D2 保护 12,560 路径不变；累计相对 Base 仍为 28 路径、21A/7M。

### 唯一目标测试的真实结果

- 实际命令：`JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 mvn -o -q -pl yudao-server -am -Dtest=SanitationExecutionReviewIntegrationTest#taskOriginStaysFixedWhileTemplatesAndCurrentTaskPointsAdvance -Dsurefire.failIfNoSpecifiedTests=false -DfailIfNoTests=false -Dstyle.color=never test`。
- 实际退出码：`0`；Surefire XML：`tests="1" failures="0" errors="0" skipped="0"`，case 为 `taskOriginStaysFixedWhileTemplatesAndCurrentTaskPointsAdvance`，case time `2.354s`、suite time `2.553s`。
- 真实 G24 原始线路 V1 为版本 1、版本 ID `29109`，原线路状态点数组严格为 `[27301/27401/1, 27302/27402/2]`；原班次 V1 版本 ID `28908`；原生成任务 `28006` 的 v1 当前点与线路两点一致。
- 合法升版后只读持久化事实确认：当前线路 V2 版本 ID `29110`，状态点已反转为 `[27302/27402/1, 27301/27401/2]`；当前班次 V2 版本 ID `28909`；当前任务版本为 2 且仅保留 `[27302/27402/1]`。`sanitation_collection_generation` 仅一条，仍固定 `generationId=29305`、`taskId=28006`、`routeVersionId=29109`、`scheduleVersionId=28908`。
- 升版前后两次真实 `POST /sanitation/geofence/verify/execution`（TASK、EXPLICIT、同项目/车辆/围栏/窗口）均成功；`origin.state=AVAILABLE`，两次 `origin` JSON 深度相等，原线路身份/名称/版本/具体点序与原班次身份/名称/版本逐字段一致；调整后的 `taskVersion=2` 且当前点与固定来源分离。
- 脱敏机器可读前后对照、命令/退出码、JUnit XML 与 Git 保护证据由本轮私有追加证据包固定；测试方法首次补齐即通过，无新增失败或复验掩盖。夹具清理回读十表计数全部为 0，`collectionRuntimeWritesRevoked=true`。

### 模型与当前交付状态

- 可观测字段：provider `deepseek`、alias `deepseek-flash`、reasoning effort `max`；指定模型 `DeepSeek-V4.1-Flash-1214 Max`，精确上游 `1214` 后缀不可独立观测的限制保留。
- 模型词元计数与费用均无当前工具可观测计数器，记录为 `UNKNOWN`，不估算。
- RV05-D1 仅追加四份批准交付文档；追加私有证据尚未在本提交中制造，将在 D1 固定后归档并以最终 RV05-D2 回填实际 Commit/Tree/摘要。当前保持 `REVIEW_PENDING`。

### RV-05 追加证据归档与独立回读 — RV05-D2

- 追加私有证据 `weeleng/car_weight_evidence@295254fc41059555dd6b2a783f3f6ad401d01178` / Tree `318a6a6c5988c14be79a2c86569cbaaa69cbb710` / Parent `55fa250d13f92e734222dbf6062d3c123c0146e4`。从远端全新克隆回读，唯一父为固定授权，距离父仅 4 条新增路径（4A/0M/0D），未覆盖 `authorization.md`、R1 证据或任何历史文件。
- 固定路径：`evidence/ENG-002G-27/find-01/rv05-supplement/{acceptance.md,environment.json,validation-evidence.zip,SHA256SUMS}`。外层证据摘要：`acceptance.md` 8,355 字节 / `31c1745c4b99fdbfcc8947d91beff1cd05fcbb0b0cc1b0a7e6cdce9483807b5e`；`environment.json` 12,881 字节 / `2a839cdfe8fbee40ce13720cb27b8fb4ecc6cc825da9feff0875ebf16e6aab61`；`validation-evidence.zip` 906,378 字节 / `b51b869a1d2b0d9e7776a6119152e94b8c88690786cdc73101b22a395f5fe6c1`；`SHA256SUMS` 253 字节 / `bdf4bfc83e92e0529ddb4a625aafbeda53c18101ae20739e375786274fc92169`。
- ZIP 共 22 条目（21 内容成员 + `members.json`），CRC 校验通过；`members.json` 3,394 字节 / `5e63728163279612d6a32030e334e445bd515a0b090673a367b9f450488b21ae`，逐项路径、字节数、SHA-256 全部匹配，无重复、越界或凭据。
- 归档后独立回读确认：唯一方法 1 PASS / 0 failure / 0 error / 0 skip；前后 `task.origin` 完整相等；原线路 V1 两点、当前模板 V2 反转、当前任务 V2 唯一保留点及固定生成来源均与 `results/rv05-evidence.json` 一致；夹具十表归零、临时写权限撤销的外部只读回读为 PASS。
- RV05-D1 固定 `2cf009be426b7c71dbc075da5f2865d7b0375c68` / Tree `9b939d1d585c899c02f1f4699086e0d617870e16`。RV05-D2 为本提交，只追加四份文档中的证据锚点与摘要；相对 R1-D2 累计 `5M/0A/0D`，累计 Base 仍 28 路径、21A/7M，12,560 条 D2 保护路径与 12,539 条 Base 保护路径不变。
- AC-15/16 的相关补充证据现已归档；原 R1 `PARTIAL` 原因及所有历史失败保留，其他 RV/AC 继续按固定证据继承。STOP-01～12 未触发；Draft PR #59 保持 `OPEN`、Draft、未合并，CI 为 `NO_CHECKS_REPORTED`，最终状态 `REVIEW_PENDING`。
- 验证结束后仅停止本次临时后端 PID `988064`、Redis `eng27-redis-cda8f7da`、RabbitMQ `eng27-rabbit-1962cf31`，对应端口无监听；隔离 MySQL `eng27-fresh-607f16ec` 容器、数据卷、验证日志和历史失败证据均保留，未触碰共享开发库或生产库。
