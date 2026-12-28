# ENG-002G-27 检查点

## CP-00 — 完成

- 固定 Base：`79a9e79cd6da6e8c0c0ed283b99e99e764855b5d` / Tree `a33ba2a4aa2c55d2d96e152cc43c286247fe72da`。
- 固定设计：`5a7ad9be848b7450ae3a8af996d760df7d1bf60b` / Tree `ecdc14ea9a82048b2f3dea7302cd4271a8167142`；生效授权：`cd435dbbf608aa6b2f55a10185a622a035ddbe81` / Tree `69706c99fdedb36e7ed965e8cd67a52cce6ac134`。
- 任务分支 `engineering/eng-002g-27-execution-spatial-review` 从固定 Base 创建；初始检查点 `422760656a` 仅新增六份任务文档。
- 附件 C 为 28 路径（21A/7M）；Base 树 12,546 条，保护 Base 路径 12,539 条。所有 A 在 Base 不存在，7 条 M 的 mode/blob 匹配。
- 实际模型可观测字段：provider `deepseek`、alias `deepseek-flash`、effort `max`；精确上游 `1214` 后缀不可独立观测的限制保留。

## CP-01 / CP-02 — 完成

- 新增受限历史归属、版本、轨迹与拒绝诊断查询；新增 operation 任务/固定生成来源只读契约与 GIS `POST /sanitation/geofence/verify/execution`。
- 服务与公开 API 强制真实登录、项目、功能权限、租户非忽略和同一只读 `REPEATABLE_READ` 事务；服务为事务所有者，跨模块 API 使用 `MANDATORY`。
- 确定性算法覆盖 24 小时窗口、5000 正式点、5000 拒绝诊断、128 历史/版本、180000ms 间隔、同毫秒分组、来源连续性键、版本/历史边界、UNKNOWN 断点和双侧至少两个不同时刻的候选。
- 真实隔离 MySQL 8.4.13 的 fresh 库为 57 张环卫表、Flyway 0～14；未执行候选 DDL、菜单或权限变更。
- 25 项模块单元测试与 8 项真实服务器集成/权限/RR 并发测试最终全部 PASS，共 33 项，0 failure/error/skip；真实 Spring 代理直调 19 项 PASS。
- 128/129 历史与版本、5000/5001 轨迹与拒绝均经真实隔离 HTTP 验证；四查询 EXPLAIN、RR 表元数据锁、15.097 秒事务超时、MySQL 3024 和 3000ms 拒绝查询 hint 均取得实际结果。

## CP-03 — 完成

- 新增 `executionReview.ts` 与 `GeofenceExecutionReview.vue`，在现有围栏页按 Q/V/T 条件挂载；旧 `GeofenceVerify`、`SpatialMap.vue`、`mapConfig.ts` 和公共权限组件未改。
- 页面支持历史车辆/任务、EXPLICIT/ACTUAL/PLANNED、版本多选、服务端汇总/时间轴/证据表、双 CRS 独立地图及同 run 连线；所有业务关系与候选均由服务端返回。
- Prettier、TypeScript、ESLint、新组件 Stylelint 和默认/回环合成正式构建 PASS；默认 dist 432 文件 9,621,953 字节，合成 dist 432 文件 9,622,294 字节。
- 真实 Edge 最终默认构建 39/39、合成构建 38/38 PASS。外域请求尝试、外部 JS、外部业务数据、page error、console error 均为 0；合成 56 次 WMTS capabilities/瓦片请求全部到 `127.0.0.1:48080`。
- 旧 G26 latest/history/location 与 G25 原地图最小冒烟在两种构建均 PASS。

## CP-FINAL — 固定与交付

- 固定受测 S：`c578ddc6d5c41a86a19ef1a9204de12d419eba5f` / Tree `f8b7de60049c8882961f770d94f830ffeeda2358`；相对 Base 恰好 28 条批准路径。S 之后仅允许四份交付文档变化。
- 交付 D1：`0b396abbf8cca7be84fd0b2a88a213f38906571d` / Tree `2d6766d149979562ac5b2ba4f582144ea8365d24`；相对 S 仅更新四份交付文档。
- 最终交付 D2 为本提交；相对 D1 只回填私有证据、ZIP/SHA 与最终恢复入口四份文档，不修改源码、测试、迁移、POM 或前端构建输入。
- 私有实施证据：`weeleng/car_weight_evidence@8f4a3dcfe3b87f08bcd928fa1974030a96743ae5` / Tree `a63af171a3d4f39097f9555c06fd20d7f19e8135`，Parent `cd435dbbf608aa6b2f55a10185a622a035ddbe81`；只新增 `acceptance.md`、`environment.json`、`validation-evidence.zip`、`SHA256SUMS` 四路径。
- ZIP `3,945,401` 字节、96 条目（95 内容成员 + `members.json`），SHA-256 `1c3ca58e7ef41ec29a7996c970fa0bba78dcbe1e11ce6bc618b25417430c9336`；`SHA256SUMS` 自身 `d3cce1f0241e5ca3bd280f170a327975f46c0afe2dd8e3ac66718fc752224414`。
- Draft PR [#59](https://github.com/weeleng/car_weight/pull/59) 指向 `master-jdk17`；D1 时实际为 `OPEN`、Draft、未合并，D2 推送后保持相同状态并由远端回读 Head。

CP-00～CP-FINAL 未触发 STOP-01～12。全部历史限制、LIM-01～04、BLOCK-001～007 和未批准技术决定继续有效。

## G27-FIND-01 限定整改 — R1

- 正式整改授权：`weeleng/car_weight_evidence@d4020c3056f36fb0d332c70e20463d17057b8007` / Tree `46bdba7fc7fd34f3fbd57a8cb2a0147516dacf95`，父为原私有实施证据 `8f4a3dcfe3b87f08bcd928fa1974030a96743ae5`。授权文件 SHA-256 `aa5498f720104ae41cb319d42bab6a41c0bad02df992bbce6a5ebd3fe92285c2`、Blob `1c6f5330f8efda67bfb016a9555fe5d6934b4ae0` 已实际核对。
- 整改起点为原 D2 `7ea5f5690bfacde164037f5c959fe70da911d77f` / Tree `0b2eb7385fcb993d5d1e949c768fd824998feb41`；原 Base、设计、授权、S、D1、D2 与原私有证据均未重写。
- 固定整改受测 R1-S：`349b551c9be5a6f2fd5f16620356b55e76d8590e` / Tree `8bf3adbf19c227eeb86941ca1e6e6a32414bb57b`，父为原 D2；相对原 D2 仅修改三条批准源码/测试路径，无新增或删除。R1-S 后只允许修改四份任务交付文档。
- R1-D1：`ca69c6ea2386ba5a2561a77b341b9603ec3f2710` / Tree `855bedd2a5fe18d018523065f62bdb1d705d4ea4`；相对 R1-S 只更新四份交付文档。
- 最终整改交付 R1-D2 为本提交；相对 R1-D1 只回填追加私有证据、ZIP/SHA 与最终恢复入口，不修改源码、测试、迁移、POM、依赖或前端输入。
- 追加私有证据：`weeleng/car_weight_evidence@7d8219227c8d4a0d2f1f6f438bb68a9707e6d72c` / Tree `e3d5fdcc07e754a42bc52c7182bee003886db578`，Parent `d4020c3056f36fb0d332c70e20463d17057b8007`；仅新增 `evidence/ENG-002G-27/find-01/` 下四路径，未覆盖整改授权或历史证据。
- ZIP `3,430,156` 字节、69 条目（68 内容成员 + `members.json`），SHA-256 `d9e3c964968eec59d15a196660e02b49cfa38980ac70d238f2a3c9219e4e7b15`；`members.json` SHA-256 `a0b7296dcf9562ee53d4f620e280dabdb7effe8ba0335a875c76ff380ad2df40`；`SHA256SUMS` 自身 `3a0d1b24be6b80bf0b8079457c62cbd99a4f29fd6427616825d50507a3da5532`。
- RV-01：组件已增加可观测 R/S/G 变化清理、模式/权限/项目/区域/任务/查询条件变化的辅助请求代次与 scope 校验，以及复核响应的完整 scope 匹配。默认/合成正式构建各 57/57 Edge 检查通过。
- RV-02～06：真实隔离服务器测试 15 项全部 PASS（其中本轮修改类 13 项，另有同命令中的原一致性 2 项）；57 张环卫表合法/403/400/5001 超限前后数据与结构摘要完全一致。
- RV-07：Java 17 目标测试、TypeScript、ESLint、Prettier、Stylelint 及默认/回环合成构建 PASS；两构建外域请求尝试 0，合成 WMTS 92 次请求全部到回环地址，页面/控制台错误 0。
- 本轮未触发 STOP-01～12；原失败日志、浏览器失败 JSON 与复验均保留。追加证据已独立回读，D2 推送后 PR #59 保持 `OPEN`、Draft、未合并并将 Head 更新为 R1-D2；当前状态 `REVIEW_PENDING`，等待限定独立复审。

## G27-FIND-01 RV-05 剩余证据限定补验 — RV05-S / RV05-D1

- 固定补验授权：`weeleng/car_weight_evidence@55fa250d13f92e734222dbf6062d3c123c0146e4` / Tree `e80a2eb5c9cbe9c65586a603e5a47c40de8e95d7`，唯一父 `7d8219227c8d4a0d2f1f6f438bb68a9707e6d72c`；`evidence/ENG-002G-27/find-01/rv05-supplement/authorization.md` SHA-256 `d7c89a3ec21372a24cb19dc4ad3ba62da68a233cb795ba86aba777ba5a6c1d75`、Blob `a1ad479da6c174b3190ab38c959cf5865b56bbcd` 已实际核对。
- 整改起点 R1-D2：`7dccb90bbbd282c77b8ec4bc4326e131ebfca758` / Tree `a252b8e731a38af1e91823296a6751ff2d13ec9e`。
- 固定补验受测 RV05-S：`882a3f7cef8e3203b86935aa76afa53e74c75f78` / Tree `9d5fee9ae8e0a7413fceb068de84d07952aa22a3`，父为 R1-D2；相对 R1-D2 仅修改批准测试文件 `SanitationExecutionReviewIntegrationTest.java`（1M/0A/0D）。
- 唯一补强方法 `taskOriginStaysFixedWhileTemplatesAndCurrentTaskPointsAdvance()` 在 RV05-S 上实际运行：Java 17、既有隔离 MySQL 8.4.13 与真实 G24/G27 HTTP；`1 PASS / 0 failure / 0 error / 0 skip`。
- 真实对照已覆盖：原线路 V1 两点 `27301/27401/1`、`27302/27402/2`；模板升版后当前线路 V2 反转为 `27302/27402/1`、`27301/27401/2`，班次升版为 V2，任务当前版本 2 仅保留 `27302/27402/1`；调整前后 G27 `task.origin` 完整相等，原生成关系仍指向 V1 线路 `29109` 与 V1 班次 `28908`。
- 夹具清理后相关十表计数全部为 0，`collectionRuntimeWritesRevoked=true`；无新增失败或 STOP。RV05-D1 仅对四份批准交付文档作本轮必要追加，追加私有证据将在 D1 后完成。

### RV-05 追加私有证据归档与最终交付

- 追加私有证据：`weeleng/car_weight_evidence@295254fc41059555dd6b2a783f3f6ad401d01178` / Tree `318a6a6c5988c14be79a2c86569cbaaa69cbb710`，唯一父 `55fa250d13f92e734222dbf6062d3c123c0146e4`；距父仅 `4A/0M/0D`，新增 `evidence/ENG-002G-27/find-01/rv05-supplement/` 下 `acceptance.md`、`environment.json`、`validation-evidence.zip`、`SHA256SUMS`，授权文件未变。
- 独立克隆回读：`SHA256SUMS` 三条均通过；ZIP `906,378` 字节、SHA-256 `b51b869a1d2b0d9e7776a6119152e94b8c88690786cdc73101b22a395f5fe6c1`，共 22 条目（21 内容成员 + `members.json`）；`members.json` 3,394 字节、SHA-256 `5e63728163279612d6a32030e334e445bd515a0b090673a367b9f450488b21ae`；外层 `SHA256SUMS` 自身 SHA-256 `bdf4bfc83e92e0529ddb4a625aafbeda53c18101ae20739e375786274fc92169`。
- RV05-D1 固定为 `2cf009be426b7c71dbc075da5f2865d7b0375c68` / Tree `9b939d1d585c899c02f1f4699086e0d617870e16`。RV05-D2 为本提交，仅向四份批准交付文档追加证据锚点与摘要；相对 RV05-S 仍只修改四文档，相对 R1-D2 累计 `5M/0A/0D`，累计 Base 仍 28 路径、21A/7M。
- Draft PR [#59](https://github.com/weeleng/car_weight/pull/59) 保持 `OPEN`、Draft、未合并；RV05-D2 推送后实际 Head 为最终交付提交，CI 实际为 `NO_CHECKS_REPORTED`。当前状态 `REVIEW_PENDING`，等待 ChatGPT 仅针对 RV-05 剩余证据的限定复审。
- 验证完成后已停止本次临时后端 PID `988064`、Redis `eng27-redis-cda8f7da`、RabbitMQ `eng27-rabbit-1962cf31`，端口 `58700/32891/32892` 无监听；隔离 MySQL 8.4 容器 `eng27-fresh-607f16ec`、数据卷与日志证据保留。
