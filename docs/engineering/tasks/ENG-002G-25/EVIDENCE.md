# ENG-002G-25 证据说明

本任务仅执行固定 G25 设计及生效授权范围；未重复审核或重跑 G12～G24 未受影响历史验收。

## 固定入口

- 固定 Base：`1c48ac2b82edc9661dcec541a21ceaea6f94b59e` / Tree `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0`。
- 生效授权：`car_weight_evidence@b446eb499292407e4848bff9377cc2661330bbf9` / Tree `a894e922c759e09bf4e540f7f2b92541aa759a30`；文件 SHA-256 `8b70dd0558f0431204d8a1899c3722403439a9974f7cecd09c2eaacf0575b9fb`。
- 固定设计：`car_weight_evidence@4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / Tree `ac596a153dafba4497d4df5c7d8ac2d1dc873932`；SHA256SUMS 自身 `08d7ea335e98371e845eff69ec6bf1291cead91bd4e7371388f82b243daba411`。
- 固定受测：`a439e15fb4a43837a46205c8aa7d43140611d4ef` / Tree `8c1002c3dee110aae214ef6b9311bd4daab0a3a1`。
- 私有证据只允许新增 `evidence/ENG-002G-25/` 六条路径：`acceptance.md`、`environment.json`、`implementation-manifest.tsv`、`protected-files.tsv`、`validation-evidence.zip`、`SHA256SUMS`。实际证据 `09df812ac96f6091a3836642caf2ac5f26afe531` / Tree `e10fb4dcf3027ef9c3850eab165fcfe3f8e0d19d`，Parent `b446eb499292407e4848bff9377cc2661330bbf9`；ZIP `1,493,960` 字节、`159` 成员、SHA-256 `f987a0c94006a34df6344100e9a37578e40e1a023c7ce4ce124164fb2c174029`；`SHA256SUMS` 自身 `c9a6e65409820ee7751bdcb3f8bb21d7aefbfcecd0c81f65d1f8349e25a4568e`。

## 验证矩阵摘要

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
| 前端 | Prettier、TypeScript、默认 Vite build、合成 WMTS build 全部通过；锁文件仅新增 `ol@10.6.1` 与 17 个必要包。 |
| 浏览器 | 真实 Edge、真实登录/后端/隔离库 29/29；地图/人工档案/MAP_PICK/历史撤销/全部业务层/项目切换/只读/无空间/坏 capabilities 降级，0 JS page error。 |
- 模型与计量：实际可观测 provider `deepseek`、alias `deepseek-flash`、effort `max`；上游精确 1214 后缀不可独立观测。快照 `2026-12-27T13:04:46.283290Z`，墙钟 `7,229.704` 秒，Token input `387,002,798` / cached `385,499,520` / cache_write `0` / output `618,879` / reasoning `292,225` / total `387,621,677`，费用 `UNKNOWN`。

## 白名单与保护

- 业务路径 40 条（29A/11M），私有证据 6A，精确依据附件 C。
- 固定 Base 共 12,482 路径；扣除 11 条 M 白名单后 12,471 条保护路径的 mode/Blob 与固定受测完全一致。
- V0001～V0012 的 SHA-256 与 Base 一致；V0013 与附件 A 原字节一致（`5f204003...91432`），菜单种子与附件 E 原字节一致（`a63136e0...b19b`）。
- 53 张旧环卫表在成功 G25 写前后行数/内容摘要一致；未写入共享开发库、生产库或原历史事实。

## 首次失败与复验入口

实际实现缺陷与已修复项见 `DELIVERY.md` 与 `CHECKPOINT.md`：版本表错误锁定读、锁后授权 MyBatis 一级缓存、生产者历史查询可空参数、G17 默认 31→30 天、项目切换旧筛选、前后端全部权限门控。脚本/夹具/时序失败均保留在 ZIP `logs/`；未将错误 RuntimeError、SQL 语法/列数错误或超时记为业务 PASS。

## 隔离与生产边界

- 共享开发环境仅沿用已批准配置，不应用候选 V0013/合成/破坏性夹具；本任务使用独立 MySQL 8.4.13、独立 Redis/RabbitMQ、回环合成 WMTS 与合成账号/事实。
- 真实商业底图、真实跨 CRS 校核/叠合、真实客户和设备数据保持未授权并记 `NOT_RUN/NOT_AUTHORIZED`（LIM-01/02）。
- 临时后端、预览、WMTS、Redis、RabbitMQ 与两个 MySQL 8.4 容器已全部停止；隔离卷和日志保留，凭据与原始 Spring 调试日志不进入 Git/ZIP。
- 继承全部历史限制、未批准技术决定及 BLOCK-001～007；保持 `REVIEW_PENDING`，不合并或关闭任务。
