# ENG-002G-27 交付记录

任务：车辆作业空间执行复核一期（历史轨迹连续核验与围栏进出候选区间）。

| 固定锚点 | Commit | Tree |
| --- | --- | --- |
| Base | `79a9e79cd6da6e8c0c0ed283b99e99e764855b5d` | `a33ba2a4aa2c55d2d96e152cc43c286247fe72da` |
| 固定设计 | `5a7ad9be848b7450ae3a8af996d760df7d1bf60b` | `ecdc14ea9a82048b2f3dea7302cd4271a8167142` |
| 生效授权 | `cd435dbbf608aa6b2f55a10185a622a035ddbe81` | `69706c99fdedb36e7ed965e8cd67a52cce6ac134` |
| 固定受测 S | `c578ddc6d5c41a86a19ef1a9204de12d419eba5f` | `f8b7de60049c8882961f770d94f830ffeeda2358` |
| 交付 D1 | `0b396abbf8cca7be84fd0b2a88a213f38906571d` | `2d6766d149979562ac5b2ba4f582144ea8365d24` |
| 最终交付 D2 | 本提交 | 提交后由 Git 回读 |
| 私有实施证据 | `8f4a3dcfe3b87f08bcd928fa1974030a96743ae5` | `a63af171a3d4f39097f9555c06fd20d7f19e8135` |

Draft PR：[#59](https://github.com/weeleng/car_weight/pull/59)，目标 `master-jdk17`，D2 推送后保持 `OPEN`、Draft、未合并；实际 Head 为 D2。未新建其他分支或 PR。

## 实现范围

- 28 条批准业务路径（6 条新增任务文档、15 条新增业务源码/测试、7 条既有 Base 修改）；Base 保护路径 12,539 条。零新增表、字段、索引、DDL、迁移、菜单、权限、模块、服务、POM 或依赖。
- 新增严格只读执行复核入口与确定性连续性算法；历史归属、版本、任务当前快照及固定生成来源均在真实授权与同一 RR 事务中读取。
- 新增 Vue3 执行复核页面和双 CRS 图层展示，复用现有 `SpatialMap` 与地图配置；原 G26 核验和 G25 原地图保持最小冒烟通过。

## 验证摘要

- 25 项模块单元测试 + 8 项真实服务器 HTTP/安全/RR 并发测试，共 33 项全部 PASS，0 failure/error/skip；真实 Spring 代理直调 19/19 PASS。
- 隔离 MySQL 8.4.13 的 128/129 历史与版本、5000/5001 轨迹与拒绝、四 EXPLAIN、真实锁等待、15.097 秒事务超时及 MySQL 3024 均 PASS。
- 默认/合成 Vite 正式构建 PASS；真实 Edge 默认 39/39、合成 38/38 PASS；外域请求尝试 0，外部 JS/业务数据 0，页面/控制台错误 0；合成 56 次 WMTS 请求仅到 `127.0.0.1:48080`。
- AC-01～24 均为 PASS；未发现未解决 FAIL 或未解除 STOP。AC-23 私有证据已由远端独立回读；D2 推送后回读 PR Head/目标/状态以确认 AC-24。

固定受测 S 后未修改业务源码、测试、迁移、POM、依赖锁、地图配置或前端构建输入；D1 与 D2 都只更新四份本任务交付文档。私有实施证据 Parent 为 `cd435dbbf608aa6b2f55a10185a622a035ddbe81`，仅新增四路径并经独立克隆回读。`validation-evidence.zip` 为 `3,945,401` 字节、96 条目（95 内容成员 + `members.json`），SHA-256 `1c3ca58e7ef41ec29a7996c970fa0bba78dcbe1e11ce6bc618b25417430c9336`；`SHA256SUMS` 自身 `d3cce1f0241e5ca3bd280f170a327975f46c0afe2dd8e3ac66718fc752224414`。

当前状态：`REVIEW_PENDING`。不自动合并 PR、不关闭任务、不解除 BLOCK-001～007 或 LIM-01～04。

## G27-FIND-01 限定整改交付 — R1

固定整改授权：`weeleng/car_weight_evidence@d4020c3056f36fb0d332c70e20463d17057b8007` / Tree `46bdba7fc7fd34f3fbd57a8cb2a0147516dacf95`，父为原私有证据 `8f4a3dcfe3b87f08bcd928fa1974030a96743ae5`。原 Base、固定设计、重实施授权、S、D1、D2、原私有证据及历史失败记录全部保留。

| 整改锚点 | Commit | Tree |
| --- | --- | --- |
| 整改起点 D2 | `7ea5f5690bfacde164037f5c959fe70da911d77f` | `0b2eb7385fcb993d5d1e949c768fd824998feb41` |
| 固定整改受测 R1-S | `349b551c9be5a6f2fd5f16620356b55e76d8590e` | `8bf3adbf19c227eeb86941ca1e6e6a32414bb57b` |
| 整改交付 R1-D1 | `ca69c6ea2386ba5a2561a77b341b9603ec3f2710` | `855bedd2a5fe18d018523065f62bdb1d705d4ea4` |
| 最终整改交付 R1-D2 | 本提交 | 推送后由 Git 回读 |
| 追加私有证据 | `7d8219227c8d4a0d2f1f6f438bb68a9707e6d72c` | `e3d5fdcc07e754a42bc52c7182bee003886db578` |

相对原 D2，R1-S 仅修改三条批准源码/测试路径：`GeofenceExecutionReview.vue`、`SanitationExecutionReviewIntegrationTest.java`、`SanitationExecutionReviewSecurityTest.java`（3M/0A/0D）。累计相对固定 Base 仍为 28 路径、21A/7M；原 D2 其余全部保护路径与 Base 12,539 条保护路径不变。R1-D1 仅更新四份交付文档。

R1 修复并验证：R/S/G 可观测权限变化、模式/权限/项目/区域/任务/查询条件变化后的旧请求与旧结果失效；完整 response scope 的 VEHICLE/TASK 精确校验；真实 403/NOT_AUTHORIZED 与空态；跨项目调拨历史、版本停用/重启、EXIT/短 run/来源断点、迟到可信拒绝、任务错误与固定 G24 来源调整、57 表只读保护。

最终定向结果：服务器 15 项全部 PASS（本轮修改类 13 项 + 同命令原一致性 2 项）；默认与合成 Edge 各 57/57 PASS；外域请求尝试、外部 JS、外域业务数据、页面/控制台错误均 0；合成 92 次 WMTS 请求全部到回环；RV-06 57 表数据与结构前后完全一致。STOP-01～12 未触发，AC 继承与补验结论见 `EVIDENCE.md`。

Draft PR [#59](https://github.com/weeleng/car_weight/pull/59) 继续目标 `master-jdk17`，保持 `OPEN`、Draft、未合并；R1-D2 推送后实际 Head 为最终交付提交。追加私有证据 Parent `d4020c3056f36fb0d332c70e20463d17057b8007`，仅新增四路径；ZIP `3,430,156` 字节、69 条目，SHA-256 `d9e3c964968eec59d15a196660e02b49cfa38980ac70d238f2a3c9219e4e7b15`；`SHA256SUMS` 自身 `3a0d1b24be6b80bf0b8079457c62cbd99a4f29fd6427616825d50507a3da5532`。

当前状态：`REVIEW_PENDING`，等待 ChatGPT 仅针对 G27-FIND-01 限定独立复审；不自动合并、关闭、生产迁移或部署。

## G27-FIND-01 RV-05 剩余证据限定补验交付 — RV05-S / RV05-D1

| 补验锚点 | Commit | Tree |
| --- | --- | --- |
| 补验授权 | `55fa250d13f92e734222dbf6062d3c123c0146e4` | `e80a2eb5c9cbe9c65586a603e5a47c40de8e95d7` |
| R1-D2 起点 | `7dccb90bbbd282c77b8ec4bc4326e131ebfca758` | `a252b8e731a38af1e91823296a6751ff2d13ec9e` |
| 固定受测 RV05-S | `882a3f7cef8e3203b86935aa76afa53e74c75f78` | `9d5fee9ae8e0a7413fceb068de84d07952aa22a3` |
| RV05-D1 | 本提交 | 提交后由 Git 回读 |
| 最终交付 RV05-D2 | 待在追加证据归档后形成 | 归档后由 Git 回读 |

本轮相对 R1-D2 仅修改 `SanitationExecutionReviewIntegrationTest.java`（1M/0A/0D），只补强唯一方法 `taskOriginStaysFixedWhileTemplatesAndCurrentTaskPointsAdvance()`。累计业务范围仍为 28 路径、21A/7M；原 Base 保护 12,539 路径与 R1-D2 保护 12,560 路径保持不变。

RV05-S 上真实隔离定向运行结果为 `1 PASS / 0 failure / 0 error / 0 skip`。原线路 V1 两点 `27301/27401/1`、`27302/27402/2` 在模板 V2 反转、班次 V2 与当前任务 V2 单独调整后，仍在两次 G27 `task.origin` 中完整相等；固定生成来源仍指向 V1，当前任务点 V2 为唯一 `27302/27402/1`。夹具十表计数全部为 0，临时集合写权限已撤销。

RV05-D1 只追加四份批准交付文档；随后按授权仅新增私有 `evidence/ENG-002G-27/find-01/rv05-supplement/` 四路径，最终 RV05-D2 回填实际证据 Commit/Tree、ZIP/SHA 与 PR Head。当前状态保持 `REVIEW_PENDING`，Draft PR [#59](https://github.com/weeleng/car_weight/pull/59) 不合并、不关闭。

### RV-05 剩余证据最终交付 — RV05-D2

| 补验锚点 | Commit | Tree |
| --- | --- | --- |
| 固定补验授权 | `55fa250d13f92e734222dbf6062d3c123c0146e4` | `e80a2eb5c9cbe9c65586a603e5a47c40de8e95d7` |
| R1-D2 起点 | `7dccb90bbbd282c77b8ec4bc4326e131ebfca758` | `a252b8e731a38af1e91823296a6751ff2d13ec9e` |
| 固定受测 RV05-S | `882a3f7cef8e3203b86935aa76afa53e74c75f78` | `9d5fee9ae8e0a7413fceb068de84d07952aa22a3` |
| RV05-D1 | `2cf009be426b7c71dbc075da5f2865d7b0375c68` | `9b939d1d585c899c02f1f4699086e0d617870e16` |
| 追加私有证据 | `295254fc41059555dd6b2a783f3f6ad401d01178` | `318a6a6c5988c14be79a2c86569cbaaa69cbb710` |
| 最终交付 RV05-D2 | 本提交 | 推送后由 Git 回读 |

追加私有证据唯一父为 `55fa250d13f92e734222dbf6062d3c123c0146e4`，仅新增 `evidence/ENG-002G-27/find-01/rv05-supplement/` 下四路径（4A/0M/0D），已由全新克隆独立回读。ZIP `validation-evidence.zip` 为 `906,378` 字节、22 条目（21 内容成员 + `members.json`）、SHA-256 `b51b869a1d2b0d9e7776a6119152e94b8c88690786cdc73101b22a395f5fe6c1`；`members.json` SHA-256 `5e63728163279612d6a32030e334e445bd515a0b090673a367b9f450488b21ae`；`SHA256SUMS` 自身 SHA-256 `bdf4bfc83e92e0529ddb4a625aafbeda53c18101ae20739e375786274fc92169`。

唯一目标测试在 RV05-S 上为 `1 PASS / 0 failure / 0 error / 0 skip`；真实前后对照证明原线路 V1 两点顺序在模板 V2 反转、班次 V2 与任务当前点 V2 调整后保持完整相等，原生成来源仍固定指向 V1。相对 R1-D2 累计仅 5 条文档/测试修改（5M/0A/0D）；累计 Base 仍 28 路径、21A/7M；12,560 条原 D2 保护路径与 12,539 条 Base 保护路径均不变。

Draft PR [#59](https://github.com/weeleng/car_weight/pull/59) 保持 `OPEN`、Draft、未合并，RV05-D2 推送后实际 Head 为本最终交付；CI 实际为 `NO_CHECKS_REPORTED`。固定 ChatGPT 恢复入口为同目录 [chatgpt-recovery-handoff.md](chatgpt-recovery-handoff.md) 的 RV-05 最终归档入口，最终分支 Head 将由远端回读确认。当前状态：`REVIEW_PENDING`，等待 ChatGPT 仅针对 RV-05 剩余证据的限定独立复审；不合并、不关闭、不生产迁移或部署。

验证完成后已停止本次临时后端 PID `988064`、Redis `eng27-redis-cda8f7da`、RabbitMQ `eng27-rabbit-1962cf31`，对应端口无监听；隔离 MySQL `eng27-fresh-607f16ec` 容器及数据卷继续保留，未操作共享开发库或生产库。
