# ENG-002G-27 实施进度

## CP-00 — 完成

- 实际读取固定设计 Commit/Tree、六份设计文件、生效授权与长期规则；五份设计文件 SHA256SUMS 与逐文件 SHA-256 一致，授权文件 SHA-256/Git Blob 与正式指令一致。
- 业务远端 `origin/master-jdk17` 为 `79a9e79cd6da6e8c0c0ed283b99e99e764855b5d` / Tree `a33ba2a4aa2c55d2d96e152cc43c286247fe72da`；创建任务分支前远端与本地均不存在批准任务分支，工作区无用户未提交文件。
- 私有证据远端 `origin/main` 为生效授权提交 `cd435dbbf608aa6b2f55a10185a622a035ddbe81` / Tree `69706c99fdedb36e7ed965e8cd67a52cce6ac134`；原实施证据 `da0450…`、G27 设计与授权均未覆盖。
- 实际会话记录显示 provider `deepseek`、model alias `deepseek-flash`、effort `max`；精确上游 `1214` 后缀仍不可独立观测。
- 程序化核对附件 C：28 路径，21A/7M；全部 A 在 Base 不存在，7 条 M 的 mode/blob 与固定设计一致；Base 树 12,546 条、保护路径 12,539 条，保护清单已确定性生成。
- 已核查现有 JDK 17/21、Maven 3.8.7、Node 24.24.0、npm 11.21.3、Edge 125.0.2535.67、MySQL 8.4/Redis/RabbitMQ 镜像及 `~/.config/car_weight/application-local.yaml` 0600 权限；凭据未读取到输出或写入仓库。
- 依赖核查确认 GIS biz 已依赖 device-api、operation-api、base-api；operation biz 已依赖 base-api、device-api、event-api 并使用现有 SecurityFrameworkService；无需 POM/依赖调整。
- 创建唯一任务分支 `engineering/eng-002g-27-execution-spatial-review` 并保存本初始检查点。

## CP-01 / CP-02 — 完成

- 新增 device 历史窗口只读契约、operation 任务/固定生成来源只读契约、GIS 执行复核 Controller/DTO/服务与纯确定性连续性规则；公开 API 强制真实登录、项目与功能权限、租户非忽略、同一只读 `REPEATABLE_READ` 事务。
- 自动历史窗口读取固定 `LIMIT 129`，版本与拒绝读取固定 `LIMIT 129/5001`，正式轨迹沿用既有 G20 `LIMIT 5001`；服务在 128 条历史/版本、5000 个正式点与 5000 条拒绝诊断处执行硬上限，超限整请求 `400/data=null`。
- 2026-01-01 合成夹具覆盖 `O/O/I/I` 进入候选、包围/同一时刻/NONE、180000/180001ms、同毫秒等价源与冲突、版本及历史切换、来源权限脱敏、迟到补点和拒绝诊断。
- 定向 25 项模块单元测试与 8 项真实服务器集成/权限/RR 并发测试最终为 0 failure/error/skip；真实 Spring 代理直调 19 项全部 PASS。
- 真实隔离 MySQL 8.4.13：RR 表元数据锁等待、5000/5001 轨迹与拒绝、128/129 历史与版本、四查询 EXPLAIN、15 秒事务超时、MySQL 3024、业务查询 3000ms hint 均取得实际证据；查询前后业务事实摘要一致。

## CP-03 — 完成

- 新增严格类型执行复核 API 与独立 Vue3 组件，并在现有围栏页按 Q/V/T 挂载；支持历史车辆/任务、显式/计划/实际窗口、版本独立选择、服务端汇总/时间轴/证据表、同 CRS 地图与同 run 连线。
- 上下文/对象/时间/权限切换、真实 403、受控迟到响应、项目切换和退出均清除旧结果及地图；任务模式不自动补时间，缺 C 时禁用，缺 R/S/G 时只显示服务端 `NOT_AUTHORIZED`。
- Prettier、TypeScript、ESLint、新组件 Stylelint 与默认/回环合成正式构建 PASS；真实 Edge 最终默认 39/39、合成 38/38 PASS，外域请求尝试 0，合成 56 次 WMTS 请求均到回环地址，并对 G26 latest/history/location 和 G25 原地图完成最小冒烟。

## 固定受测前

本提交保存 CP-01～CP-03 业务源码、测试与构建输入，作为固定受测 S；后续仅修改 `CHECKPOINT.md`、`EVIDENCE.md`、`DELIVERY.md`、`chatgpt-recovery-handoff.md`，归档私有证据并形成 D1/D2。

状态：`REVIEW_PENDING`（等待私有证据归档和最终交付回填；不得合并或关闭任务）。
