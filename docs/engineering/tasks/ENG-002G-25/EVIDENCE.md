# ENG-002G-25 证据说明

本任务仅执行固定 G25 设计及生效授权范围；未重复审核或重跑 G12～G24 未受影响历史验收。G25-FIND-01 及 STOP-02 限定续行均保留首次失败、修复和复验记录；当前状态 `REVIEW_PENDING`。

## 当前续行固定入口（D2）

- 固定 Base：`1c48ac2b82edc9661dcec541a21ceaea6f94b59e` / Tree `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0`。
- 原固定设计：`car_weight_evidence@4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / Tree `ac596a153dafba4497d4df5c7d8ac2d1dc873932`；`SHA256SUMS` 自身 `08d7ea335e98371e845eff69ec6bf1291cead91bd4e7371388f82b243daba411`。
- 原固定受测 / 原 D2（保留）：`a439e15fb4a43837a46205c8aa7d43140611d4ef` / `8c1002c3dee110aae214ef6b9311bd4daab0a3a1`；`3e284649bc1bd36c072a6a1e3338f00024e4d8f0` / `f07349150f1f81c74c88b6074b4749ecfb8a7d46`。
- G25-FIND-01 生效授权：`car_weight_evidence@7834d0d1f7dfb2b6ea240b0ee671bbad4bcb5215` / Tree `14bc5aab0460a7135b29762f946c478212f69ef1`；授权文件 SHA-256 `80b15f98f6fa98204907fe51847b676df1bc8e9c2febc6a36e1632e39a77cd4e`。
- STOP-02 路径扩展生效授权：`car_weight_evidence@10ad6b1b2301f07ce9a0ad75b51f6626a3e60611` / Tree `6e808bf0fd2c68791881f49dd89ce899d990a160`；授权文件 SHA-256 `7837b45fb35460cb41226a257c0d0880550d151b578f851687cc6b5001f6d585`。
- 当前固定受测：`cc3da91894e497cf132b23a0c76b10da7aad42be` / Tree `e5dcd339afd211e9db5f56f9d49ca9093c37fb1a`，父提交 `720d572418c6727088be354d69f54fd035d8c367`。
- 续行交付 D1：`d1e2ee484e25c962aaa7874e8a1bcb8ee39f002a` / Tree `40cd8c6889ca30082f09e98dd752435e5d67f2af`；仅四份交付文档变化。
- 续行最终交付 D2：本提交；仅四份交付文档回填续行私有证据与 Draft PR 锚点，业务 Tree 保持当前固定受测。
- 当前累计业务白名单 42 条（29A/13M）；相对 Base 的 12,469 条保护路径不变。
- 原实施私有证据：`car_weight_evidence@09df812ac96f6091a3836642caf2ac5f26afe531` / Tree `e10fb4dcf3027ef9c3850eab165fcfe3f8e0d19d`；原 FIND-01 私有证据：`car_weight_evidence@c0570e978c4fa4e676aef682297aedc1b251ccfc` / Tree `c5b18dc4de90ba75cb1388e708312440d38e1036`。续行私有证据：`evidence/ENG-002G-25/review-find-01/rv03-continuation/`，Commit `c36872679c2561fa4b2870b6a813beaf54b6a0c8` / Tree `90821879377fd3a09cfd6b688ed6d589b5638b39`，Parent `10ad6b1b2301f07ce9a0ad75b51f6626a3e60611`；仅新增 `acceptance.md`、`environment.json`、`validation-evidence.zip`、`SHA256SUMS` 四路径；`SHA256SUMS` 自身 `4db810632dc6905732db1845caa7f6c73c2bc92184c212c6dff17285c6c08b94`；ZIP `1,082,165` 字节、`68` 成员（`67` 内容成员 + `members.json`）、SHA-256 `c080dabb9f707e605ddd044208ffdae781892ac78b768a3acde2aa975f19e385`。
- Draft PR：[#57](https://github.com/weeleng/car_weight/pull/57)，目标 `master-jdk17`；归档时 D1 Head `d1e2ee484e25c962aaa7874e8a1bcb8ee39f002a`，状态 `OPEN`、Draft、未合并、变更路径 42 条；D2 仅回填四份交付文档。

## 历史原实施入口（仅作历史保留）

- 原实施生效授权：`car_weight_evidence@b446eb499292407e4848bff9377cc2661330bbf9` / Tree `a894e922c759e09bf4e540f7f2b92541aa759a30`；文件 SHA-256 `8b70dd0558f0431204d8a1899c3722403439a9974f7cecd09c2eaacf0575b9fb`。
- 原实施固定受测 `a439...`、交付 D1 `6fca90b2569d79cc3f2a51011d317fe8fe2deff2`、D2 `3e284649bc1bd36c072a6a1e3338f00024e4d8f0` 均未改写；原实施证据 `09df812...` 的 6 条路径、ZIP `1,493,960` 字节 / `159` 成员 / SHA-256 `f987a0c94006a34df6344100e9a37578e40e1a023c7ce4ce124164fb2c174029` 保留。

## 原实施验证矩阵摘要（历史，直接继承）

| 类别 | 实际结果 |
| --- | --- |
| 迁移 | 全新 MySQL 8.4.13：55 表/14 历史，重复 migrate 0；V0012 非空升级 53→55，旧 53 表结构与内容摘要不变；旧 `routelab` 拒绝 V0013 exit 2。 |
| 约束 | 59 项真实负向约束均命中目标错误码/约束名、零残留；两表正向登记/撤销/合法 MAP_PICK 成功；运行用户 UPDATE/DELETE 拒绝。 |
| 空间档案 API | 69/69 HTTP 断言：版本生命周期、快照、父子独立、停用、严格 JSON、大整数 ID、权限、分页、100 对象 resolve、幂等冲突、CAS；53 张旧表前后一致。 |
| 并发/事务 | 11/11：同 UUID、不同 UUID 同版本、异对象并发；锁等待撤成员/菜单/对象、恢复重试；两表触发器故障完整回滚；运行账号边界。 |
| 直接 Spring | 17/17：AOP 代理、事务隔离/回滚、服务内权限、直接项目锁后撤权、原 G20 新/旧入口领域 API。 |
| SQL/规模 | 8 条实际 general_log Mapper SQL 与 EXPLAIN；租户/项目、最新版本、COUNT/page、分页上限、resolve IN 和 KITCHEN 谓词一致；未将小表 ALL 推断为生产性能结论。 |
| G20/G24/G17/G16/G21/G18/G22 | 14/14 集成断言：车辆类别/调拨、原 G20 历史、线路/KITCHEN 节点、任务、统计有效重量、月度全类别、设施不上图、异常不推定坐标。 |
| MAP_PICK | 默认关闭被后端拒绝；隔离启用后仅合成 CGCS2000/TIANDITU、accuracy=null 成功；无外部供应商访问。 |
| 前端（原实施） | Prettier、TypeScript、默认 Vite build、合成 WMTS build 全部通过；锁文件仅新增 `ol@10.6.1` 与 17 个必要包。 |
| 浏览器（原实施） | 真实 Edge、真实登录/后端/隔离库 29/29；地图/人工档案/MAP_PICK/历史撤销/全部业务层/项目切换/只读/无空间/坏 capabilities 降级，0 JS page error。 |

## G25-FIND-01 与 RV-03 续行证据

- **RV-01/RV-02/RV-04/RV-05**：原 G25-FIND-01 已实际 PASS，完整记录保留在 `c0570e978c4fa4e676aef682297aedc1b251ccfc` 的 `acceptance.md` 与 ZIP；本轮未重复运行。
- **RV-03 原始 FAIL**：原 FIND-01 默认构建真实 Edge 捕获 **53 次外域请求尝试**：`hm.baidu.com` 2 次（外部 JS）、`api.iconify.design` / `api.simplesvg.com` / `api.unisvg.com` 各 17 次；原失败记录保留，不删除或改写。
- **RV-03 续行整改**：仅修改 `src/plugins/tongji/index.ts`（默认完全停用百度统计脚本/pageview，忽略既有 `VITE_APP_BAIDU_CODE`）与 `src/plugins/svgIcon/index.ts`（10 个集合中的 41 个必要图标定义与 3 个图标别名映射、保留集合许可元数据；`_api.setAPIModule` 本地终止未知图标、`_api.setFetch` 本地拒绝，应用挂载前生效）。
- **真实 Edge 续行结果**：默认地图关闭构建 30/30 PASS；回环合成 WMTS 构建 30/30 PASS。两构建均：外域请求尝试 0、外部 JS 0、外域上下文请求 0、页面内 fetch/XHR 外域调用 0、业务外域数据 0、0 page error / console error。
- **本地图标与操作**：10 个必要本地图标集合（ant-design、devicon、emojione-monotone、icon-park-outline、ion、material-symbols、mdi、simple-icons、tabler、zmdi）均实际渲染非空 SVG；独立 Node 验证 41/41 静态引用图标（含 3 个别名）解析成功、未知图标 `fetchCalls=0`、callback 仅 1 次；浏览器临时未知菜单图标为无前缀空 SVG，无远程回退，菜单点击、登录、首页、G25、项目切换和退出均正常。
- **地图边界**：默认构建选择 CGCS 后仍无 WMTS 请求、无地图；合成构建切换前无 WMTS 请求，切换后仅向 `http://localhost:48080` 发起 capabilities/tile 请求，版权标注可见。
- **体积变化**：默认构建 9,509,649 → 9,536,959 字节（+27,310，+0.287%）；合成构建 9,510,050 → 9,537,360 字节（+27,310，+0.287%）；CSS/HTML 不变。
- **范围控制**：本轮未重跑全量 Maven/JUnit、迁移/负向约束、权限并发/事务回滚、控制点或历史原件矩阵；原 720d 与 D2 未被改写。
- **续行计量**：实际可观测 provider `deepseek`、model alias `deepseek-flash`、effort `max`；续行计时 `2026-12-27T14:28:31.269Z` 至 `2026-12-27T14:46:59.673349Z`，墙钟 `1,108.404` 秒（`18.473` 分钟）；`125` 条 usage：input `96,591,170`、cached_input `96,478,592`、cache_write_input `0`、output `147,052`、reasoning_output `76,823`、total `96,738,222`；费用 `UNKNOWN`。

## 白名单与保护

- 当前累计业务路径 42 条（29A/13M）：原附件 C 40 条（29A/11M）加上 STOP-02 授权扩展的两条 `M` 路径：`yudao-ui/yudao-ui-admin-vue3/src/plugins/tongji/index.ts`、`yudao-ui/yudao-ui-admin-vue3/src/plugins/svgIcon/index.ts`；两条相对 Base/D2/720d Blob 未变，最终 mode 均 `100644`。
- 固定 Base 共 12,482 路径；当前 13 条 M 白名单扣除后 **12,469 条保护路径**的 mode/Blob 与当前固定受测一致；无白名单外路径变化。
- V0001～V0012 与 Base 原字节一致，V0013 与附件 A 原字节一致（`5f204003...91432`），附件 E 菜单原字节一致（`a63136e0...b19b`）。
- 53 张旧环卫表及历史原件事实保护由原实施及 FIND-01 定向补验继承；本轮只做前端网络边界整改，未写数据库业务事实。

## 首次失败与复验

- 原实施 CP-01～CP-04 的真实失败与修复（MySQL CHECK 规范化、版本表错误锁定读、锁后 MyBatis 一级缓存、G17 默认 31→30 天、项目切换旧筛选、权限判定等）继续保留在原实施证据与 Git 历史。
- G25-FIND-01 的 RV-01～RV-05 首次失败和复验（瓦片/空白/超时/能力失败、控制点、直接 Spring 租户上下文与单调时序、V0012 非空原件哈希、浏览器退出延迟响应等）全部保留在 `c0570e9...` 的 `acceptance.md` 与 ZIP `logs/first-failures.md`。
- RV-03 的 53 次外域请求尝试是原真实 FAIL；脚本错误修正后仍保持 FAIL，直到 STOP-02 路径扩展授权及本轮整改。续行浏览器首次尝试因折叠子菜单项不可见而失败，展开后尝试 02 PASS，原失败结果与日志保留在新证据 ZIP。

## 隔离与生产边界

- 本轮续行复用隔离 MySQL 8.4.13（`eng25-fresh-1610b3b9`）、隔离 Redis/RabbitMQ、回环合成 WMTS/前端预览和真实 Edge；未接触共享开发库、生产库、真实客户数据、真实商业地图或真实外部统计服务。
- 本轮实际启动的 fresh MySQL、Redis、RabbitMQ、后端 PID `708107` 与预览/WMTS PID `708242` 均已停止；端口 48080/58600/32863/32864/32865 关闭；隔离卷 `eng25-fresh-1610b3b9-data`、FIND-01 数据卷及历史证据均保留。
- 全量 Maven/JUnit 未在本轮重跑；后端源码未变并复用原固定受测产物。Node 续行环境为 `v24.24.0`、npm `11.21.3`、JDK `17.0.21.1`、MySQL `8.4.13`、Edge `125.0.2535.67`。
- 继承 G12～G24 历史限制、LIM-01～04、未批准技术决定及 BLOCK-001～007；保持 `REVIEW_PENDING`，不合并、不关闭、不执行生产迁移/部署或解除生产阻断。
