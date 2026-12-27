# ENG-002G-25 厨余垃圾专题地图、服务对象空间档案及项目运营空间视图

## 正式授权

项目负责人已正式批准固定设计第六节完整集中实施正文，并将批准原文归档为 `OWNER-IMPLEMENTATION-AUTHORIZATION.md`。当前授权状态为 `IMPLEMENTATION_AUTHORIZED`；允许从 CP-00 连续推进至 CP-FINAL，最终保持 `REVIEW_PENDING`，不自行合并 PR、关闭任务、执行生产迁移/部署或解除历史阻断。

## 固定工程锚点

| 项目 | 固定值 |
| --- | --- |
| 业务仓库 | `https://github.com/weeleng/car_weight` |
| 目标分支 | `master-jdk17` |
| 任务分支 | `engineering/eng-002g-25-spatial-map` |
| 固定 Base / Tree | `1c48ac2b82edc9661dcec541a21ceaea6f94b59e` / `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0` |
| 固定设计提交 / Tree | `4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / `ac596a153dafba4497d4df5c7d8ac2d1dc873932` |
| 生效授权提交 / Tree | `b446eb499292407e4848bff9377cc2661330bbf9` / `a894e922c759e09bf4e540f7f2b92541aa759a30` |
| 授权文件 SHA-256 | `8b70dd0558f0431204d8a1899c3722403439a9974f7cecd09c2eaacf0575b9fb` |
| 设计 SHA256SUMS SHA-256 | `08d7ea335e98371e845eff69ec6bf1291cead91bd4e7371388f82b243daba411` |
| 固定长期规则 | `f0ef06380dcbffc7fa97958f10c734c1350ed495` 下 `recovery/PROJECT_RULES.md` 与 `recovery/RECOVERY_INDEX.md` |

## 固定材料

实施依据为固定设计提交中的 `DESIGN-AND-IMPLEMENTATION-APPROVAL.md`、`ATTACHMENT-A-V0013.sql`、`ATTACHMENT-B-business-api.md`、`ATTACHMENT-C-paths.tsv`、`ATTACHMENT-D-acceptance-stop.md`、`ATTACHMENT-E-menu.sql`、`SHA256SUMS` 及生效授权文件。V0013 与附件 A、菜单种子与附件 E 必须保持原字节。

## 实施范围

1. 两个不可变位置版本表：`sanitation_producer_location_version`、`sanitation_service_point_location_version`。
2. 主体直接收运位置与独立服务点位置登记、编辑、撤销、历史、版本 CAS、请求幂等、项目锁后重授权及事务回滚。
3. 七个 `/sanitation/spatial` 接口及 `sanitation:spatial:query`、`sanitation:spatial:manage` 权限。
4. 复用 G20 当前车辆/轨迹、G24 线路、G17 任务、G16 统计、G21 分析、G18 设施及 G22 异常的原接口与权限。
5. 官方 Vue3 专题地图页面、位置编辑/历史、同步降级、合成 WMTS 及各坐标体系隔离展示。
6. 仅新增 `ol@10.6.1` 直接运行依赖及必要闭包；复用现有 RuoYi test starter（base-biz test scope）。

不新增独立 GIS 服务、数据库、数据源、缓存、定时任务、外部地图调用、自动地理编码、路径优化、导航、电子围栏或真实客户/设备数据接入。

## 模型、环境与边界

- 实际核查模型：`provider=deepseek`、`model=deepseek-flash`、`reasoning effort=max`；上游精确 `DeepSeek-V4.1-Flash-1214` 后缀不可本机独立观测，保留限制。
- 日常共享开发库不应用候选 V0013。V0013、约束/权限/并发/故障注入及合成地图验证仅使用独立 MySQL 8.4、`spatiallab`/`ENG002G25_*`/`eng002g25-isolated` 与必要隔离服务。
- 真实商业底图、真实跨 CRS 校核、真实客户及设备数据保持未授权；LIM-01～04 原样保留。
- 继承 G12～G24 已关闭成果、历史限制、未批准技术决定及 BLOCK-001～007。

## 精确白名单与验收

- 业务路径 40 条（29A / 11M），私有实施证据 6 条（6A），唯一依据为 `ATTACHMENT-C-paths.tsv`。
- 验收条件：附件 D 的 AC-01～25；停止条件：STOP-01～13；限制：LIM-01～04。
- 固定受测后仅允许修改 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份交付文档。
- 最终创建目标 `master-jdk17` 的 Draft PR，停止于 `REVIEW_PENDING`，不自动合并或关闭。
