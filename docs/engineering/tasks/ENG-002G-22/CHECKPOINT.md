# ENG-002G-22 检查点

## CP-00 固定基线及直接依赖检查（PASS）

核查日期：2026-12-24（Asia/Shanghai）。

| 项目 | 实际结果 |
| --- | --- |
| 当前会话实际模型 | `session_meta.model_provider=deepseek`；G22 `turn_context`（`2026-12-24T14:33:33.450Z`）为 `model=deepseek-flash`、`effort=max`；G22 后续 token 记录模型均为 `deepseek-flash`；`config.toml` 与模型目录显示 `deepseek-flash` 支持 `max`。上游精确版本后缀 `V4.1-Flash-1214` 无法本机独立观测，如实记录；未触发 STOP-08，未记录凭据。 |
| 业务远端基线 | `origin/master-jdk17` = `8127be05baa5651cda584f64fae85cc79de19e20`，Tree `b6af0c479aa70abb0537072a27430469d81731ff`；任务分支启动时不存在。 |
| 设计归档 | Commit `731aea5b5f210bb49c8600a549dee177272a797c`，Tree `f474ccc1a9a7277023680d248965b74f61a05d4c`，Parent `a516b031a0f1930d50be3988e5329d6e1a0c51c8`；设计目录七份材料 `SHA256SUMS` 全部 OK。 |
| 固定摘要 | `SHA256SUMS` 文件 SHA-256 `d7501921923ea172bdcacef9d26fbd53c635f8edc85144ad4e63ae9ffc365004`；`ATTACHMENT-A-V0010.sql` SHA-256 `45d8ceaa423095e72ae52d76d0265dec7b1bb8319b776b57a041575dbafb39de`。 |
| 白名单 | 业务 34 条（29A/5M），私有证据 6A。29 条 A 在固定 Base 不存在；5 条 M 的 path/mode/Base Blob 全部一致。 |
| 保护路径 | 固定 Base 中白名单外全部 12,376 条路径生成 path/mode/blob 清单，供 CP-FINAL 逐项核查。 |
| 菜单/路由 | 候选菜单 `341210～341216` 在 Base 全部 SQL/seed 无命中；父菜单 `341000` 已由 G14 seed 定义。前端动态路由 `import.meta.glob` 已覆盖 `views/sanitation/**/*`，组件路径可按设计解析。 |
| 模块与依赖 | `yudao-server` 已装配 `sanitation-event-biz` 与 `sanitation-operation-biz`；`event-biz` 现有 tenant/web/security 依赖链，新增 `sanitation-operation-api` 与 `sanitation-base-api` 即可满足公开接口依赖，不新增模块、数据源或循环依赖。 |
| 公开接口/锁 | `sanitation-operation-api`、`sanitation-base-api` 可用；`ProjectAccessApi.lockProject(projectId)` 已存在且强制 MANDATORY 事务，锁项目后重检项目授权，适用于异常创建/转换。 |
| 来源规则 | 已核对 G15 `WeighingReviewMapper` 公开 SQL 常量、G17 任务/点位（`planned_end`、`work_date`、`version`、`result_status`、`result_at`）、G18 最新有效交付修订与 `DeliveryRules.exceeds` 精确比较；不新增阈值或计量算法。 |
| 迁移 Runner | 当前 Runner 支持 `lab/weighing/base/review/collection/delivery/billing/tracklab`，V0001～V0009；`Target` 需新增 `exceptionlab`（`ENG002G22_`/`eng002g22-isolated`，上限 10），Runner 需接受 V0010 并按目标版本上限/结构检查。离线 Maven 构建成功。 |
| 工具链 | JDK 17.0.21.1（运行）与 JDK 21.0.13.1（编译可用）；Maven 3.8.7；Node v24.24.0；pnpm 10.33.2；Vue3 依赖目录存在。 |
| 隔离环境 | Docker 本地已有 `mysql:8.4`、`redis:7.4-alpine`、`rabbitmq` 镜像；尚未创建 G22 容器。共享开发配置 `/home/jimmy/.config/car_weight/application-local.yaml` 权限 `0600`；共享开发库与生产库未写入。 |

CP-00 未触发 STOP-01～12。批准任务分支已从固定 Base 创建：`engineering/eng-002g-22-exception`。

下一步：进入 CP-01，按附件 A 逐字节新增 V0010、扩展 Runner/exceptionlab、实现 operation 领域来源 API 与 event 异常核心。
